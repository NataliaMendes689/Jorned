package br.com.alura.reservasalas.users.service;

import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.time.Instant;

/**
 * Local TOTP (RFC 6238, 6 digits, 30s time step, HMAC-SHA1) generator and verifier.
 */
@Service
public class TotpService {

    private static final String BASE32_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final int SECRET_BYTES = 20;
    private static final long STEP_SECONDS = 30L;
    private static final int DIGITS = 6;
    private final SecureRandom random = new SecureRandom();

    public String gerarSegredo() {
        byte[] buffer = new byte[SECRET_BYTES];
        random.nextBytes(buffer);
        return encodeBase32(buffer);
    }

    public String gerarOtpAuthUri(String email, String segredo) {
        String encodedEmail = URLEncoder.encode(email, StandardCharsets.UTF_8);
        return "otpauth://totp/ReservaSalas:" + encodedEmail + "?secret=" + segredo + "&issuer=ReservaSalas";
    }

    public String mascararSegredo(String segredo) {
        if (segredo == null || segredo.length() <= 4) {
            return "****";
        }
        return "*".repeat(segredo.length() - 4) + segredo.substring(segredo.length() - 4);
    }

    public String gerarCodigoAtual(String segredo) {
        long counter = Instant.now().getEpochSecond() / STEP_SECONDS;
        return gerarCodigoParaContador(segredo, counter);
    }

    public boolean validarCodigo(String segredo, String codigo) {
        if (segredo == null || segredo.isBlank() || codigo == null || !codigo.matches("\\d{6}")) {
            return false;
        }
        long currentCounter = Instant.now().getEpochSecond() / STEP_SECONDS;
        for (long offset = -1; offset <= 1; offset++) {
            if (gerarCodigoParaContador(segredo, currentCounter + offset).equals(codigo)) {
                return true;
            }
        }
        return false;
    }

    private String gerarCodigoParaContador(String segredo, long counter) {
        byte[] key = decodeBase32(segredo);
        byte[] data = ByteBuffer.allocate(8).putLong(counter).array();
        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(key, "HmacSHA1"));
            byte[] hash = mac.doFinal(data);
            int offset = hash[hash.length - 1] & 0x0F;
            int binary = ((hash[offset] & 0x7F) << 24)
                    | ((hash[offset + 1] & 0xFF) << 16)
                    | ((hash[offset + 2] & 0xFF) << 8)
                    | (hash[offset + 3] & 0xFF);
            int otp = binary % (int) Math.pow(10, DIGITS);
            return String.format("%0" + DIGITS + "d", otp);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Erro ao calcular codigo TOTP", e);
        }
    }

    private String encodeBase32(byte[] data) {
        StringBuilder sb = new StringBuilder();
        int buffer = 0;
        int bitsLeft = 0;
        for (byte b : data) {
            buffer = (buffer << 8) | (b & 0xFF);
            bitsLeft += 8;
            while (bitsLeft >= 5) {
                int index = (buffer >> (bitsLeft - 5)) & 0x1F;
                bitsLeft -= 5;
                sb.append(BASE32_ALPHABET.charAt(index));
            }
        }
        if (bitsLeft > 0) {
            int index = (buffer << (5 - bitsLeft)) & 0x1F;
            sb.append(BASE32_ALPHABET.charAt(index));
        }
        return sb.toString();
    }

    private byte[] decodeBase32(String encoded) {
        String clean = encoded.trim().toUpperCase().replace("=", "");
        byte[] out = new byte[(clean.length() * 5) / 8];
        int buffer = 0;
        int bitsLeft = 0;
        int count = 0;
        for (int i = 0; i < clean.length(); i++) {
            int val = BASE32_ALPHABET.indexOf(clean.charAt(i));
            if (val < 0) {
                throw new IllegalArgumentException("Segredo Base32 invalido");
            }
            buffer = (buffer << 5) | val;
            bitsLeft += 5;
            if (bitsLeft >= 8) {
                out[count++] = (byte) ((buffer >> (bitsLeft - 8)) & 0xFF);
                bitsLeft -= 8;
            }
        }
        return out;
    }
}
