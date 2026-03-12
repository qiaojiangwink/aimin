package cn.zhage.aimin.drug1.mapper;

import cn.zhage.aimin.drug1.entity.Drug;
import com.github.yulichang.base.MPJBaseMapper;

import java.util.List;

/**
 * <p>
 * 药品表，用于存储具体药品的信息和库存状态 Mapper 接口
 * </p>
 *
 * @author root
 * @since 2026/03/09
 */
public interface DrugMapper extends MPJBaseMapper<Drug> {
    List<Drug> list();

}
