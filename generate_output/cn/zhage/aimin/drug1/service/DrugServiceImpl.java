package cn.zhage.aimin.drug1.service;

import cn.zhage.aimin.drug1.entity.Drug;
import cn.zhage.aimin.drug1.mapper.DrugMapper;
import cn.zhage.aimin.drug1.service.DrugService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 药品表，用于存储具体药品的信息和库存状态 服务实现类
 * </p>
 *
 * @author root
 * @since 2026/03/09
 */
@Service
public class DrugServiceImpl extends ServiceImpl<DrugMapper, Drug> implements DrugService {

}
