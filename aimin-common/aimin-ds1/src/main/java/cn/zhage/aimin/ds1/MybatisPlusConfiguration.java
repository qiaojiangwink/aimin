package cn.zhage.aimin.ds1;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.autoconfigure.AutoConfiguration;

@AutoConfiguration
@MapperScan("cn.zhage.aimin.**.mapper")
public class MybatisPlusConfiguration {

}
