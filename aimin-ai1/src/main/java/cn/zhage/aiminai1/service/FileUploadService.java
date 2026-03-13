package cn.zhage.aiminai1.service;

import org.springframework.web.multipart.MultipartFile;

/*
 *
 * @author 渣哥
 */
public interface FileUploadService {

    void upload(MultipartFile file);
}
