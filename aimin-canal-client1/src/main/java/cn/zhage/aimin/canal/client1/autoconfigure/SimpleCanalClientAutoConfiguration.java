package cn.zhage.aimin.canal.client1.autoconfigure;


import cn.zhage.aimin.canal.client1.EntityHandlerHolder;
import cn.zhage.aimin.canal.client1.client.CanalClient;
import cn.zhage.aimin.canal.client1.client.SimpleCanalClient;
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
 * 单节点 Canal 客户端自动配置类
 *
 * 作用：这是 Spring Boot Starter 的核心入口。
 *   只要你的项目引入了本依赖，且满足激活条件，Spring Boot 启动时会自动执行此类，
 *   把框架所需的所有 Bean 一次性注册好，你不需要写任何配置类。
 *
 * 激活条件（必须同时满足）：
 *   1. @ConditionalOnBean(EntityHandler.class)
 *      → 你的项目里必须有至少一个实现了 EntityHandler 接口的 Bean（例如 DrugHandler）
 *      → 如果没有 Handler，就说明不需要 Canal，框架不会启动
 *   2. @ConditionalOnProperty(value = "canal.mode", havingValue = "simple", matchIfMissing = true)
 *      → canal.mode=simple，或者不配置 canal.mode（matchIfMissing=true 表示缺省时也激活）
 *      → 如果配置了 canal.mode=cluster，则激活 ClusterCanalClientAutoConfiguration 而不是本类
 *
 * Bean 注册顺序（存在依赖关系，Spring 按依赖自动排序）：
 *   1. entityHandlerHolder  → 依赖：所有 EntityHandler Bean 列表
 *   2. rowDataHandler       → 无依赖
 *   3. messageHandler       → 依赖：entityHandlerHolder + rowDataHandler
 *   4. simpleCanalClient    → 依赖：canalProperties（配置）+ messageHandler
 *
 * @author 渣哥
 */
@AutoConfiguration
@EnableConfigurationProperties(CanalProperties.class)
// 必须有 EntityHandler 的实现类 Bean，才激活本配置（没有 Handler 就不启动 Canal 客户端）
@ConditionalOnBean(value = {EntityHandler.class})
// canal.mode=simple 时激活，或者不配置 canal.mode（matchIfMissing=true）
@ConditionalOnProperty(value = "canal.mode", havingValue = "simple", matchIfMissing = true)
public class SimpleCanalClientAutoConfiguration {

    /**
     * 注册单节点 Canal 客户端 Bean。
     *
     * 此 Bean 创建后，其 @PostConstruct 方法（connect）会立即执行，建立与 Canal Server 的连接，
     * 同时 @Scheduled 定时任务（receive）也会开始定时拉取数据。
     *
     * @param canalProperties Canal 配置（地址、订阅规则等，来自 yml）
     * @param messageHandler  消息处理器（由下方 messageHandler() 方法注册）
     * @return SimpleCanalClient 实例
     */
    @Bean
    public CanalClient simpleCanalClient(CanalProperties canalProperties, MessageHandler<Message> messageHandler) {
        return new SimpleCanalClient(canalProperties, messageHandler);
    }

    /**
     * 注册消息处理器 Bean（第一层处理：解包 Message，按表名路由到 Handler）。
     *
     * @param entityHandlerHolder Handler 路由表（由下方 entityHandlerHolder() 方法注册）
     * @param rowDataHandler      行数据处理器（由下方 rowDataHandler() 方法注册）
     * @return MessageHandlerImpl 实例
     */
    @Bean
    public MessageHandler<Message> messageHandler(EntityHandlerHolder entityHandlerHolder, RowDataHandler<CanalEntry.RowData> rowDataHandler) {
        return  new MessageHandlerImpl(entityHandlerHolder,rowDataHandler);
    }

    /**
     * 注册 Handler 路由表 Bean（维护"表名 → Handler"的映射）。
     *
     * Spring 会自动把容器里所有 EntityHandler 类型的 Bean（如 DrugHandler）
     * 收集成一个 List 传入这里，然后 EntityHandlerHolder 内部在 @PostConstruct 时
     * 扫描注解建立路由表。
     *
     * @param entityHandlerList 容器中所有 EntityHandler 实现类的 Bean 列表
     * @return EntityHandlerHolder 实例
     */
    @Bean
    public EntityHandlerHolder entityHandlerHolder(List<EntityHandler<?>> entityHandlerList) {
        return new EntityHandlerHolder(entityHandlerList);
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
}
