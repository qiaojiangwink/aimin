package cn.zhage.aimin.admin1.feign;

import cn.zhage.aimin.base.Response.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

@FeignClient(name = "aimin-drug1", path = "/aimin-drug")// nacos的服务名称和路径
public interface DrugFeignClient {


    @RequestMapping(value = "/drug/list", method = RequestMethod.GET)
    Result<?> list();

}
