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
 * 集群模式 Canal 客户端
 *
 * 作用：同时连接【多台】Canal Server，任意一台挂掉后自动切换到其他节点，适合生产环境高可用部署。
 *
 * 和 SimpleCanalClient 的区别：
 *   - SimpleCanalClient  → 只连一台（newSingleConnector），单点故障时服务中断
 *   - ClusterCanalClient → 连多台（newClusterConnector），自动故障切换，高可用
 *
 * 激活条件（在 ClusterCanalClientAutoConfiguration 中配置）：
 *   application.yml 里配置 canal.mode=cluster 才会启用此客户端。
 *
 * 继承说明：
 *   继承自 AbstractCanalClient，只需要实现 createConnector() 这一个方法，
 *   其余的 connect/receive/disconnect 都由父类完成。
 *
 * @author 渣哥
 */
@Slf4j
public class ClusterCanalClient extends AbstractCanalClient{

    /**
     * 构造函数：把配置和消息处理器传给父类。
     * 由 ClusterCanalClientAutoConfiguration 创建此对象时调用。
     *
     * @param canalProperties Canal 配置（多台服务器地址用逗号分隔、destination 等）
     * @param messageHandler  消息处理器（解析并分发变更数据）
     */
    public ClusterCanalClient(CanalProperties canalProperties, MessageHandler<Message> messageHandler) {
       super(canalProperties, messageHandler);
    }

    /**
     * 创建【集群】Canal 连接器。
     *
     * 执行时机：父类 connect() 方法中调用。
     * 执行内容：
     *   1. formatAddress() → 解析配置中多个地址（逗号分隔），转成地址列表
     *      例如："192.168.1.1:11111,192.168.1.2:11111" → [地址1, 地址2]
     *   2. CanalConnectors.newClusterConnector() → 创建集群连接器
     *      内部会自动选择一台可用节点连接，某节点宕机时自动切换到其他节点
     *
     * @return 配置好的集群 CanalConnector
     */
    @Override
    public CanalConnector createConnector() {
        log.info("创建CanalConnector successfully!");
        List<InetSocketAddress> inetSocketAddresses = formatAddress();  // 解析出多个地址
        return CanalConnectors.newClusterConnector(inetSocketAddresses, // 传入所有节点地址列表
                canalProperties.getDestination(),                       // Canal 实例名
                canalProperties.getUsername(),                          // Canal 用户名
                canalProperties.getPassword());                         // Canal 密码
    }


}
