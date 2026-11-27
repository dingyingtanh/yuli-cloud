package com.ding.entity.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.RedisSerializer;

/**
 * Redis配置类
 * 指定Redis的key和value的序列化方式
 *
 * @author 丁颖
 * @version 1.0
 * @date 2024/09/13
 */
@Configuration
public class RedisConfig<V> {
    /**
     * 创建RedisTemplate实例
     *
     * 数据存储与读取
     * 可以方便地将 Java 对象存储到 Redis 中，并在需要时从 Redis 中读取出来
     * 支持多种数据结构的操作，如字符串（String）、列表（List）、集合（Set）、有序集合（SortedSet）和哈希表（Hash）等
     * 例如，使用 RedisTemplate 的 opsForValue() 方法可以操作字符串类型的数据，opsForList() 方法可以操作列表类型的数据
     *
     * 数据类型转换
     * 能够自动将 Java 对象转换为 Redis 支持的数据类型进行存储，并在读取时将 Redis 中的数据转换回 Java 对象
     * 这种自动转换功能使得开发者在使用 Redis 时无需手动进行数据类型的转换，提高了开发效率
     *
     * 连接管理
     * 负责管理与 Redis 数据库的连接它会在需要时建立连接，并在适当的时候关闭连接，以确保资源的有效利用
     * 同时，RedisTemplate 还提供了一些配置选项，如连接超时时间、连接池大小等，可以根据实际应用的需求进行调整
     *
     * 事务支持
     * 支持 Redis 的事务操作可以使用 multi() 方法开启一个事务，然后执行一系列的操作，最后使用 exec() 方法提交事务
     * 如果在事务执行过程中出现错误，可以使用 discard() 方法回滚事务
     *
     * 执行脚本
     * 允许执行 Lua 脚本Lua 脚本在 Redis 中可以保证原子性和高性能，可以用于实现复杂的业务逻辑
     *
     * @param factory Redis连接工厂，用于创建和管理Redis连接
     * @return 配置好序列化的RedisTemplate实例
     */
    @Bean
    public RedisTemplate<String, V> redisTemplate(RedisConnectionFactory factory) {
        RedisTemplate<String, V> template = new RedisTemplate<>();
        template.setConnectionFactory(factory);
        // 设置key的序列化方式
        template.setKeySerializer(RedisSerializer.string());
        // 设置value的序列化方式
        template.setValueSerializer(RedisSerializer.json());
        // 设置Hash key的序列化方式
        template.setHashKeySerializer(RedisSerializer.string());
        // 设置Hash value的序列化方式
        template.setHashValueSerializer(RedisSerializer.json());

        template.afterPropertiesSet();
        return template;
    }
}
