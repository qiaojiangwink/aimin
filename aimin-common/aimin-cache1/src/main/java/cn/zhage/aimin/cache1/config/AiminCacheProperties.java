package cn.zhage.aimin.cache1.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.concurrent.TimeUnit;

/*
 *
 * @author 渣哥
 */
@Data
@ConfigurationProperties(prefix = "aimin.cache")
public class AiminCacheProperties {

    private boolean dynamic = true;
    private boolean allowNullValues = true;
    private int l1CacheSize = 1000;
    private int l1CacheExpire = 120;
    private int l2CacheExpire = 120;
    private String redisChannel = "cache:invalidation";
    private TimeUnit cacheTimeUnit = TimeUnit.SECONDS;
}
