package cn.zhage.aimin.cache1.listener;


import cn.zhage.aimin.cache1.AiminCache;
import cn.zhage.aimin.cache1.AiminCacheManager;
import com.github.benmanes.caffeine.cache.Cache;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.core.RedisTemplate;

/*
 *
 * @author 渣哥
 */
public class AiminCacheListener implements MessageListener {

    private final RedisTemplate<String, Object> redisTemplate;

    private final AiminCacheManager cacheManager;

    public AiminCacheListener(RedisTemplate<String, Object> redisTemplate, AiminCacheManager cacheManager) {
        this.redisTemplate = redisTemplate;
        this.cacheManager = cacheManager;
    }

    @Override
    public void onMessage(Message message, byte[] pattern) {

        AiminCacheMessage aiminCacheMessage = (AiminCacheMessage)redisTemplate.getValueSerializer().deserialize(message.getBody());

        AiminCache cache = (AiminCache)cacheManager.getCache(aiminCacheMessage.getCacheName());
        Cache<Object, Object> l1Cache = cache.getL1Cache();
        long pid = ProcessHandle.current().pid();
        if(pid != aiminCacheMessage.getPid()){
            l1Cache.invalidate(aiminCacheMessage.getKey());
        }
    }
}
