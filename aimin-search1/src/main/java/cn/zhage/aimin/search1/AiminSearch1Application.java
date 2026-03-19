package cn.zhage.aimin.search1;

import org.dromara.easyes.spring.annotation.EsMapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@EsMapperScan("cn.zhage.aimin.search1.mapper")
public class AiminSearch1Application {

    public static void main(String[] args) {
        SpringApplication.run(AiminSearch1Application.class, args);
    }

}
