package com.alura.sugestao.service;

import com.alura.sugestao.client.ReservaSalasClient;
import com.alura.sugestao.dto.AceitarSugestaoRequest;
import com.alura.sugestao.dto.CriarReservaClientRequest;
import com.alura.sugestao.dto.DisponibilidadeSalaDto;
import com.alura.sugestao.dto.PaginaDisponibilidadeDto;
import com.alura.sugestao.dto.ReservaCriadaDto;
import com.alura.sugestao.dto.SugestaoAceitaEvent;
import com.alura.sugestao.dto.SugestaoHorarioResponse;
import com.alura.sugestao.dto.SugestaoRequest;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.opentelemetry.api.trace.Span;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.BadRequestException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.logging.Logger;

@ApplicationScoped
public class SugestaoHorarioService {

    private static final Logger LOG = Logger.getLogger(SugestaoHorarioService.class);

    private final ReservaSalasClient reservaSalasClient;
    private final MeterRegistry meterRegistry;
    private final List<SugestaoAceitaEvent> historicoEventos = new CopyOnWriteArrayList<>();

    public SugestaoHorarioService(
            @RestClient ReservaSalasClient reservaSalasClient,
            MeterRegistry meterRegistry) {
        this.reservaSalasClient = reservaSalasClient;
        this.meterRegistry = meterRegistry;
    }

    public List<SugestaoHorarioResponse> sugerir(SugestaoRequest request) {
        if (!request.fimDesejado().isAfter(request.inicioDesejado())) {
            throw new BadRequestException("O horário fimDesejado deve ser posterior ao inicioDesejado.");
        }

        int toleranciaHoras = request.toleranciaHoras() == null ? 2 : request.toleranciaHoras();
        int limite = request.limiteSugestoes() == null ? 5 : request.limiteSugestoes();
        String localizacao = (request.localizacao() == null || request.localizacao().isBlank())
                ? null
                : request.localizacao().trim();
        Duration duracao = Duration.between(request.inicioDesejado(), request.fimDesejado());

        List<Integer> offsetsHoras = gerarOffsetsHoras(toleranciaHoras);
        Map<String, SugestaoHorarioResponse> candidatos = new LinkedHashMap<>();

        coletarCandidatos(request, localizacao, duracao, offsetsHoras, candidatos);

        // Fallback sem filtro de localização se nenhuma sala foi encontrada na localização desejada
        if (candidatos.isEmpty() && localizacao != null) {
            coletarCandidatos(request, null, duracao, offsetsHoras, candidatos);
        }

        Counter.builder("sugestoes.consultadas.quarkus.total")
                .description("Consultas de sugestão de horários realizadas")
                .register(meterRegistry)
                .increment();

        return candidatos.values().stream()
                .sorted(Comparator
                        .comparingDouble(SugestaoHorarioResponse::pontuacao).reversed()
                        .thenComparingLong(SugestaoHorarioResponse::deslocamentoMinutos)
                        .thenComparingInt(SugestaoHorarioResponse::capacidade)
                        .thenComparingLong(SugestaoHorarioResponse::salaId))
                .limit(limite)
                .toList();
    }

    public SugestaoAceitaEvent aceitarSugestao(String sugestaoId, AceitarSugestaoRequest request) {
        if (!request.fim().isAfter(request.inicio())) {
            throw new BadRequestException("O horário de fim deve ser posterior ao início.");
        }

        Long reservaId = null;
        if (request.criarReserva()) {
            ReservaCriadaDto criada = reservaSalasClient.criarReserva(new CriarReservaClientRequest(
                    request.salaId(), request.usuarioId(), request.inicio(), request.fim()));
            reservaId = criada != null ? criada.id() : null;
        }

        String traceId = Span.current().getSpanContext().isValid()
                ? Span.current().getSpanContext().getTraceId()
                : "sem-trace";

        SugestaoAceitaEvent evento = new SugestaoAceitaEvent(
                sugestaoId,
                request.salaId(),
                request.salaNome(),
                request.usuarioId(),
                request.inicio(),
                request.fim(),
                request.pontuacao() == null ? 100.0 : request.pontuacao(),
                request.motivo() == null ? "Sugestão aceita pelo usuário" : request.motivo(),
                reservaId,
                traceId,
                Instant.now());

        reservaSalasClient.publicarSugestaoAceita(evento);
        historicoEventos.add(evento);

        Counter.builder("sugestoes.aceitas.quarkus.total")
                .description("Total de sugestões aceitas no serviço Quarkus")
                .tag("sala", request.salaNome())
                .register(meterRegistry)
                .increment();

        LOG.infof("SugestaoAceita publicada sugestaoId=%s sala=%s reservaId=%s",
                sugestaoId, request.salaNome(), reservaId);
        return evento;
    }

    public List<SugestaoAceitaEvent> listarEventosAceitos() {
        return List.copyOf(historicoEventos);
    }

    private void coletarCandidatos(
            SugestaoRequest request,
            String filtroLocalizacao,
            Duration duracao,
            List<Integer> offsetsHoras,
            Map<String, SugestaoHorarioResponse> candidatos) {
        for (int offset : offsetsHoras) {
            LocalDateTime inicioJanela = request.inicioDesejado().plusHours(offset);
            LocalDateTime fimJanela = inicioJanela.plus(duracao);

            PaginaDisponibilidadeDto pagina = reservaSalasClient.consultarDisponibilidade(
                    inicioJanela.toString(),
                    fimJanela.toString(),
                    request.capacidadeMinima(),
                    filtroLocalizacao,
                    0,
                    20);

            if (pagina == null || pagina.conteudo() == null) {
                continue;
            }

            long deslocamentoMin = Math.abs(Duration.between(request.inicioDesejado(), inicioJanela).toMinutes());
            for (DisponibilidadeSalaDto sala : pagina.conteudo()) {
                if (!sala.disponivel() || sala.conflitosAtivos() > 0) {
                    continue;
                }
                String chave = sala.salaId() + "|" + inicioJanela;
                candidatos.putIfAbsent(
                        chave,
                        avaliarSugestao(sala, inicioJanela, fimJanela, deslocamentoMin, request));
            }
        }
    }

    /**
     * Critérios de pontuação:
     * - Horário: +50 base para horário exato, -0.25 por minuto de deslocamento (mínimo 0)
     * - Capacidade: +30 base, -2 por assento excedente sobre capacidadeMinima (mínimo 0)
     * - Localização: +25 bônus se corresponder ao filtro solicitado
     */
    private static SugestaoHorarioResponse avaliarSugestao(
            DisponibilidadeSalaDto sala,
            LocalDateTime inicio,
            LocalDateTime fim,
            long deslocamentoMinutos,
            SugestaoRequest request) {
        double pontosHorario = Math.max(0.0, 50.0 - (deslocamentoMinutos * 0.25));
        int excessoCapacidade = Math.max(0, sala.capacidade() - request.capacidadeMinima());
        double pontosCapacidade = Math.max(0.0, 30.0 - (excessoCapacidade * 2.0));
        boolean localCorrespondente = request.localizacao() != null
                && !request.localizacao().isBlank()
                && sala.localizacao() != null
                && sala.localizacao().toLowerCase().contains(request.localizacao().trim().toLowerCase());
        double pontosLocal = localCorrespondente ? 25.0 : 0.0;

        double pontuacao = pontosHorario + pontosCapacidade + pontosLocal;
        String motivo = String.format(
                "deslocamento=%dmin, excessoCapacidade=%d, localCompativel=%s",
                deslocamentoMinutos, excessoCapacidade, localCorrespondente);

        return new SugestaoHorarioResponse(
                UUID.randomUUID().toString(),
                sala.salaId(),
                sala.salaNome(),
                sala.capacidade(),
                sala.localizacao(),
                inicio,
                fim,
                deslocamentoMinutos,
                pontuacao,
                motivo);
    }

    private static List<Integer> gerarOffsetsHoras(int toleranciaHoras) {
        List<Integer> offsets = new ArrayList<>();
        offsets.add(0);
        for (int h = 1; h <= toleranciaHoras; h++) {
            offsets.add(h);
            offsets.add(-h);
        }
        return offsets;
    }
}
