package br.com.alura.reservasalas.users.controller;

import br.com.alura.reservasalas.users.dto.Ativar2faResponse;
import br.com.alura.reservasalas.users.dto.CodigoTotpRequest;
import br.com.alura.reservasalas.users.dto.LoginRequest;
import br.com.alura.reservasalas.users.dto.RegistroRequest;
import br.com.alura.reservasalas.users.dto.TokenResponse;
import br.com.alura.reservasalas.users.dto.UsuarioResponse;
import br.com.alura.reservasalas.users.security.AuthenticatedUser;
import br.com.alura.reservasalas.users.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/registrar")
    public ResponseEntity<UsuarioResponse> registrar(@RequestBody @Valid RegistroRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.registrar(request));
    }

    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@RequestBody @Valid LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/2fa/ativar")
    public ResponseEntity<Ativar2faResponse> ativar2fa(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(authService.iniciarAtivacao2fa(user.id()));
    }

    @PostMapping("/2fa/confirmar")
    public ResponseEntity<UsuarioResponse> confirmar2fa(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestBody @Valid CodigoTotpRequest request
    ) {
        return ResponseEntity.ok(authService.confirmar2fa(user.id(), request.codigo()));
    }

    @PostMapping("/2fa/desativar")
    public ResponseEntity<UsuarioResponse> desativar2fa(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestBody @Valid CodigoTotpRequest request
    ) {
        return ResponseEntity.ok(authService.desativar2fa(user.id(), request.codigo()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@AuthenticationPrincipal AuthenticatedUser user) {
        authService.logout(user.jti());
        return ResponseEntity.noContent().build();
    }
}
