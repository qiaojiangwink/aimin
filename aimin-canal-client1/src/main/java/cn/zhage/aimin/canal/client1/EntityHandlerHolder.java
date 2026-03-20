package cn.zhage.aimin.canal.client1;


import cn.zhage.aimin.canal.client1.annotation.CanalTableMapping;
import cn.zhage.aimin.canal.client1.handler.EntityHandler;
import jakarta.annotation.PostConstruct;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;


/**
 * Handler 路由表（Handler 仓库）
 *
 * 作用：维护一张"表名 → Handler"的路由映射表。
 *   当 Canal 监听到某张表发生变更时，通过表名快速找到对应的 Handler 去执行业务逻辑。
 *
 * 类比理解：
 *   就像一个"快递分拣中心"：
 *   - 启动时根据快递单号（表名）和收件人（Handler）建好路由表
 *   - 收到包裹（数据变更消息）时，查路由表找到正确的收件人（Handler）
 *
 * 关联关系：
 *   - 由 SimpleCanalClientAutoConfiguration / ClusterCanalClientAutoConfiguration 创建此对象
 *   - 被 MessageHandlerImpl 使用，根据表名查找 Handler
 *   - 依赖 @CanalTableMapping 注解来获取每个 Handler 绑定的表名
 */
public class EntityHandlerHolder {

    /**
     * 路由表：key = MySQL表名，value = 对应的 Handler。
     * 使用 ConcurrentHashMap 保证多线程并发读取时的安全性。
     * 例如：{"t_drug" → DrugHandler, "t_order" → OrderHandler}
     */
    private final Map<String, EntityHandler<?>> entityHandlerMap = new ConcurrentHashMap<>();

    /**
     * Spring 容器启动时注入的所有 EntityHandler 实现类列表。
     * 例如：[DrugHandler, OrderHandler, ...]
     * 框架启动时会把项目里所有实现了 EntityHandler 接口的 Bean 都收集到这个列表里。
     */
    private final List<EntityHandler<?>> entityHandlerList;

    /**
     * 构造函数：接收 Spring 自动收集好的 Handler 列表。
     * Spring 会把容器里所有 EntityHandler 类型的 Bean 自动注入进来。
     *
     * @param entityHandlerList 所有实现了 EntityHandler 接口的 Bean 列表
     */
    public EntityHandlerHolder(List<EntityHandler<?>> entityHandlerList) {
        this.entityHandlerList = entityHandlerList;
    }

    /**
     * 初始化路由表。
     *
     * 执行时机：@PostConstruct 表示在 Bean 创建完成、依赖注入完毕后，Spring 自动调用此方法。
     *
     * 执行逻辑：
     *   遍历所有 Handler，读取每个 Handler 类上的 @CanalTableMapping 注解，
     *   取出注解中配置的表名，将"表名 → Handler"存入路由表。
     *
     * 举例：
     *   DrugHandler 上有 @CanalTableMapping("t_drug")
     *   → entityHandlerMap.put("t_drug", DrugHandler实例)
     */
    @PostConstruct
    public void init(){
        if(entityHandlerList != null && !entityHandlerList.isEmpty()){
            for(EntityHandler<?> entityHandler : entityHandlerList){
                // 读取当前 Handler 类上的 @CanalTableMapping 注解
                CanalTableMapping annotation = entityHandler.getClass().getAnnotation(CanalTableMapping.class);
                if(annotation != null){
                    // 取出注解的 value 值，就是 MySQL 表名，例如 "t_drug"
                    String tableName = annotation.value();
                    // 将 "表名 → Handler" 存入路由表
                    entityHandlerMap.put(tableName,entityHandler);
                }
            }
        }
    }

    /**
     * 根据表名查找对应的 Handler。
     *
     * 调用方：MessageHandlerImpl，收到 Canal 消息后用表名来查找 Handler。
     *
     * @param tableName Canal 消息中解析出来的 MySQL 表名，例如 "t_drug"
     * @return 该表对应的 Handler，如果该表没有配置 Handler 则返回 null
     */
    public EntityHandler<?> getEntityHandler(String tableName){
        return entityHandlerMap.get(tableName);
    }
}
