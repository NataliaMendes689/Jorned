package br.com.alura.reservasalas.bookings.controller;

import br.com.alura.reservasalas.bookings.dto.MetricasResponse;
import br.com.alura.reservasalas.bookings.dto.ReservaRequest;
import br.com.alura.reservasalas.bookings.dto.ReservaResponse;
import br.com.alura.reservasalas.bookings.messaging.AnaliseReservaConsumer;
import br.com.alura.reservasalas.bookings.messaging.NotificacaoReservaConsumer;
import br.com.alura.reservasalas.bookings.security.AuthenticatedUser;
import br.com.alura.reservasalas.bookings.service.ReservaService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/reservas")
@SecurityRequirement(name = "bearerAuth")
public class ReservaController {

    private final ReservaService reservaService;
    private final ObjectProvider<NotificacaoReservaConsumer> notificacaoConsumer;
    private final ObjectProvider<AnaliseReservaConsumer> analiseConsumer;

    public ReservaController(
            ReservaService reservaService,
            ObjectProvider<NotificacaoReservaConsumer> notificacaoConsumer,
            ObjectProvider<AnaliseReservaConsumer> analiseConsumer
    ) {
        this.reservaService = reservaService;
        this.notificacaoConsumer = notificacaoConsumer;
        this.analiseConsumer = analiseConsumer;
    }

    @PostMapping
    public ResponseEntity<ReservaResponse> criar(
            @RequestBody @Valid ReservaRequest request,
            @AuthenticationPrincipal AuthenticatedUser user,
            Authentication authentication
    ) {
        String token = authentication.getCredentials() != null ? authentication.getCredentials().toString() : "";
        return ResponseEntity.status(HttpStatus.CREATED).body(reservaService.criar(request, user, token));
    }

    @GetMapping
    public ResponseEntity<List<ReservaResponse>> listar(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(reservaService.listar(user));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ReservaResponse> buscarPorId(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return ResponseEntity.ok(reservaService.buscarPorId(id, user));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancelar(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        reservaService.cancelar(id, user);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/metricas")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MetricasResponse> metricas() {
        NotificacaoReservaConsumer notif = notificacaoConsumer.getIfAvailable();
        AnaliseReservaConsumer analise = analiseConsumer.getIfAvailable();
        return ResponseEntity.ok(new MetricasResponse(
                notif != null ? notif.totalProcessadas() : 0,
                analise != null ? analise.totalEventos() : 0,
                analise != null ? analise.totalMinutos() : 0L
        ));
    }
}
