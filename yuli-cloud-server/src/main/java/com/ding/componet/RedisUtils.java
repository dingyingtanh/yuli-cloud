package com.ding.componet;

import com.ding.service.impl.CodeServiceImpl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.RedisTemplate;

import javax.annotation.Resource;
import java.util.concurrent.TimeUnit;

/**
 * @author 丁颖
 * @version 1.0
 * @date:2024/09/13
 */
@Configuration("redisUtils")
public class RedisUtils<V> {
    @Resource
    private RedisTemplate<String,V> redisTemplate;

    private static final Logger logger = LoggerFactory.getLogger(RedisUtils.class);
    /*获取Redis的一个值*/
    public V get(String key){
        return key== null?null:redisTemplate.opsForValue().get(key);
    }
    /*设置Redis的一个值的key和value*/
    public boolean set(String key,V value){
        try{
            redisTemplate.opsForValue().set(key,value);
            return true;
        }catch (Exception e){
            logger.error("设置redis的key:{},value:{}失败",key,value,e);
            return false;
        }
    }
    /*
    * 设置Redis的一个值的key和value并设置失效时间time
    * */
    public boolean setex(String key,V value,long time){
        try {
            if (time>0){
                redisTemplate.opsForValue().set(key,value,time, TimeUnit.SECONDS);
            }else {
                set(key,value);
            }
            return true;
        } catch (Exception e) {
            logger.error("设置redis的key:{},value:{}失败",key,value,e);
            return false;
        }
    }
}
