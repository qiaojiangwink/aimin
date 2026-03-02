package cn.zhage.aimin.ds1.service;

import cn.zhage.aimin.ds1.entity.Dict;
import com.baomidou.mybatisplus.extension.service.IService;


/**
 * <p>
 * 系统通用字典表 服务类
 * </p>
 *
 * @author root
 * @since 2024/12/30
 */
public interface DictService extends IService<Dict> {

    Dict getByTypeAndCode(String dictType, String value);
}
