package com.alura.agencias.service.cache;

import io.smallrye.mutiny.Uni;
import io.smallrye.mutiny.helpers.test.UniAssertSubscriber;
import io.vertx.mutiny.redis.client.Redis;
import io.vertx.mutiny.redis.client.Request;
import io.vertx.mutiny.redis.client.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

@ExtendWith(MockitoExtension.class)
class RedisCacheServiceTest {

    @Mock
    Redis redisClient;

    @Mock
    Response response;

    private RedisCacheService redisCacheService;

    @BeforeEach
    void setUp() {
        redisCacheService = new RedisCacheService(redisClient);
    }

    @Test
    void deveGerarChavePadronizadaParaAgencia() {
        assertEquals("agencia_10", RedisCacheService.agenciaKey(10L));
    }

    @Test
    void deveArmazenarEExcluirChaveNoRedis() {
        Mockito.when(redisClient.send(Mockito.any(Request.class)))
                .thenReturn(Uni.createFrom().item(response));

        redisCacheService.set("agencia_1", "{\"id\":1}", 3600)
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertCompleted();

        redisCacheService.del("agencia_1")
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertCompleted();

        Mockito.verify(redisClient, Mockito.times(2)).send(Mockito.any(Request.class));
    }

    @Test
    void deveRetornarValorOuNullAoBuscarNoRedis() {
        Mockito.when(response.toString()).thenReturn("{\"id\":1}");
        Mockito.when(redisClient.send(Mockito.any(Request.class)))
                .thenReturn(Uni.createFrom().item(response))
                .thenReturn(Uni.createFrom().nullItem());

        String encontrado = redisCacheService.get("agencia_1")
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertCompleted()
                .getItem();
        assertEquals("{\"id\":1}", encontrado);

        String ausente = redisCacheService.get("agencia_999")
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertCompleted()
                .getItem();
        assertNull(ausente);
    }
}
