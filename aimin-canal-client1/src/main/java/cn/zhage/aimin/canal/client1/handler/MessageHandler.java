package cn.zhage.aimin.canal.client1.handler;

import com.alibaba.otter.canal.protocol.Message;

/**
 * 消息处理器接口（第一层处理，入口）
 *
 * 作用：接收 Canal 拉取到的原始 Message 对象，进行第一层解析。
 *   Message 是 Canal 服务端推送的完整消息包，里面可能包含多条变更记录（Entry）。
 *
 * 处理链路（从上到下依次调用）：
 *   AbstractCanalClient.receive()    → 拉取 Message
 *     ↓
 *   MessageHandler.handle()          → 第一层：解包 Message，遍历 Entry（本接口）
 *     ↓
 *   RowDataHandler.handle()          → 第二层：解析每条 RowData，判断 INSERT/UPDATE/DELETE
 *     ↓
 *   EntityHandler.insert/update/delete() → 第三层：执行你写的业务代码
 *
 * 实现类：MessageHandlerImpl
 *   - 过滤掉事务开始/结束的 Entry（只处理真正的数据变更 Entry）
 *   - 根据表名从 EntityHandlerHolder 路由表中查找对应的 Handler
 *   - 把每条 RowData 交给 RowDataHandler 继续处理
 *
 * @param <T> 消息类型，固定传 Message（Canal 协议的消息类）
 * @author JR
 */
public interface MessageHandler<T> {

    /**
     * 处理从 Canal Server 拉取到的一批消息。
     *
     * 调用方：AbstractCanalClient.receive()，每次定时任务触发时调用。
     * 被调用方：MessageHandlerImpl 实现此方法。
     *
     * @param message Canal 消息对象，包含这一批次所有的 MySQL 变更记录（可能包含多张表的多条变更）
     */
    void handle(Message message);
}
