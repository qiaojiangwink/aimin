package cn.zhage.aiminai1.service;

import cn.hutool.core.util.StrUtil;
import cn.zhage.aimin.base.Response.exception.BusinessException;
import cn.zhage.aiminai1.config.oss.OssProperties;
import com.aliyun.oss.ClientBuilderConfiguration;
import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.OSSException;
import com.aliyun.oss.common.auth.CredentialsProvider;
import com.aliyun.oss.common.auth.DefaultCredentialProvider;
import com.aliyun.oss.common.comm.SignVersion;
import com.aliyun.oss.model.PutObjectRequest;
import com.aliyun.oss.model.PutObjectResult;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.reader.tika.TikaDocumentReader;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.document.DocumentReader;
import org.springframework.ai.model.transformer.KeywordMetadataEnricher;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.reader.TextReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class FileUploadServiceImpl implements FileUploadService{
    private final OssProperties ossProperties;
    private final VectorStore vectorStore;
    private final OllamaChatModel chatModel;

    @Override
    public void upload(MultipartFile file) {
        if (file.isEmpty()){
            throw new BusinessException("不能上传空文件");
        }
        String fileExtension = getFileExtension(file.getOriginalFilename());
        if(!isValidFileType(fileExtension)){
            throw new BusinessException("仅支持PDF/WORD/TXT格式");
        }
        try (InputStream ossInputStream = file.getInputStream()) {
            // 1. 上传文件到OSS
            boolean success = upload("rag", ossInputStream);
            if (!success) {
                throw new BusinessException("文件上传失败");
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }


        // 重新获取新的输入流用于文档处理
        try (InputStream docInputStream = file.getInputStream()) {
            // 2. 读取文件内容并保存到向量存储
            List<Document> splitDocuments = readAndSplitDocument(docInputStream, fileExtension);

            if (splitDocuments.isEmpty()) {
                throw new BusinessException("文件内容解析失败");
            }

            // 生成关键字元数据(它使用大语言模型（通过 chatModel）自动为文档生成关键词
            //参数 2 表示为每个文档生成 2 个关键词
            //提升检索精度：通过为文档添加关键词标签，后续检索时可以更准确地匹配相关文档
            //语义增强：除了向量相似度搜索外，还可以通过关键词进行过滤或加权
            //可解释性：关键词让文档内容更加结构化，便于理解和调试)   这个是关键词的实现，还有一种方法是生成摘要 枚举值：上一个这一个下一个
            KeywordMetadataEnricher enricher = new KeywordMetadataEnricher(chatModel, 2);
            List<Document> apply = enricher.apply(splitDocuments);

            // 3. 保存到向量存储
            vectorStore.write(apply);

            log.info("文件已上传并保存到向量存储中，文件名：{}，切分文档数：{}",
                    file.getOriginalFilename(), splitDocuments.size());

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public List<Document> readAndSplitDocument(InputStream inputStream, String fileType) throws IOException {
        // 将InputStream转换为可重复读取的字节数组
        byte[] fileBytes = inputStream.readAllBytes();
        List<Document> docs = getDocuments(fileType, fileBytes);

        if (docs.stream().allMatch(doc -> doc.getText().isBlank())) {
            throw new BusinessException("文档内容解析失败或为空");
        }

        // 3. 优化文本分割参数（增加元数据）
        return new TokenTextSplitter(
                1024,    // 块大小：适合大多数embedding模型
                200,     // 重叠长度：保持上下文连贯性
                10,      // 最小块数：保证基本分割
                2000,    // 最大块数：防止内存溢出
                true     // 启用递归分割
        )
                .split(docs).stream()
                .peek(doc -> doc.getMetadata().put("file_type", fileType))
                .toList();
    }

    public List<Document> getDocuments(String fileType, byte[] fileBytes) {
        Resource resource = new InputStreamResource(new ByteArrayInputStream(fileBytes));

        // 1. 修正文档读取器初始化逻辑
        DocumentReader reader = switch (fileType.toLowerCase()) {
            case "pdf" -> new PagePdfDocumentReader(resource);
            case "doc", "docx" -> new TikaDocumentReader(resource);
            case "txt" -> new TextReader(resource);
            default -> throw new BusinessException("不支持的文档类型: " + fileType);
        };

        return reader.read();
    }

    private String getFileExtension(String filename) {
        if (filename == null || filename.lastIndexOf(".") == -1) {
            return "";
        }
        return filename.substring(filename.lastIndexOf(".") + 1);
    }

    private boolean isValidFileType(String fileType) {
        if (fileType == null || fileType.isEmpty()) {
            return false;
        }

        String type = fileType.toLowerCase();
        return type.equals("pdf") || type.equals("doc") || type.equals("docx") || type.equals("txt");
    }

    public boolean upload(String path, InputStream fileStream){
        OSS ossClient = createOssClient();
        boolean result = false;
        try {
            PutObjectRequest putObjectRequest = new PutObjectRequest(ossProperties.getBucketName(), path, fileStream);
            PutObjectResult putObjectResult = ossClient.putObject(putObjectRequest);

            if (StrUtil.isNotBlank(putObjectResult.getRequestId())) {
                result = true;
                log.info("文件上传成功，路径: {}, 请求ID: {}", path, putObjectResult.getRequestId());
            }
        } catch (OSSException oe) {
            log.error("OSS服务异常: ErrorMessage: {}, ErrorCode: {}, RequestId: {}, HostId: {}",
                    oe.getErrorMessage(), oe.getErrorCode(), oe.getRequestId(), oe.getHostId());
        } finally {
            ossClient.shutdown();
        }
        return result;
    }

    private OSS createOssClient() {
        System.out.println(ossProperties.getAccessKeyId());
        System.out.println(ossProperties.getSecretAccessKey());

        CredentialsProvider credentialsProvider = new DefaultCredentialProvider(ossProperties.getAccessKeyId(),
                ossProperties.getSecretAccessKey());

        // 创建 OSSClient 实例
        ClientBuilderConfiguration clientBuilderConfiguration = new ClientBuilderConfiguration();
        // 显式声明使用 V4 签名算法
        clientBuilderConfiguration.setSignatureVersion(SignVersion.V4);
        return OSSClientBuilder.create()
                .endpoint(ossProperties.getEndpoint())
                .credentialsProvider(credentialsProvider)
                .region(ossProperties.getRegion())
                .build();
    }

}
