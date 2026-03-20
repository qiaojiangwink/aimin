package cn.zhage.aimin.canal.client1.annotation;


import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Canal 表名映射注解
 *
 * 作用：贴在你写的 Handler 类上，告诉框架"这个 Handler 负责哪张 MySQL 表"。
 *
 * 工作原理：
 *   框架启动时会扫描所有实现了 EntityHandler 接口的类，
 *   读取这个注解的 value 值（表名），建立"表名 → Handler"的映射关系。
 *   当 Canal 监听到某张表有变更，就根据表名找到对应的 Handler 去处理。
 *
 * 使用示例：
 *   @CanalTableMapping("t_drug")          // 绑定到 t_drug 表
 *   public class DrugHandler implements EntityHandler<DrugIndex> { ... }
 *
 * 注解参数说明：
 *   @Target(ElementType.TYPE)     → 只能贴在【类】上，不能贴在方法或字段上
 *   @Retention(RetentionPolicy.RUNTIME) → 注解在【运行时】仍然保留，框架才能在运行时读取到它
 *
 * @author 渣哥
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface CanalTableMapping {

    /**
     * MySQL 表名，例如 "t_drug"、"t_order"。
     * 框架启动时会用这个值作为 key，把当前 Handler 注册到路由表中。
     */
    String value();
}
