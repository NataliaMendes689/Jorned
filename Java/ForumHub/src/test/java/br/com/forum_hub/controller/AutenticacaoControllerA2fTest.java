package br.com.forum_hub.controller;

import br.com.forum_hub.domain.autenticacao.DadosA2F;
import br.com.forum_hub.domain.autenticacao.DadosLogin;
import br.com.forum_hub.domain.autenticacao.TokenService;
import br.com.forum_hub.domain.perfil.Perfil;
import br.com.forum_hub.domain.usuario.DadosCadastroUsuario;
import br.com.forum_hub.domain.usuario.TipoA2F;
import br.com.forum_hub.domain.usuario.Usuario;
import br.com.forum_hub.domain.usuario.UsuarioRepository;
import br.com.forum_hub.infra.email.EmailService;
import br.com.forum_hub.infra.seguranca.otp.OtpEmailService;
import br.com.forum_hub.infra.seguranca.totp.TotpService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AutenticacaoControllerA2fTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private TokenService tokenService;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private TotpService totpService;

    @Mock
    private EmailService emailService;

    private OtpEmailService otpEmailService;
    private AutenticacaoController controller;
    private Usuario usuario;

    @BeforeEach
    void preparar() {
        otpEmailService = new OtpEmailService();
        controller = new AutenticacaoController(
                authenticationManager,
                tokenService,
                usuarioRepository,
                totpService,
                otpEmailService,
                emailService);
        usuario = new Usuario(
                new DadosCadastroUsuario("ana@example.com", "senha123", "Ana Silva", "anasilva", "Bio", "Mini"),
                "hash",
                new Perfil());
    }

    @Test
    void loginComA2fEmailEnviaOtpEExigeSegundoFator() {
        usuario.ativarA2f(TipoA2F.EMAIL);
        Authentication auth = new UsernamePasswordAuthenticationToken(usuario, null, usuario.getAuthorities());
        when(authenticationManager.authenticate(any())).thenReturn(auth);

        var resposta = controller.efetuarLogin(new DadosLogin("ana@example.com", "senha123"));

        assertThat(resposta.getBody()).isNotNull();
        assertThat(resposta.getBody().a2f()).isTrue();
        assertThat(resposta.getBody().tokenAcesso()).isNull();
        assertThat(usuario.getCodigoOtpEmail()).matches("\\d{6}");
        verify(usuarioRepository).save(usuario);
        verify(emailService).enviarEmailCodigoA2f(usuario, usuario.getCodigoOtpEmail());
    }

    @Test
    void verificarSegundoFatorEmailValidaCodigoELimpaOtp() {
        usuario.ativarA2f(TipoA2F.EMAIL);
        String codigo = otpEmailService.gerarCodigo();
        usuario.registrarCodigoOtpEmail(codigo, otpEmailService.calcularExpiracao());

        when(usuarioRepository.findByEmailIgnoreCaseAndVerificadoTrueAndAtivoTrue("ana@example.com"))
                .thenReturn(Optional.of(usuario));
        when(tokenService.gerarToken(usuario)).thenReturn("jwt-acesso");
        when(tokenService.gerarRefreshToken(usuario)).thenReturn("jwt-refresh");

        var resposta = controller.verificarSegundoFator(new DadosA2F("ana@example.com", codigo));

        assertThat(resposta.getBody()).isNotNull();
        assertThat(resposta.getBody().tokenAcesso()).isEqualTo("jwt-acesso");
        assertThat(resposta.getBody().refreshToken()).isEqualTo("jwt-refresh");
        assertThat(resposta.getBody().a2f()).isFalse();
        assertThat(usuario.getCodigoOtpEmail()).isNull();

        // Reutilização do mesmo código deve falhar
        assertThatThrownBy(() -> controller.verificarSegundoFator(new DadosA2F("ana@example.com", codigo)))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void verificarSegundoFatorTotpContinuaFuncionando() {
        usuario.gerarSecret("SECRET");
        usuario.ativarA2f(TipoA2F.TOTP);
        when(usuarioRepository.findByEmailIgnoreCaseAndVerificadoTrueAndAtivoTrue("ana@example.com"))
                .thenReturn(Optional.of(usuario));
        when(totpService.verificarCodigo("112233", usuario)).thenReturn(true);
        when(tokenService.gerarToken(usuario)).thenReturn("jwt-totp");
        when(tokenService.gerarRefreshToken(usuario)).thenReturn("refresh-totp");

        var resposta = controller.verificarSegundoFator(new DadosA2F("ana@example.com", "112233"));

        assertThat(resposta.getBody()).isNotNull();
        assertThat(resposta.getBody().tokenAcesso()).isEqualTo("jwt-totp");
    }
}
