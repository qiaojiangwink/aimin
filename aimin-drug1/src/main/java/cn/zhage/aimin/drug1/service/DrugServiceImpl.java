package cn.zhage.aimin.drug1.service;

import cn.zhage.aimin.drug1.entity.Drug;
import cn.zhage.aimin.drug1.mapper.DrugMapper;
import cn.zhage.aimin.drug1.service.DrugService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.github.benmanes.caffeine.cache.Caffeine;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 药品表，用于存储具体药品的信息和库存状态 服务实现类
 * </p>
 *
 * @author root
 * @since 2026/03/09
 */
@Service
@RequiredArgsConstructor
public class DrugServiceImpl extends ServiceImpl<DrugMapper, Drug> implements DrugService {

    private final DrugMapper drugMapper;
    private final CaffeineCache  cache;
    @Override
    @Cacheable(value = "drugCache", key = "#categoryId")
    public List<Drug> findDrugByCategoryId(Integer categoryId) {
        LambdaQueryWrapper<Drug> eq = new LambdaQueryWrapper<Drug>().eq(Drug::getCategoryId, categoryId);
        return list(eq);
    }

    @Override
    public List<Drug> list() {
        return drugMapper.list();
    }

    @Override
    @CacheEvict(value = "drugCache", key = "#id")
    public void delete(Integer id) {
         drugMapper.deleteById(id);
    }

    @Override
    @Cacheable(value = "drugCache", key = "#id")
    public Drug get(Integer id) {
        return drugMapper.selectById(id);
    }

    @CachePut(value = "drugCache", key = "#drug.drugId")
    @Override
    public void update(Drug drug) {
        drugMapper.updateById(drug);
    }


}
