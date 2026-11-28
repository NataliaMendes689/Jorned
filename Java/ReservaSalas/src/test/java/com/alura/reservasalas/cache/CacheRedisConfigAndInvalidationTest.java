package com.alura.reservasalas.cache;

import static org.assertj.core.api.Assertions.assertThat;

import com.alura.reservasalas.domain.Sala;
import com.alura.reservasalas.domain.Usuario;
import com.alura.reservasalas.dto.DisponibilidadeSalaResponse;
import com.alura.reservasalas.dto.PaginaDisponibilidadeResponse;
import com.alura.reservasalas.dto.ReservaRequest;
import com.alura.reservasalas.dto.SalaResponse;
import com.alura.reservasalas.repository.ReservaRepository;
import com.alura.reservasalas.repository.SalaRepository;
import com.alura.reservasalas.repository.UsuarioRepository;
import com.alura.reservasalas.service.DisponibilidadeService;
import com.alura.reservasalas.service.ReservaService;
import com.alura.reservasalas.service.SalaService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class CacheRedisConfigAndInvalidationTest {

    @Autowired
    private SalaService salaService;

    @Autowired
    private DisponibilidadeService disponibilidadeService;

    @Autowired
    private ReservaService reservaService;

    @Autowired
    private SalaRepository salaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ReservaRepository reservaRepository;

    @Autowired
    private CacheManager cacheManager;

    private Sala sala;
    private Usuario usuario;

    @BeforeEach
    void preparar() {
        reservaRepository.deleteAll();
        salaRepository.deleteAll();
        usuarioRepository.deleteAll();
        cacheManager.getCacheNames().forEach(name -> cacheManager.getCache(name).clear());

        sala = salaRepository.save(new Sala("Sala Cache", 20, "Andar 3"));
        usuario = usuarioRepository.save(new Usuario("Diana", "diana@example.com"));
    }

    @Test
    void validaNamespacesTtlsESerializacaoRedisParaRecords() {
        ObjectMapper mapper = CacheConfig.criarObjectMapperCache();
        Map<String, RedisCacheConfiguration> configs = CacheConfig.criarConfiguracoesRedis("reserva-salas", mapper);

        assertThat(configs).containsKeys(
                CacheNames.SALAS_LISTA, CacheNames.SALAS_DETALHE, CacheNames.DISPONIBILIDADE);
        assertThat(configs.get(CacheNames.SALAS_LISTA).getTtl()).isEqualTo(Duration.ofMinutes(5));
        assertThat(configs.get(CacheNames.SALAS_DETALHE).getTtl()).isEqualTo(Duration.ofMinutes(10));
        assertThat(configs.get(CacheNames.DISPONIBILIDADE).getTtl()).isEqualTo(Duration.ofMinutes(2));

        assertThat(configs.get(CacheNames.DISPONIBILIDADE).getKeyPrefixFor(CacheNames.DISPONIBILIDADE))
                .isEqualTo("reserva-salas:disponibilidade::");

        @SuppressWarnings("unchecked")
        RedisSerializationContext.SerializationPair<Object> pair =
                (RedisSerializationContext.SerializationPair<Object>)
                        (RedisSerializationContext.SerializationPair<?>)
                                configs.get(CacheNames.DISPONIBILIDADE).getValueSerializationPair();

        PaginaDisponibilidadeResponse original = new PaginaDisponibilidadeResponse(
                List.of(new DisponibilidadeSalaResponse(
                        1L, "Sala Cache", 20, "Andar 3",
                        LocalDateTime.of(2026, 12, 5, 9, 0),
                        LocalDateTime.of(2026, 12, 5, 10, 0),
                        true, 0L)),
                0, 20, 1L, 1);

        var bytes = pair.write(original);
        var restaurado = pair.read(bytes);
        assertThat(restaurado).isEqualTo(original);
    }

    @Test
    void registraMetricasHitMissEInvalidaDisponibilidadeAoCriarECancelarReserva() {
        LocalDateTime inicio = LocalDateTime.of(2026, 12, 5, 14, 0);
        LocalDateTime fim = LocalDateTime.of(2026, 12, 5, 15, 0);

        // Aquecendo caches de salas
        salaService.listar(PageRequest.of(0, 10));
        salaService.listar(PageRequest.of(0, 10));
        SalaResponse detalhe1 = salaService.buscar(sala.getId());
        SalaResponse detalhe2 = salaService.buscar(sala.getId());
        assertThat(detalhe2).isEqualTo(detalhe1);

        // Miss seguido de Hit na disponibilidade
        PaginaDisponibilidadeResponse disp1 = disponibilidadeService.consultarDisponibilidade(
                inicio, fim, sala.getId(), null, null, 0, 10);
        PaginaDisponibilidadeResponse disp2 = disponibilidadeService.consultarDisponibilidade(
                inicio, fim, sala.getId(), null, null, 0, 10);
        assertThat(disp1.conteudo().get(0).disponivel()).isTrue();
        assertThat(disp2.conteudo().get(0).disponivel()).isTrue();

        // Criar reserva deve invalidar cache de disponibilidade após commit
        var criada = reservaService.criar(new ReservaRequest(sala.getId(), usuario.getId(), inicio, fim));

        PaginaDisponibilidadeResponse aposCriacao = disponibilidadeService.consultarDisponibilidade(
                inicio, fim, sala.getId(), null, null, 0, 10);
        assertThat(aposCriacao.conteudo().get(0).disponivel()).isFalse();

        // Cancelar reserva deve invalidar novamente
        reservaService.cancelar(criada.id());
        PaginaDisponibilidadeResponse aposCancelamento = disponibilidadeService.consultarDisponibilidade(
                inicio, fim, sala.getId(), null, null, 0, 10);
        assertThat(aposCancelamento.conteudo().get(0).disponivel()).isTrue();

        MeteredCacheManager metered = (MeteredCacheManager) cacheManager;
        assertThat(metered.coletarEstatisticas())
                .anySatisfy(stat -> {
                    assertThat(stat.cache()).isEqualTo(CacheNames.DISPONIBILIDADE);
                    assertThat(stat.hits()).isGreaterThanOrEqualTo(1L);
                    assertThat(stat.misses()).isGreaterThanOrEqualTo(3L);
                    assertThat(stat.evictions()).isGreaterThanOrEqualTo(2L);
                });
    }
}
