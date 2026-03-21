package cn.zhage.aimin.canal.client1.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/**
 * Canal 配置属性类
 *
 * 作用：把 application.yml 里 canal.* 开头的所有配置项，
 *   自动绑定到这个类的字段上，供框架各个组件使用。
 *
 * 注解说明：
 *   @ConfigurationProperties(prefix = "canal") → 绑定 yml 中 canal.* 前缀的配置
 *   @Data（Lombok）                            → 自动生成 getter/setter
 *
 * yml 配置示例：
 *   canal:
 *     address: 127.0.0.1:11111
 *     destination: example
 *     subscribe: .*\\..*
 *     batch-size: 100
 *     mode: simple
 *
 * @author JR
 */
@Data
@ConfigurationProperties(prefix = "canal")
public class CanalProperties {

    /**
     * Canal Server 地址。
     * 单节点：填一个，如 "127.0.0.1:11111"
     * 集群模式：填多个，用逗号分隔，如 "192.168.1.1:11111,192.168.1.2:11111"
     * 被 AbstractCanalClient.formatAddress() 解析使用。
     */
    private String address;

    /**
     * Canal 实例名（destination）。
     * 对应 Canal Server 端 conf 目录下的实例文件夹名称，默认通常是 "example"。
     * 一个 Canal Server 可以配置多个实例，每个实例监听不同的库/表。
     */
    private String destination;

    /**
     * 订阅规则（正则表达式）。
     * 告诉 Canal Server 你要监听哪些库的哪些表。
     * 常用示例：
     *   ".*\\..*"        → 监听所有库的所有表
     *   "mydb\\..*"      → 监听 mydb 库的所有表
     *   "mydb\\.t_drug"  → 只监听 mydb 库的 t_drug 表
     * 被 AbstractCanalClient.connect() 中 connector.subscribe() 使用。
     */
    private String subscribe;

    /**
     * 每次从 Canal Server 拉取的最大消息条数（批次大小）。
     * 数值越大，每次处理的数据越多，但延迟也更高；数值越小，延迟低但频次高。
     * 推荐值：100~1000。
     * 被 AbstractCanalClient.receive() 中 connector.getWithoutAck(batchSize) 使用。
     */
    private int batchSize;

    /**
     * 拉取超时时间（毫秒）。
     * 如果 Canal Server 在此时间内没有数据推送，则返回空消息。
     * 目前框架未使用此字段（使用了无超时的 getWithoutAck），可作为扩展配置保留。
     */
    private long timeout;

    /**
     * Canal Server 认证用户名。
     * 默认为空字符串，通常 Canal Server 不启用认证。
     * 如果 Canal Server 配置了用户名密码，在这里填写对应值。
     */
    private String username = "";

    /**
     * Canal Server 认证密码。
     * 默认为空字符串，通常 Canal Server 不启用认证。
     */
    private String password = "";

    /**
     * 客户端模式，决定使用哪种连接方式。
     * "simple"  → 单节点模式，对应 SimpleCanalClient，适合开发/单机环境（默认）
     * "cluster" → 集群模式，对应 ClusterCanalClient，适合生产高可用环境
     * 被 SimpleCanalClientAutoConfiguration / ClusterCanalClientAutoConfiguration 的
     *   @ConditionalOnProperty 注解读取，决定激活哪个自动配置类。
     */
    private String mode;

    /**
     * 调度器配置（canal.scheduler.*），控制定时拉取任务的线程池行为。
     * 详见内部类 Scheduler 的字段注释。
     */
    private Scheduler scheduler = new Scheduler();

    /**
     * 定时任务调度器的配置子项（canal.scheduler.*）。
     * 由 CanalSchedulerAutoConfiguration 读取并创建 TaskScheduler Bean。
     */
    @Data
    public static class Scheduler{
        /**
         * 是否启用 Canal 专用调度器自动配置。
         * true（默认）→ 启用，框架自动创建 Canal 专属线程池
         * false → 不启用，使用 Spring 默认调度器
         * 对应配置：canal.scheduler.enabled
         */
        private boolean enabled = true;

        /**
         * 是否启用虚拟线程（Java 19+ Project Loom 特性）。
         * true  → 使用虚拟线程，适合 IO 密集型场景，可极大提升并发能力
         * false（默认）→ 使用传统线程
         * 对应配置：canal.scheduler.virtual-threads
         */
        private boolean virtualThreads = false;

        /**
         * 线程池大小（虚拟线程模式下是载体线程数，传统模式下是工作线程数）。
         * 不配置时默认取 CPU 核心数（Runtime.availableProcessors()）。
         * 对应配置：canal.scheduler.pool-size
         */
        private Integer poolSize;

        /**
         * 线程名前缀，便于在日志和监控中识别 Canal 相关线程。
         * 默认 "Canal-"，线程名格式如：Canal-1, Canal-2, ...
         * 对应配置：canal.scheduler.thread-name-prefix
         */
        private String threadNamePrefix = "Canal-";

        /**
         * 线程组名称，用于线程管理和监控分组。
         * 默认 "Canal-Thread-Group"。
         * 对应配置：canal.scheduler.thread-group-name
         */
        private String threadGroupName = "Canal-Thread-Group";

        // =================== 通用配置 ===================
        /**
         * 优雅关闭：应用停止时是否等待正在执行的任务完成后再关闭调度器。
         * true（默认）→ 等待任务完成，防止数据同步到一半被中断
         * false → 立即强制关闭
         * 对应配置：canal.scheduler.wait-for-tasks-to-complete-on-shutdown
         */
        private boolean waitForTasksToCompleteOnShutdown = true;

        /**
         * 优雅关闭时，最长等待任务完成的时间（秒）。
         * 超过此时间仍未完成，则强制关闭，防止应用无限期挂起。
         * 默认 30 秒。
         * 对应配置：canal.scheduler.await-termination-seconds
         */
        private int awaitTerminationSeconds = 30;

    }
}
