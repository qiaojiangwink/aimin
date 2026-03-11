package cn.zhage.aimin.drug1;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableCaching
public class AiminDrug1Application {

    public static void main(String[] args) {
        SpringApplication.run(AiminDrug1Application.class, args);
    }

}
