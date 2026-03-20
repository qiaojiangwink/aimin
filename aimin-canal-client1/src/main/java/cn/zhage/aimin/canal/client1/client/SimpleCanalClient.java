package cn.zhage.aimin.canal.client1.client;


import cn.zhage.aimin.canal.client1.config.CanalProperties;
import cn.zhage.aimin.canal.client1.handler.MessageHandler;
import com.alibaba.otter.canal.client.CanalConnector;
import com.alibaba.otter.canal.client.CanalConnectors;
import com.alibaba.otter.canal.protocol.Message;
import lombok.extern.slf4j.Slf4j;
import java.net.InetSocketAddress;
import java.util.List;

/**
 * 单节点 Canal 客户端
 *
 * 作用：只连接【一台】Canal Server，适合开发环境或单机部署场景。
 *
 * 和 ClusterCanalClient 的区别：
 *   - SimpleCanalClient  → 连一台 Canal Server（newSingleConnector）
 *   - ClusterCanalClient → 连多台 Canal Server（newClusterConnector），任意一台挂了自动切换
 *
 * 激活条件（在 SimpleCanalClientAutoConfiguration 中配置）：
 *   application.yml 里 canal.mode=simple，或者不配置 canal.mode（默认就是 simple 模式）
 *
 * 继承说明：
 *   继承自 AbstractCanalClient，只需要实现 createConnector() 这一个方法，
 *   其余的 connect/receive/disconnect 都由父类完成。
 *
 * @author 渣哥
 */
@Slf4j
public class SimpleCanalClient extends AbstractCanalClient {

    /**
     * 构造函数：把配置和消息处理器传给父类。
     * 由 SimpleCanalClientAutoConfiguration 创建此对象时调用。
     *
     * @param canalProperties Canal 配置（地址、订阅规则等）
     * @param messageHandler  消息处理器（解析并分发变更数据）
     */
    public SimpleCanalClient(CanalProperties canalProperties, MessageHandler<Message> messageHandler) {
       super(canalProperties,messageHandler);
    }

    /**
     * 创建【单节点】Canal 连接器。
     *
     * 执行时机：父类 connect() 方法中调用。
     * 执行内容：
     *   1. formatAddress() → 解析配置中的地址字符串，取第一个地址
     *      （单节点只用第一个地址，即使配了多个也只用第一个）
     *   2. CanalConnectors.newSingleConnector() → 创建单节点连接器
     *      参数：Canal Server 地址、destination（Canal 实例名）、用户名、密码
     *
     * @return 配置好的单节点 CanalConnector
     */
    @Override
    public CanalConnector createConnector() {
        log.info("创建CanalConnector successfully!");
        List<InetSocketAddress> inetSocketAddresses = formatAddress();
        return CanalConnectors.newSingleConnector(
                inetSocketAddresses.getFirst(),           // 取第一个地址（单节点只用一个）
                canalProperties.getDestination(),         // Canal 实例名，对应 Canal Server 里配置的 destination
                canalProperties.getUsername(),            // Canal 用户名（通常为空字符串）
                canalProperties.getPassword());           // Canal 密码（通常为空字符串）
    }

}
