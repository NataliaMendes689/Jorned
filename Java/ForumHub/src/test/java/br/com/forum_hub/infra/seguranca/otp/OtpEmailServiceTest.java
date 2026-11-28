package br.com.forum_hub.infra.seguranca.otp;

import br.com.forum_hub.domain.perfil.Perfil;
import br.com.forum_hub.domain.usuario.DadosCadastroUsuario;
import br.com.forum_hub.domain.usuario.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class OtpEmailServiceTest {

    private OtpEmailService otpEmailService;
    private Usuario usuario;

    @BeforeEach
    void preparar() {
        otpEmailService = new OtpEmailService();
        usuario = new Usuario(
                new DadosCadastroUsuario("ana@example.com", "senha123", "Ana Silva", "anasilva", "Bio", "Mini"),
                "hash",
                new Perfil());
    }

    @Test
    void geraCodigoNumericoDeSeisDigitos() {
        String codigo = otpEmailService.gerarCodigo();
        assertThat(codigo).matches("\\d{6}");
    }

    @Test
    void validaCodigoDentroDoPrazoERejeitaInvalidoOuExpirado() {
        usuario.registrarCodigoOtpEmail("123456", LocalDateTime.now().plusMinutes(5));

        assertThat(otpEmailService.verificarCodigo("123456", usuario)).isTrue();
        assertThat(otpEmailService.verificarCodigo(" 123456 ", usuario)).isTrue();
        assertThat(otpEmailService.verificarCodigo("654321", usuario)).isFalse();
        assertThat(otpEmailService.verificarCodigo(null, usuario)).isFalse();

        usuario.registrarCodigoOtpEmail("123456", LocalDateTime.now().minusSeconds(1));
        assertThat(otpEmailService.verificarCodigo("123456", usuario)).isFalse();
    }
}
