package cn.zhage.aimin.auth1.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@ConfigurationProperties(prefix = "wx")// 绑定配置文件中的 wx 前缀的属性到此类
@Component
public class WXProperties {
    private String appid;
    private String secret;
}
