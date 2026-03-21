package cn.zhage.aimin.canal.client1.handler.impl;


import cn.zhage.aimin.canal.client1.handler.EntityHandler;
import cn.zhage.aimin.canal.client1.handler.RowDataHandler;
import com.alibaba.otter.canal.protocol.CanalEntry;
import java.util.List;

/**
 * 行数据处理器实现类（第二层处理，分发到 EntityHandler）
 *
 * 作用：接收 MessageHandlerImpl 传来的单条行变更数据，
 *   判断是 INSERT / UPDATE / DELETE 哪种操作，
 *   调用 buildEntity() 把 Canal 原始列数据转成 Java 实体对象，
 *   最终调用 EntityHandler 对应的方法（你写的业务代码）。
 *
 * 处理链路（本类在第二层）：
 *   MessageHandlerImpl（解包 Message）
 *     ↓ 传入 RowData + EventType + EntityHandler
 *   RowDataHandlerImpl.handle()（本类，按操作类型分发）
 *     ↓ 调用 buildEntity() 转换数据
 *   EntityHandler.insert / update / delete（你写的业务代码）
 *
 * 关键方法 buildEntity() 来自父接口 RowDataHandler 的 default 实现，
 * 本类无需重写，直接继承使用。
 *
 * @author JR
 */
public class RowDataHandlerImpl implements RowDataHandler<CanalEntry.RowData> {

    /**
     * 根据操作类型分发行数据，调用对应的 EntityHandler 方法。
     *
     * 调用方：MessageHandlerImpl，遍历每条 RowData 时调用。
     *
     * 处理逻辑：
     *   INSERT → 取 afterColumns（新插入的数据） → buildEntity 转实体 → entityHandler.insert()
     *   UPDATE → 取 beforeColumns + afterColumns  → buildEntity 各转一个实体 → entityHandler.update(before, after)
     *   DELETE → 取 beforeColumns（被删除的数据） → buildEntity 转实体 → entityHandler.delete()
     *
     * 为什么 INSERT 用 afterColumns，DELETE 用 beforeColumns？
     *   - INSERT：数据是新增的，变更前没有数据，afterColumns 才是新插入的那行
     *   - DELETE：数据被删除后就没了，beforeColumns 保存的是删除前的数据，需要用它来确定删了哪行
     *   - UPDATE：两者都有，before 是改前的值，after 是改后的值
     *
     * @param rowData       Canal 原始行数据（包含 beforeColumns 和 afterColumns）
     * @param eventType     变更类型：INSERT / UPDATE / DELETE
     * @param entityHandler 该表对应的业务 Handler，最终执行 insert/update/delete 方法
     */
    @Override
    public <T> void handle(CanalEntry.RowData rowData, CanalEntry.EventType eventType, EntityHandler<T> entityHandler) {
        switch (eventType){
            case INSERT:
                // INSERT：只有变更后的数据（afterColumns），变更前没有数据
                List<CanalEntry.Column> afterColumnsList = rowData.getAfterColumnsList();
                T t = buildEntity(entityHandler, afterColumnsList); // 把列数据转成实体对象
                entityHandler.insert(t);                            // 调用你写的 insert 业务逻辑
                break;
            case UPDATE:
                // UPDATE：变更前（beforeColumns）和变更后（afterColumns）都有
                List<CanalEntry.Column> beforeColumnsList = rowData.getBeforeColumnsList();
                List<CanalEntry.Column> afterColumnsList1 = rowData.getAfterColumnsList();
                T t1 = buildEntity(entityHandler, beforeColumnsList);  // 转换变更前的实体（旧数据）
                T t2 = buildEntity(entityHandler, afterColumnsList1);  // 转换变更后的实体（新数据）
                entityHandler.update(t1,t2);                           // 调用你写的 update 业务逻辑
                break;
            case DELETE:
                // DELETE：只有变更前的数据（beforeColumns），数据删了之后就没有了
                List<CanalEntry.Column> before = rowData.getBeforeColumnsList();
                T t3 = buildEntity(entityHandler, before); // 把被删除的行转成实体对象
                entityHandler.delete(t3);                  // 调用你写的 delete 业务逻辑
                break;
        }
    }
}
