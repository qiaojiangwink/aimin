package cn.zhage.aimin.drug1.controller;

import cn.zhage.aimin.base.Response.Result;
import cn.zhage.aimin.drug1.entity.Drug;
import cn.zhage.aimin.drug1.service.DrugService;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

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

    @RequestMapping("/list")
    public Result<?> getAll1(){
        List<Drug> list = drugService.list();
        return Result.success(list);
    }
//    http://localhost:8083/aimin-drug/drug/getById1?aid=1
    @RequestMapping("/getById1")
    public Result<?> getById1(@RequestParam("aid") String c){
        Drug drug = drugService.getById(c);
        return Result.success(drug);
    }

    @RequestMapping("/{id}") //RESTful 风格
    public Result<?> getById(@PathVariable Integer id){
        Drug drug = drugService.getById(id);
        return Result.success(drug);
    }

    @DeleteMapping("/{id}") //RESTful 风格
    public Result<?> delete(@PathVariable Integer id){
        drugService.removeById(id);
        return Result.success();
    }

    @GetMapping("/categoryId/{categoryId}")
    public Result<?> findDrugByCategoryId(@PathVariable Integer categoryId){
        List<Drug> list = drugService.findDrugByCategoryId(categoryId);
        return Result.success(list);
    }
}
