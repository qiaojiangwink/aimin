package cn.zhage.aiminai1;

import cn.zhage.aiminai1.config.oss.OssProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(OssProperties.class)
public class AiminAi1Application {

    public static void main(String[] args) {
        SpringApplication.run(AiminAi1Application.class, args);
    }

}
