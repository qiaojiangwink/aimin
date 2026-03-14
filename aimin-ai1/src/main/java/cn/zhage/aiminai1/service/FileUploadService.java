package cn.zhage.aiminai1.service;

import org.springframework.web.multipart.MultipartFile;

public interface FileUploadService {

    void upload(MultipartFile file);
}
