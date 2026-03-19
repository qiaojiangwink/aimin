package cn.zhage.aimin.search1.controller;


import cn.zhage.aimin.search1.index.DrugIndex;
import lombok.RequiredArgsConstructor;
import org.springframework.data.elasticsearch.client.elc.ElasticsearchTemplate;
import org.springframework.data.elasticsearch.core.IndexOperations;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/test")
@RequiredArgsConstructor
public class TestController {

    private final ElasticsearchTemplate elasticsearchTemplate;
    @RequestMapping("/creat")
    public String hello(){
        IndexOperations indexOperations = elasticsearchTemplate.indexOps(DrugIndex.class);
        if (!indexOperations.exists()){
            indexOperations.create();
            indexOperations.putMapping(DrugIndex.class);
        }
        return "hello";
    }


}
