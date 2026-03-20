package cn.zhage.aimin.canal.client1.autoconfigure;


import cn.zhage.aimin.canal.client1.EntityHandlerHolder;
import cn.zhage.aimin.canal.client1.client.CanalClient;
import cn.zhage.aimin.canal.client1.client.ClusterCanalClient;
import cn.zhage.aimin.canal.client1.config.CanalProperties;
import cn.zhage.aimin.canal.client1.handler.EntityHandler;
import cn.zhage.aimin.canal.client1.handler.MessageHandler;
import cn.zhage.aimin.canal.client1.handler.RowDataHandler;
import cn.zhage.aimin.canal.client1.handler.impl.MessageHandlerImpl;
import cn.zhage.aimin.canal.client1.handler.impl.RowDataHandlerImpl;
import com.alibaba.otter.canal.protocol.CanalEntry;
import com.alibaba.otter.canal.protocol.Message;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

import java.util.List;

/**
 * 集群模式 Canal 客户端自动配置类
 *
 * 作用：与 SimpleCanalClientAutoConfiguration 功能完全一致，
 *   区别只在于注册的是 ClusterCanalClient（集群连接器）而不是 SimpleCanalClient。
 *
 * 激活条件（必须同时满足）：
 *   1. @ConditionalOnBean(EntityHandler.class)
 *      → 你的项目里必须有至少一个实现了 EntityHandler 接口的 Bean（例如 DrugHandler）
 *   2. @ConditionalOnProperty(value = "canal.mode", havingValue = "cluster")
 *      → 必须在 yml 中明确配置 canal.mode=cluster 才激活
 *      → 注意：没有 matchIfMissing，所以不配置 canal.mode 时，本类不会激活（默认激活 Simple 模式）
 *
 * simple 和 cluster 的选择：
 *   开发/单机 → canal.mode=simple（或不配置）→ 激活 SimpleCanalClientAutoConfiguration
 *   生产/高可用 → canal.mode=cluster → 激活 ClusterCanalClientAutoConfiguration（本类）
 *
 * Bean 注册说明（同 Simple 模式，只是客户端换成了 ClusterCanalClient）：
 *   entityHandlerHolder → rowDataHandler → messageHandler → clusterCanalClient
 *
 * @author 渣哥
 */
@AutoConfiguration
@EnableConfigurationProperties(CanalProperties.class)
// 必须有 EntityHandler 的实现类 Bean，才激活本配置
@ConditionalOnBean(value = {EntityHandler.class})
// 必须明确配置 canal.mode=cluster 才激活（不配置不激活，区别于 Simple 的 matchIfMissing=true）
@ConditionalOnProperty(value = "canal.mode", havingValue = "cluster" )
public class ClusterCanalClientAutoConfiguration {

    /**
     * 注册集群模式 Canal 客户端 Bean。
     *
     * 和 simpleCanalClient 的区别：这里创建的是 ClusterCanalClient，
     * 内部使用 CanalConnectors.newClusterConnector() 连接多台 Canal Server，支持故障切换。
     *
     * @param canalProperties Canal 配置（多台服务器地址逗号分隔、destination 等）
     * @param messageHandler  消息处理器
     * @return ClusterCanalClient 实例
     */
    @Bean
    public CanalClient clusterCanalClient(CanalProperties canalProperties, MessageHandler<Message> messageHandler) {
        return new ClusterCanalClient(canalProperties, messageHandler);
    }

    /**
     * 注册消息处理器 Bean（第一层处理：解包 Message，按表名路由到 Handler）。
     * 与 Simple 模式共用同一实现类 MessageHandlerImpl，集群/单节点模式的消息格式完全一致。
     *
     * @param entityHandlerHolder Handler 路由表
     * @param rowDataHandler      行数据处理器
     * @return MessageHandlerImpl 实例
     */
    @Bean
    public MessageHandler<Message> messageHandler(EntityHandlerHolder entityHandlerHolder, RowDataHandler<CanalEntry.RowData> rowDataHandler) {
        return  new MessageHandlerImpl(entityHandlerHolder,rowDataHandler);
    }

    /**
     * 注册行数据处理器 Bean（第二层处理：判断 INSERT/UPDATE/DELETE，转换数据，调用 EntityHandler）。
     *
     * @return RowDataHandlerImpl 实例
     */
    @Bean
    public RowDataHandler<CanalEntry.RowData> rowDataHandler() {
        return new RowDataHandlerImpl();
    }

    /**
     * 注册 Handler 路由表 Bean（维护"表名 → Handler"的映射）。
     *
     * @param entityHandlerList 容器中所有 EntityHandler 实现类的 Bean 列表
     * @return EntityHandlerHolder 实例
     */
    @Bean
    public EntityHandlerHolder entityHandlerHolder(List<EntityHandler<?>> entityHandlerList) {
        return new EntityHandlerHolder(entityHandlerList);
    }


}
