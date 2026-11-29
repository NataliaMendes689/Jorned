package br.com.alura.reservasalas.users.service;

import br.com.alura.reservasalas.users.domain.Role;
import br.com.alura.reservasalas.users.domain.TokenRevogado;
import br.com.alura.reservasalas.users.domain.Usuario;
import br.com.alura.reservasalas.users.dto.Ativar2faResponse;
import br.com.alura.reservasalas.users.dto.LoginRequest;
import br.com.alura.reservasalas.users.dto.RegistroRequest;
import br.com.alura.reservasalas.users.dto.TokenResponse;
import br.com.alura.reservasalas.users.dto.UsuarioResponse;
import br.com.alura.reservasalas.users.exception.AutenticacaoException;
import br.com.alura.reservasalas.users.exception.RegraNegocioException;
import br.com.alura.reservasalas.users.repository.TokenRevogadoRepository;
import br.com.alura.reservasalas.users.repository.UsuarioRepository;
import br.com.alura.reservasalas.users.security.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final TokenRevogadoRepository tokenRevogadoRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TotpService totpService;

    @Transactional
    public UsuarioResponse registrar(RegistroRequest request) {
        if (usuarioRepository.existsByEmail(request.email())) {
            throw new RegraNegocioException("Email ja cadastrado");
        }
        Usuario usuario = new Usuario();
        usuario.setNome(request.nome());
        usuario.setEmail(request.email());
        usuario.setSenhaHash(passwordEncoder.encode(request.senha()));
        usuario.setRole(request.role() != null ? request.role() : Role.USER);

        Usuario salvo = usuarioRepository.save(usuario);
        log.info("Usuario registrado: id={}, role={}", salvo.getId(), salvo.getRole());
        return toResponse(salvo);
    }

    public TokenResponse login(LoginRequest request) {
        Usuario usuario = usuarioRepository.findByEmail(request.email())
                .orElseThrow(() -> new AutenticacaoException("Credenciais invalidas", false));

        if (!passwordEncoder.matches(request.senha(), usuario.getSenhaHash())) {
            throw new AutenticacaoException("Credenciais invalidas", false);
        }

        if (usuario.isTotpAtivo()) {
            if (!totpService.validarCodigo(usuario.getTotpSecret(), request.codigoTotp())) {
                throw new AutenticacaoException("Codigo TOTP obrigatorio ou invalido", true);
            }
        }

        return new TokenResponse(jwtService.gerarToken(usuario));
    }

    @Transactional
    public Ativar2faResponse iniciarAtivacao2fa(Long usuarioId) {
        Usuario usuario = buscarUsuario(usuarioId);
        String segredo = totpService.gerarSegredo();
        usuario.setTotpSecret(segredo);
        usuario.setTotpAtivo(false);
        usuarioRepository.save(usuario);

        return new Ativar2faResponse(
                totpService.mascararSegredo(segredo),
                segredo,
                totpService.gerarOtpAuthUri(usuario.getEmail(), segredo)
        );
    }

    @Transactional
    public UsuarioResponse confirmar2fa(Long usuarioId, String codigo) {
        Usuario usuario = buscarUsuario(usuarioId);
        if (!totpService.validarCodigo(usuario.getTotpSecret(), codigo)) {
            throw new AutenticacaoException("Codigo TOTP invalido para ativacao", true);
        }
        usuario.setTotpAtivo(true);
        return toResponse(usuarioRepository.save(usuario));
    }

    @Transactional
    public UsuarioResponse desativar2fa(Long usuarioId, String codigo) {
        Usuario usuario = buscarUsuario(usuarioId);
        if (usuario.isTotpAtivo() && !totpService.validarCodigo(usuario.getTotpSecret(), codigo)) {
            throw new AutenticacaoException("Codigo TOTP invalido para desativacao", true);
        }
        usuario.setTotpAtivo(false);
        usuario.setTotpSecret(null);
        return toResponse(usuarioRepository.save(usuario));
    }

    @Transactional
    public void logout(String jti) {
        if (jti != null && !tokenRevogadoRepository.existsByJti(jti)) {
            tokenRevogadoRepository.save(new TokenRevogado(jti));
        }
    }

    public UsuarioResponse buscarPerfil(Long usuarioId) {
        return toResponse(buscarUsuario(usuarioId));
    }

    public List<UsuarioResponse> listarTodos() {
        return usuarioRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    private Usuario buscarUsuario(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new AutenticacaoException("Usuario nao encontrado", false));
    }

    private UsuarioResponse toResponse(Usuario u) {
        return new UsuarioResponse(u.getId(), u.getNome(), u.getEmail(), u.getRole(), u.isTotpAtivo());
    }
}
