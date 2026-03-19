package cn.zhage.aimin.canal1;

import org.dromara.easyes.spring.annotation.EsMapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EsMapperScan("cn.zhage.aimin.canal1.es.mapper")
public class AiminCanal1Application {

    public static void main(String[] args) {
        SpringApplication.run(AiminCanal1Application.class, args);
    }

}
