package com.alura.reservasalas.cache;

import com.alura.reservasalas.dto.PaginaDisponibilidadeResponse;
import com.alura.reservasalas.dto.SalaResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

@Configuration
@EnableCaching
public class CacheConfig {

    @Bean
    public CacheManager cacheManager(
            MeterRegistry meterRegistry,
            org.springframework.beans.factory.ObjectProvider<RedisConnectionFactory> redisConnectionFactoryProvider,
            @Value("${app.cache.provider:local}") String provider,
            @Value("${app.cache.namespace:reserva-salas}") String namespace) {
        if ("redis".equalsIgnoreCase(provider)) {
            RedisConnectionFactory connectionFactory = redisConnectionFactoryProvider.getIfAvailable();
            if (connectionFactory == null) {
                throw new IllegalStateException("app.cache.provider=redis exige RedisConnectionFactory configurada.");
            }
            ObjectMapper mapper = criarObjectMapperCache();
            Map<String, RedisCacheConfiguration> configs = criarConfiguracoesRedis(namespace, mapper);
            RedisCacheManager redisCacheManager = RedisCacheManager.builder(connectionFactory)
                    .cacheDefaults(configBase(namespace, Duration.ofMinutes(5)))
                    .withInitialCacheConfigurations(configs)
                    .build();
            redisCacheManager.initializeCaches();
            return new MeteredCacheManager(redisCacheManager, meterRegistry);
        }

        ConcurrentMapCacheManager local = new ConcurrentMapCacheManager(
                CacheNames.SALAS_LISTA,
                CacheNames.SALAS_DETALHE,
                CacheNames.DISPONIBILIDADE);
        return new MeteredCacheManager(local, meterRegistry);
    }

    public static ObjectMapper criarObjectMapperCache() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return mapper;
    }

    public static Map<String, RedisCacheConfiguration> criarConfiguracoesRedis(
            String namespace, ObjectMapper mapper) {
        return Map.of(
                CacheNames.SALAS_LISTA,
                configTipada(namespace, Duration.ofMinutes(5), mapper, PaginaSalaCache.class),
                CacheNames.SALAS_DETALHE,
                configTipada(namespace, Duration.ofMinutes(10), mapper, SalaResponse.class),
                CacheNames.DISPONIBILIDADE,
                configTipada(namespace, Duration.ofMinutes(2), mapper, PaginaDisponibilidadeResponse.class));
    }

    private static RedisCacheConfiguration configBase(String namespace, Duration ttl) {
        String prefix = (namespace == null || namespace.isBlank() ? "reserva-salas" : namespace.trim()) + ":";
        return RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(ttl)
                .disableCachingNullValues()
                .prefixCacheNameWith(prefix)
                .serializeKeysWith(RedisSerializationContext.SerializationPair
                        .fromSerializer(new StringRedisSerializer()));
    }

    private static <T> RedisCacheConfiguration configTipada(
            String namespace, Duration ttl, ObjectMapper mapper, Class<T> type) {
        Jackson2JsonRedisSerializer<T> serializer = new Jackson2JsonRedisSerializer<>(mapper, type);
        return configBase(namespace, ttl)
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(serializer));
    }
}
