package cn.zhage.aiminai1.controller;


import cn.zhage.aimin.base.Response.Result;
import cn.zhage.aiminai1.service.FileUploadService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/rag")
@RequiredArgsConstructor
public class RagController {

    private final FileUploadService fileUploadService;

    @PostMapping("/upload")
    public Result<?> upload(@RequestParam ("file") MultipartFile  file){
        fileUploadService.upload(file);
        return Result.success();
    }


}
