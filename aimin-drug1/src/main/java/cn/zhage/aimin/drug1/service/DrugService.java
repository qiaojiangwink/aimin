package cn.zhage.aimin.drug1.service;

import cn.zhage.aimin.drug1.entity.Drug;
import com.github.yulichang.extension.mapping.base.MPJDeepService;
import java.util.List;

/**
 * <p>
 * 药品表，用于存储具体药品的信息和库存状态 服务类
 * </p>
 *
 * @author root
 * @since 2026/03/09
 */
public interface DrugService extends MPJDeepService<Drug> {

    List<Drug> findDrugByCategoryId(Integer categoryId);

    List<Drug> list();

    void delete(Integer id);

    Drug get(Integer id);

    void update(Drug drug);
}
