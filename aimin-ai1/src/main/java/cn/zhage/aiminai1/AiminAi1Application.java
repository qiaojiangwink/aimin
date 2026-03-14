package cn.zhage.aiminai1;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationProperties;

@SpringBootApplication
@ConfigurationProperties//引入配置文件
public class AiminAi1Application {

    public static void main(String[] args) {
        SpringApplication.run(AiminAi1Application.class, args);
    }

}
