package cn.zhage.aimin.canal1.es.mapper;


import cn.zhage.aimin.base.Response.model.DrugIndex;
import org.dromara.easyes.core.kernel.BaseEsMapper;

/**
 * 药品索引数据访问接口
 * 
 * 继承自EasyES的BaseEsMapper，提供基础的Elasticsearch操作方法
 * 
 * 主要功能：
 * - 提供药品索引的CRUD操作
 * - 支持复杂的ES查询和聚合
 * - 与DrugIndex实体类映射
 * 
 * @author 渣哥
 */
public interface DrugIndexMapper extends BaseEsMapper<DrugIndex> {
    // 继承BaseEsMapper的所有方法，如：
    // - insert(DrugIndex entity) 插入文档
    // - deleteById(Serializable id) 根据ID删除文档
    // - updateById(DrugIndex entity) 根据ID更新文档
    // - selectById(Serializable id) 根据ID查询文档
    // - selectList(LambdaEsQueryWrapper<DrugIndex> wrapper) 条件查询
    // 等等...
}