package cn.zhage.aimin.canal.client1.client;

import com.alibaba.otter.canal.client.CanalConnector;

/**
 * Canal 客户端接口（顶层规范）
 *
 * 作用：定义 Canal 客户端必须实现的 4 个生命周期方法，规定"做什么"，不管"怎么做"。
 *
 * 实现类：
 *   - AbstractCanalClient：抽象类，实现了 connect/receive/disconnect 的通用逻辑
 *     ├── SimpleCanalClient：单节点模式（连一台 Canal Server）
 *     └── ClusterCanalClient：集群模式（连多台 Canal Server，高可用）
 *
 * 生命周期流程：
 *   启动 → createConnector() 创建连接器
 *        → connect() 建立连接并订阅表
 *        → receive() 定时轮询拉取变更数据（循环执行）
 *        → disconnect() 应用关闭时释放连接
 *
 * @author JR
 */
public interface CanalClient {

    /**
     * 创建 Canal 连接器（具体怎么连由子类决定）。
     *
     * 单节点模式（SimpleCanalClient）：
     *   → 创建 newSingleConnector，连接一台 Canal Server
     * 集群模式（ClusterCanalClient）：
     *   → 创建 newClusterConnector，支持多台 Canal Server 故障切换
     *
     * @return 创建好的 CanalConnector 连接器对象
     */
    CanalConnector createConnector();

    /**
     * 建立连接，并订阅要监听的表。
     *
     * 执行时机：@PostConstruct，Bean 初始化完成后自动调用一次。
     * 执行内容：
     *   1. 调用 createConnector() 得到连接器
     *   2. connector.connect()   → 与 Canal Server 建立 TCP 连接
     *   3. connector.subscribe() → 告诉 Canal Server "我要监听哪些库/表"（支持正则）
     *   4. connector.rollback()  → 回滚上次未确认的消息，从头开始消费，保证不丢数据
     */
    void connect();

    /**
     * 拉取并处理一批 MySQL 变更数据。
     *
     * 执行时机：@Scheduled 定时任务，每隔固定时间（默认2秒）自动调用一次。
     * 执行内容：
     *   1. connector.getWithoutAck() → 从 Canal Server 拉取一批消息（不自动确认）
     *   2. messageHandler.handle()   → 解析消息、找到对应 Handler、执行业务逻辑
     *   3. connector.ack()           → 确认消息已处理完成，Canal Server 删除这批数据
     *
     * 为什么用"不自动确认"：
     *   先拉取后手动 ack，如果处理中途崩溃，下次重启还能重新消费，不丢数据。
     */
    void receive();

    /**
     * 断开与 Canal Server 的连接，释放资源。
     *
     * 执行时机：@PreDestroy，应用关闭时自动调用。
     * 目的：优雅关闭，避免连接泄漏。
     */
    void disconnect();
}
