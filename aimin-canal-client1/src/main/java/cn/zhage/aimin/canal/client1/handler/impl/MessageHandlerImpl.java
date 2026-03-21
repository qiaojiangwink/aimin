package cn.zhage.aimin.canal.client1.handler.impl;


import cn.zhage.aimin.canal.client1.EntityHandlerHolder;
import cn.zhage.aimin.canal.client1.handler.EntityHandler;
import cn.zhage.aimin.canal.client1.handler.MessageHandler;
import cn.zhage.aimin.canal.client1.handler.RowDataHandler;
import com.alibaba.otter.canal.protocol.CanalEntry;
import com.alibaba.otter.canal.protocol.Message;
import com.google.protobuf.InvalidProtocolBufferException;

import java.util.List;

/**
 * 消息处理器实现类（第一层处理，解包 Message）
 *
 * 作用：接收 AbstractCanalClient.receive() 拉到的原始 Message，
 *   逐层解包，找到每条变更对应的表名和 Handler，再交给 RowDataHandler 继续处理。
 *
 * Canal 消息结构（从外到内）：
 *   Message（一批消息）
 *     └── List<Entry>（多个变更记录，可能跨多张表）
 *           └── RowChange（一条记录里的变更内容）
 *                 └── List<RowData>（该条记录影响的多行数据）
 *                       └── List<Column>（每行数据的各个字段值）
 *
 * 处理流程：
 *   1. 检查 Message 是否有内容（id != -1 且 entries 不为空）
 *   2. 遍历所有 Entry，过滤掉事务开始/结束标记（只关心真实数据变更）
 *   3. 根据表名从 EntityHandlerHolder 查找对应的 Handler
 *   4. 解析出 RowChange（变更内容），获取操作类型和行数据列表
 *   5. 把每条 RowData 交给 RowDataHandler 处理
 *
 * 关联关系：
 *   - 被 AbstractCanalClient.receive() 调用
 *   - 使用 EntityHandlerHolder 根据表名查找 Handler
 *   - 调用 RowDataHandler 处理每条行数据
 *
 * @author JR
 */
public class MessageHandlerImpl implements MessageHandler<Message> {

    /**
     * Handler 路由表，根据表名查找对应的业务 Handler。
     * 例如：根据 "t_drug" 找到 DrugHandler。
     */
    private final EntityHandlerHolder entityHandlerHolder;

    /**
     * 行数据处理器，负责判断 INSERT/UPDATE/DELETE 并转换数据后调用 EntityHandler。
     * 具体实现类是 RowDataHandlerImpl。
     */
    private final RowDataHandler<CanalEntry.RowData> rowDataHandler;

    /**
     * 构造函数：由 SimpleCanalClientAutoConfiguration / ClusterCanalClientAutoConfiguration 注入。
     *
     * @param entityHandlerHolder Handler 路由表（表名 → Handler 的映射）
     * @param rowDataHandler      行数据处理器（第二层处理）
     */
    public MessageHandlerImpl(EntityHandlerHolder entityHandlerHolder, RowDataHandler<CanalEntry.RowData> rowDataHandler) {
        this.entityHandlerHolder = entityHandlerHolder;
        this.rowDataHandler = rowDataHandler;
    }

    /**
     * 解包并处理一批 Canal 消息。
     *
     * 调用方：AbstractCanalClient.receive()
     *
     * 处理步骤：
     *   ① id != -1 表示有真实数据（id == -1 说明这是空消息，跳过）
     *   ② 遍历 Entry 列表，过滤掉 TRANSACTIONBEGIN / TRANSACTIONEND（事务边界标记，不含数据）
     *   ③ 从 Entry.Header 获取表名，查路由表找到对应的 Handler
     *   ④ 反序列化 storeValue 得到 RowChange（Protobuf 格式）
     *   ⑤ 获取操作类型（INSERT/UPDATE/DELETE）和影响的行列表
     *   ⑥ 遍历每条行数据，交给 rowDataHandler 处理
     *
     * @param message Canal 拉取到的原始消息包
     */
    @Override
    public void handle(Message message) {
        long id = message.getId();
        int size = message.getEntries().size();
        // ① 检查是否有有效内容（id == -1 是空消息心跳包，直接跳过）
        if(id != -1 || size > 0){
            List<CanalEntry.Entry> entries = message.getEntries();
            for(CanalEntry.Entry entry : entries){
                // ② 过滤事务开始/结束标记，只处理真正的数据变更记录（如 INSERT/UPDATE/DELETE）
                if(entry.getEntryType() != CanalEntry.EntryType.TRANSACTIONBEGIN &&
                        entry.getEntryType() != CanalEntry.EntryType.TRANSACTIONEND){
                    // ③ 获取表名，并从路由表中找到对应的业务 Handler
                    String tableName = entry.getHeader().getTableName();//获取到表名
                    EntityHandler<?> entityHandler = entityHandlerHolder.getEntityHandler(tableName);
                    // ④ 把 Entry 中的二进制数据（storeValue）反序列化为 RowChange 对象
                    //    RowChange 包含：操作类型（INSERT/UPDATE/DELETE）+ 每行的具体数据
                    CanalEntry.RowChange rowChange;
                    try {
                        rowChange = CanalEntry.RowChange.parseFrom(entry.getStoreValue());
                    } catch (InvalidProtocolBufferException e) {
                        throw new RuntimeException(e);
                    }
                    // ⑤ 获取操作类型（INSERT / UPDATE / DELETE）
                    CanalEntry.EventType eventType = rowChange.getEventType();
                    // ⑥ 遍历受影响的每一行数据，交给 rowDataHandler 进一步处理
                    List<CanalEntry.RowData> rowDatasList = rowChange.getRowDatasList();
                    for(CanalEntry.RowData rowData : rowDatasList){
                        rowDataHandler.handle(rowData,eventType,entityHandler);
                    }
                }
            }
        }
    }
}
