package br.com.forum_hub.infra.seguranca.otp;

import br.com.forum_hub.domain.usuario.Usuario;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;

@Service
public class OtpEmailService {

    public static final int MINUTOS_EXPIRACAO = 5;

    private final SecureRandom secureRandom = new SecureRandom();

    public String gerarCodigo() {
        return String.format("%06d", secureRandom.nextInt(1_000_000));
    }

    public LocalDateTime calcularExpiracao() {
        return LocalDateTime.now().plusMinutes(MINUTOS_EXPIRACAO);
    }

    public boolean verificarCodigo(String codigoInformado, Usuario usuario) {
        if (codigoInformado == null || codigoInformado.isBlank()
                || usuario.getCodigoOtpEmail() == null
                || usuario.getExpiracaoOtpEmail() == null) {
            return false;
        }
        if (usuario.getExpiracaoOtpEmail().isBefore(LocalDateTime.now())) {
            return false;
        }
        return MessageDigest.isEqual(
                codigoInformado.trim().getBytes(StandardCharsets.UTF_8),
                usuario.getCodigoOtpEmail().getBytes(StandardCharsets.UTF_8));
    }
}
