package cn.zhage.aimin.drug1.controller;

import cn.zhage.aimin.base.Response.Result;
import cn.zhage.aimin.drug1.entity.Drug;
import cn.zhage.aimin.drug1.service.DrugService;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/drug")
public class DrugController {
    private final DrugService drugService;

    @RequestMapping("/getAll")
    public Result<?> getAll(){
        List<Drug> list = drugService.list();
        return Result.success(list);
    }
}
