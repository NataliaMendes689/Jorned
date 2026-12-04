package br.com.dio.bootcamp;

import java.time.LocalDate;

/**
 * Certificado de conclusão, emitido só quando todos os conteúdos do bootcamp foram concluídos.
 */
public record Certificado(String codigo, String dev, String bootcamp, int horas, int xp, LocalDate concluidoEm) {

    public String texto() {
        return """
                Certificado %s
                Certificamos que %s concluiu o %s em %s,
                com carga horária de %dh e %d XP.""".formatted(
                codigo, dev, bootcamp, Formatos.data(concluidoEm), horas, xp);
    }
}
