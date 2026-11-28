package br.com.forum_hub.domain.usuario;

import br.com.forum_hub.domain.perfil.Perfil;
import br.com.forum_hub.domain.perfil.PerfilRepository;
import br.com.forum_hub.infra.email.EmailService;
import br.com.forum_hub.infra.exception.RegraDeNegocioException;
import br.com.forum_hub.infra.seguranca.HierarquiaService;
import br.com.forum_hub.infra.seguranca.otp.OtpEmailService;
import br.com.forum_hub.infra.seguranca.totp.TotpService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceA2fTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private EmailService emailService;

    @Mock
    private PerfilRepository perfilRepository;

    @Mock
    private HierarquiaService hierarquiaService;

    @Mock
    private TotpService totpService;

    private OtpEmailService otpEmailService;
    private UsuarioService usuarioService;
    private Usuario usuario;

    @BeforeEach
    void preparar() {
        otpEmailService = new OtpEmailService();
        usuarioService = new UsuarioService(
                usuarioRepository,
                passwordEncoder,
                emailService,
                perfilRepository,
                hierarquiaService,
                totpService,
                otpEmailService);
        usuario = new Usuario(
                new DadosCadastroUsuario("ana@example.com", "senha123", "Ana Silva", "anasilva", "Bio", "Mini"),
                "hash",
                new Perfil());
        ReflectionTestUtils.setField(usuario, "id", 1L);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
    }

    @Test
    void configuraEAtivaA2fPorEmailComSucesso() {
        String resposta = usuarioService.configurarA2f(TipoA2F.EMAIL, usuario);

        assertThat(resposta).contains("e-mail");
        assertThat(usuario.getTipoA2f()).isEqualTo(TipoA2F.EMAIL);
        assertThat(usuario.getCodigoOtpEmail()).matches("\\d{6}");
        assertThat(usuario.getExpiracaoOtpEmail()).isNotNull();
        verify(emailService).enviarEmailCodigoA2f(usuario, usuario.getCodigoOtpEmail());

        String codigoGerado = usuario.getCodigoOtpEmail();
        usuarioService.ativarA2f(codigoGerado, TipoA2F.EMAIL, usuario);

        assertThat(usuario.isA2fAtiva()).isTrue();
        assertThat(usuario.usaA2fPorEmail()).isTrue();
        assertThat(usuario.getCodigoOtpEmail()).isNull();
    }

    @Test
    void rejeitaAtivacaoPorEmailComCodigoInvalido() {
        usuarioService.configurarA2f(TipoA2F.EMAIL, usuario);

        assertThatThrownBy(() -> usuarioService.ativarA2f("000000", TipoA2F.EMAIL, usuario))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("Código inválido");
        assertThat(usuario.isA2fAtiva()).isFalse();
    }

    @Test
    void mantemCompatibilidadeComConfiguracaoEAtivacaoTotp() {
        when(totpService.gerarSecret()).thenReturn("SECRETBASE32");
        when(totpService.gerarQrCode(usuario)).thenReturn("otpauth://totp/ForumHub");
        when(totpService.verificarCodigo("654321", usuario)).thenReturn(true);

        String qr = usuarioService.configurarA2f(TipoA2F.TOTP, usuario);
        assertThat(qr).isEqualTo("otpauth://totp/ForumHub");
        assertThat(usuario.getTipoA2f()).isEqualTo(TipoA2F.TOTP);

        usuarioService.ativarA2f("654321", usuario);
        assertThat(usuario.isA2fAtiva()).isTrue();
        assertThat(usuario.usaA2fPorEmail()).isFalse();
    }
}
