package cn.zhage.aimin.canal.client1.client;


import cn.zhage.aimin.canal.client1.config.CanalProperties;
import cn.zhage.aimin.canal.client1.handler.MessageHandler;
import com.alibaba.otter.canal.client.CanalConnector;
import com.alibaba.otter.canal.protocol.Message;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;

import java.net.InetSocketAddress;
import java.util.List;
import java.util.stream.Stream;

/**
 * Canal 客户端抽象基类（公共逻辑层）
 *
 * 作用：把所有模式（单节点/集群）都通用的逻辑写在这里，避免子类重复编写。
 *   只留一个抽象方法 createConnector() 让子类各自实现（单节点/集群连接方式不同）。
 *
 * 设计模式：模板方法模式
 *   父类定义流程骨架（connect → receive → disconnect），
 *   子类只需实现"如何创建连接器"这一个差异点。
 *
 * 继承关系：
 *   AbstractCanalClient（本类，公共逻辑）
 *     ├── SimpleCanalClient  → 覆盖 createConnector()，创建单节点连接器
 *     └── ClusterCanalClient → 覆盖 createConnector()，创建集群连接器
 *
 * @author JR
 */
@Slf4j
public abstract class AbstractCanalClient implements CanalClient {

    /**
     * Canal 连接器，负责与 Canal Server 通信（收发消息、确认消息等）。
     * 在 connect() 方法中赋值，之后 receive() 和 disconnect() 都用它操作。
     */
    CanalConnector connector;

    /**
     * Canal 配置属性，来自 application.yml 中 canal.* 的配置。
     * 包含：address（地址）、destination（实例名）、subscribe（订阅规则）、batchSize（每次拉取条数）等。
     */
    final CanalProperties canalProperties;

    /**
     * 消息处理器，负责解析 Canal 消息并分发给对应的 EntityHandler。
     * 具体实现类是 MessageHandlerImpl。
     */
    private final MessageHandler<Message> messageHandler;

    /**
     * 构造函数：由子类通过 super() 调用，注入配置和消息处理器。
     *
     * @param canalProperties Canal 配置（地址、订阅规则等）
     * @param messageHandler  消息处理器（解析并分发变更数据）
     */
    public AbstractCanalClient(CanalProperties canalProperties, MessageHandler<Message> messageHandler){
        this.canalProperties = canalProperties;
        this.messageHandler = messageHandler;
    }

    /**
     * 建立与 Canal Server 的连接并订阅监听规则。
     *
     * 执行时机：@PostConstruct，Bean 创建完成后 Spring 自动调用一次。
     * 执行步骤：
     *   1. createConnector()      → 调用子类实现，创建对应类型的连接器（单节点/集群）
     *   2. connector.connect()    → 建立 TCP 连接到 Canal Server
     *   3. connector.subscribe()  → 告诉 Canal Server 要监听哪些库表（支持正则，如 ".*\\..*"）
     *   4. connector.rollback()   → 将上次未 ack 的消息回滚，重新消费，防止意外关闭导致数据丢失
     */
    @Override
    @PostConstruct
    public void connect() {
        connector = createConnector();
        connector.connect();
        connector.subscribe(canalProperties.getSubscribe());
        connector.rollback();
    }

    /**
     * 定时拉取 MySQL 变更数据并处理。
     *
     * 执行时机：@Scheduled 定时任务。
     *   - initialDelayString：启动后延迟多久开始第一次执行，默认 2000ms（2秒）
     *   - fixedDelayString：上次执行结束后，再等多久执行下一次，默认 2000ms（2秒）
     *   （这两个值都可以在 application.yml 里通过 canal.initialDelay / canal.fixedDelay 覆盖）
     *
     * 执行步骤：
     *   1. getWithoutAck(batchSize) → 从 Canal Server 拉取最多 batchSize 条消息，但不自动确认
     *   2. messageHandler.handle()  → 把消息交给 MessageHandlerImpl 解析并分发给 Handler
     *   3. connector.ack()          → 手动确认消息已处理完，Canal Server 删除这批数据
     *
     * 为什么先拉取再手动 ack？
     *   如果处理过程中程序崩溃，由于没有 ack，Canal Server 会保留这批数据，
     *   下次重启后会重新拉取，保证数据不丢失。
     */
    @Override
    @Scheduled(initialDelayString = "${canal.initialDelay:2000}", fixedDelayString = "${canal.fixedDelay:2000}")
    public void receive() {
        log.info("canal-client 获取数据...");
        try {
            Message message = connector.getWithoutAck(canalProperties.getBatchSize());
            messageHandler.handle(message);
            connector.ack(message.getId());
        } catch (Exception e) {
            log.warn("canal-client 连接异常，尝试重连...", e);
            try {
                connector.disconnect();
            } catch (Exception ignore) {}
            try {
                Thread.sleep(3000);
                connect();
                log.info("canal-client 重连成功");
            } catch (Exception re) {
                log.error("canal-client 重连失败", re);
            }
        }
    }

    /**
     * 断开与 Canal Server 的连接，释放资源。
     *
     * 执行时机：@PreDestroy，应用关闭时 Spring 自动调用。
     * 目的：优雅关闭，释放 TCP 连接，避免 Canal Server 端出现"幽灵连接"。
     */
    @Override
    @PreDestroy
    public void disconnect() {
        log.info("释放CanalConnector successfully!");
        connector.disconnect();
    }

    /**
     * 把配置文件中的地址字符串解析成 InetSocketAddress 列表。
     *
     * 使用场景：子类 createConnector() 时需要传入 InetSocketAddress 对象，
     *   所以在这里统一做字符串 → 地址对象的转换。
     *
     * 解析规则：
     *   canal.address = "127.0.0.1:11111"               → 单节点，列表只有1个元素
     *   canal.address = "192.168.1.1:11111,192.168.1.2:11111" → 集群，列表有多个元素
     *
     * @return 解析好的地址列表，供 CanalConnectors.newSingleConnector / newClusterConnector 使用
     */
    public List<InetSocketAddress> formatAddress() {
        try{
            String address = canalProperties.getAddress();
            // 按逗号拆分多个地址，每个地址再按冒号拆分 host 和 port
            return Stream.of(address.split(",")).map(item ->{
                String[] split = item.split(":");
                return new InetSocketAddress(split[0], Integer.parseInt(split[1]));
            }).toList();
        }catch (Exception e){
            new RuntimeException("canal address format error");
        }
        return null;
    }
}
