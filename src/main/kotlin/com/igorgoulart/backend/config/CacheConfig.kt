package com.igorgoulart.backend.config

import org.springframework.cache.CacheManager
import org.springframework.cache.annotation.EnableCaching
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.data.redis.cache.RedisCacheConfiguration
import org.springframework.data.redis.cache.RedisCacheManager
import org.springframework.data.redis.connection.RedisConnectionFactory
import org.springframework.data.redis.serializer.GenericJacksonJsonRedisSerializer
import org.springframework.data.redis.serializer.RedisSerializationContext
import tools.jackson.databind.json.JsonMapper
import tools.jackson.databind.jsontype.BasicPolymorphicTypeValidator
import java.time.Duration

@Configuration
@EnableCaching
class CacheConfig {

    @Bean
    fun cacheManager(
        connectionFactory: RedisConnectionFactory,
        jsonMapper: JsonMapper
    ): CacheManager {

        val validator = BasicPolymorphicTypeValidator.builder()
            .allowIfSubType("com.igorgoulart.backend.")
            .allowIfSubType("java.util.")
            .build()

        val serializer = GenericJacksonJsonRedisSerializer
            .builder { jsonMapper.rebuild() }
            .enableDefaultTyping(validator)
            .build()

        val defaultCache = RedisCacheConfiguration.defaultCacheConfig()
            .entryTtl(Duration.ofMinutes(5))
            .disableCachingNullValues()
            .prefixCacheNameWith("smartpos:")
            .serializeValuesWith(
                RedisSerializationContext.SerializationPair.fromSerializer(serializer)
            )

        return RedisCacheManager.builder(connectionFactory)
            .cacheDefaults(defaultCache)
            .transactionAware()
            .build()
    }
}