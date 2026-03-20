package cn.zhage.aimin.canal.client1.handler;

import com.alibaba.otter.canal.protocol.CanalEntry;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import org.springframework.core.ResolvableType;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 行数据处理器接口（第二层处理）
 *
 * 作用：接收 MessageHandlerImpl 传来的单条行变更数据（RowData），
 *   判断是 INSERT/UPDATE/DELETE 哪种操作，然后把列数据转成实体对象，
 *   最终调用 EntityHandler 对应的方法执行业务逻辑。
 *
 * 处理链路（本接口在第二层）：
 *   MessageHandlerImpl（解包 Message，找到表对应的 Handler）
 *     ↓ 把 RowData + EventType + EntityHandler 传进来
 *   RowDataHandler.handle()（本接口，判断操作类型，转换数据）
 *     ↓
 *   EntityHandler.insert / update / delete（你写的业务代码）
 *
 * 实现类：RowDataHandlerImpl
 *
 * @param <T> 行数据类型，固定传 CanalEntry.RowData
 * @author 渣哥
 */
public interface RowDataHandler <T>{

    /**
     * 处理单条行变更数据。
     *
     * 调用方：MessageHandlerImpl，遍历每条 RowData 时调用。
     * 执行内容：
     *   根据 eventType（INSERT/UPDATE/DELETE），调用不同的 buildEntity() 构建实体，
     *   然后调用 entityHandler 对应的 insert/update/delete 方法。
     *
     * @param rowData       Canal 原始行数据，包含变更前（beforeColumns）和变更后（afterColumns）的列值
     * @param eventType     变更类型：INSERT / UPDATE / DELETE
     * @param entityHandler 当前表对应的业务 Handler（从 EntityHandlerHolder 路由表中查到的）
     */
    <T> void handle(CanalEntry.RowData rowData, CanalEntry.EventType eventType, EntityHandler<T> entityHandler);

    /**
     * 把 Canal 原始列数据（List<Column>）转换成你的 Java 实体对象。
     *
     * 这是一个 default 方法（接口默认实现），所有实现类都共用这个转换逻辑，不需要重复实现。
     *
     * 转换原理（3步）：
     *   1. 通过反射获取 EntityHandler 的泛型类型 T（例如 DrugIndex.class）
     *      ResolvableType 是 Spring 提供的工具类，可以在运行时读取泛型信息
     *
     *   2. 把列列表转成 Map<字段名, 字段值>
     *      例如：[{name="drug_name", value="阿莫西林"}, {name="price", value="5.5"}]
     *           → {"drug_name": "阿莫西林", "price": "5.5"}
     *
     *   3. 用 Jackson 把 Map 转成实体对象
     *      - SNAKE_CASE 策略：自动把 "drug_name" 映射到 Java 字段 drugName（下划线转驼峰）
     *      - FAIL_ON_UNKNOWN_PROPERTIES=false：Map 中有多余字段时不报错，直接忽略
     *
     * @param entityHandler 当前表对应的 Handler，用于通过反射获取泛型类型 T
     * @param columns       Canal 的原始列数据列表，每个 Column 包含字段名和字段值
     * @return 转换好的 Java 实体对象，类型为 Handler 定义的泛型 T（例如 DrugIndex 对象）
     */
    default <T> T buildEntity(EntityHandler<T> entityHandler, List<CanalEntry.Column> columns){
        // 第1步：通过反射获取 EntityHandler 实现类上定义的泛型 T 的真实 Class
        // 例如：DrugHandler implements EntityHandler<DrugIndex> → 得到 DrugIndex.class
        ResolvableType resolvableType = ResolvableType.forClass(entityHandler.getClass());
        ResolvableType anInterface = resolvableType.getInterfaces()[0]; // 取第一个接口 EntityHandler<T>
        Class<?> resolve = anInterface.getGeneric(0).resolve();         // 取泛型第0个参数的真实类型

        // 第2步：把 Canal 列列表转成 Map，key=列名（如 drug_name），value=列值（如 阿莫西林）
        Map<String, Object> hashMap = new HashMap<>();
        for(CanalEntry.Column column: columns){
            hashMap.put(column.getName(), column.getValue());
        }

        // 第3步：用 Jackson 把 Map 转成实体对象
        ObjectMapper objectMapper = new ObjectMapper();
        // 开启下划线转驼峰：MySQL 字段 drug_name → Java 字段 drugName
        objectMapper.setPropertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE);
        // Map 里有实体类没有的字段时不报错，直接忽略（增强容错性）
        objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        return (T)objectMapper.convertValue(hashMap, resolve);
    }
}
