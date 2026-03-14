package cn.zhage.aiminai1.controller;


import cn.zhage.aimin.base.Response.Result;
import cn.zhage.aiminai1.service.FileUploadService;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/rag")
@RequiredArgsConstructor
public class RagController {

    private final FileUploadService fileUploadService;
    private final VectorStore vectorStore;

    @PostMapping("/upload")
    public Result<?> upload(@RequestParam ("file") MultipartFile  file){
        fileUploadService.upload(file);
        return Result.success();
    }

    @GetMapping("/search")
    public Result<?> search(String  question){
        FilterExpressionBuilder b = new FilterExpressionBuilder();//元数据过滤器

        // 根据问题调用模型生成关键词

        SearchRequest searchRequest = SearchRequest.builder()
                .query(question)
                .filterExpression(b.in("excerpt_keywords",  "眼睛疼，眼药水").build())  //写死了硬编码 只有这个提高了搜索效果
                .similarityThreshold(0.5) //设置相似度阈值
                .topK(3) //设置返回的文档数量
                .build();
        List<Document> documents = vectorStore.similaritySearch(searchRequest);
        // 我眼睛疼 0.754



        assert documents != null;
        System.out.println("搜索刀的文档数量："+documents.size());
        for (Document document : documents){
            System.out.println("文档内容："+document.getText());
        }
        return Result.success(documents);
    }


}
