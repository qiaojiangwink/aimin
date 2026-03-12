package cn.zhage.aimin.cache1;


import cn.zhage.aimin.cache1.config.AiminCacheProperties;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/*
 *
 * @author 渣哥
 */
public class AiminCacheManager implements CacheManager {

    private final Map<String, Cache> cacheMap = new ConcurrentHashMap<>(16);

    private boolean dynamic;

    private boolean allowNullValues;


    private AiminCacheProperties aiminCacheProperties;

    private L2Cache l2Cache;


    public AiminCacheManager(AiminCacheProperties aiminCacheProperties, L2Cache l2Cache) {
        this.dynamic = aiminCacheProperties.isDynamic();
        this.allowNullValues = aiminCacheProperties.isAllowNullValues();
        this.aiminCacheProperties = aiminCacheProperties;
        this.l2Cache = l2Cache;
    }

    @Override
    public Cache getCache(String name) {
        Cache cache = this.cacheMap.get(name);
        if (cache == null && this.dynamic) {
            cache = this.cacheMap.computeIfAbsent(name, this::createAiminCache);
        }
        return cache;
    }

    @Override
    public Collection<String> getCacheNames() {
        return Collections.unmodifiableSet(this.cacheMap.keySet());
    }

    private Cache createAiminCache(String name) {
        com.github.benmanes.caffeine.cache.Cache<Object, Object> l1Cache = Caffeine.newBuilder()
                .maximumSize(aiminCacheProperties.getL1CacheSize())
                .expireAfterWrite(aiminCacheProperties.getL1CacheExpire(), aiminCacheProperties.getCacheTimeUnit()).build();
        return new AiminCache(allowNullValues,name,l1Cache,l2Cache);
    }

}
