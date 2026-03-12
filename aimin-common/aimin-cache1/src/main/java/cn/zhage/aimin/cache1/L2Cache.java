package cn.zhage.aimin.cache1;


import cn.zhage.aimin.cache1.config.AiminCacheProperties;
import cn.zhage.aimin.cache1.listener.AiminCacheMessage;
import org.springframework.cache.support.NullValue;
import org.springframework.data.redis.core.RedisTemplate;

/*
 * 
 * @author 渣哥
*/
public class L2Cache {

    private final RedisTemplate<String, Object> redisTemplate;

    private final AiminCacheProperties aiminCacheProperties;

    private final static String NULL = "null";


    public L2Cache(RedisTemplate<String, Object> redisTemplate,AiminCacheProperties aiminCacheProperties) {
        this.redisTemplate = redisTemplate;
        this.aiminCacheProperties = aiminCacheProperties;
    }

    //TODO redis存储对空值的处理
    public Object get(String key){
        Object object = redisTemplate.opsForValue().get(key);
        if(NULL.equals(object)){
            return null;
        }
        return object;
    }

    public void set(String key, Object value){
        if(value instanceof NullValue){
            if(aiminCacheProperties.isAllowNullValues()){
                value = NULL;
            }else {
                throw new NullPointerException("Unsupported storing null");
            }
        }
        redisTemplate.opsForValue().set(key, value, aiminCacheProperties.getL2CacheExpire(), aiminCacheProperties.getCacheTimeUnit());
    }

    public void push(AiminCacheMessage message){
        redisTemplate.convertAndSend(aiminCacheProperties.getRedisChannel(),message);
    }


}
