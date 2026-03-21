package cn.zhage.aimin.canal.client1.handler;

/**
 * 业务处理器接口（观察者）
 *
 * 作用：定义处理 MySQL 数据变更事件的三个方法，你只需要实现这个接口，
 *   就可以响应 INSERT / UPDATE / DELETE 三种操作，专注写自己的业务代码。
 *
 * 设计模式：观察者模式
 *   Canal 监听 MySQL 变更（被观察者），你的 Handler 实现此接口（观察者），
 *   当 MySQL 有变更时，框架自动调用对应的 insert/update/delete 方法通知你。
 *
 * 使用方式：
 *   1. 实现此接口，泛型 T 填你的 ES 索引实体类（例如 DrugIndex）
 *   2. 在类上加 @CanalTableMapping("表名") 绑定 MySQL 表
 *   3. 实现三个方法，写同步到 ES 的逻辑
 *
 * 示例：
 *   @CanalTableMapping("t_drug")
 *   public class DrugHandler implements EntityHandler<DrugIndex> {
 *       public void insert(DrugIndex drug) { esMapper.insert(drug); }
 *       public void update(DrugIndex before, DrugIndex after) { esMapper.updateById(after); }
 *       public void delete(DrugIndex drug) { esMapper.deleteById(drug.getId()); }
 *   }
 *
 * 关联关系：
 *   - RowDataHandlerImpl 根据事件类型（INSERT/UPDATE/DELETE）调用对应方法
 *   - RowDataHandler.buildEntity() 负责把 Canal 原始列数据转成泛型 T 对象后传入这些方法
 *
 * @param <T> ES 索引实体类型，例如 DrugIndex
 * @author JR
 */
public interface EntityHandler<T> {

    /**
     * 处理 MySQL INSERT 事件（新增数据）。
     *
     * 调用时机：Canal 监听到 MySQL 执行了 INSERT 语句。
     * 常见操作：把新数据同步到 ES（调用 esMapper.insert(t)）
     *
     * @param t 新插入的数据，框架已自动将 Canal 原始列数据转换为此对象
     */
    void insert(T t);

    /**
     * 处理 MySQL UPDATE 事件（修改数据）。
     *
     * 调用时机：Canal 监听到 MySQL 执行了 UPDATE 语句。
     * 常见操作：用 after 更新 ES 中对应的文档（调用 esMapper.updateById(after)）
     *
     * @param before 修改之前的旧数据（可用于对比哪些字段发生了变化）
     * @param after  修改之后的新数据（通常直接用 after 更新 ES）
     */
    void update(T before, T after);

    /**
     * 处理 MySQL DELETE 事件（删除数据）。
     *
     * 调用时机：Canal 监听到 MySQL 执行了 DELETE 语句。
     * 常见操作：从 ES 中删除对应文档（调用 esMapper.deleteById(t.getId())）
     *
     * @param t 被删除的数据，框架已自动将 Canal 原始列数据转换为此对象
     */
    void delete(T t);
}
