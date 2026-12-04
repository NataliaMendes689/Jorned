package br.com.dio.bootcamp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.dio.bootcamp.DesafioDeProjeto.Dificuldade;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ConteudoTest {

    private static final LocalDate DIA = LocalDate.of(2030, 3, 10);

    @Test
    void cursoValeXpPadraoPorHora() {
        Curso curso = new Curso("  Fundamentos de Java ", "Sintaxe e tipos", 8);
        assertEquals("Fundamentos de Java", curso.titulo());
        assertEquals("Sintaxe e tipos", curso.descricao());
        assertEquals(8, curso.cargaHoraria());
        assertEquals(80, curso.xp());
        assertEquals(8, curso.horas());
        assertTrue(curso.disponivelEm(LocalDate.MIN));
    }

    @Test
    void mentoriaValeBonusFixoESoFicaDisponivelNoDia() {
        Mentoria mentoria = new Mentoria("Carreira", "Ao vivo", DIA);
        assertEquals(30, mentoria.xp());
        assertEquals(2, mentoria.horas());
        assertEquals(DIA, mentoria.data());
        assertFalse(mentoria.disponivelEm(DIA.minusDays(1)));
        assertTrue(mentoria.disponivelEm(DIA));
        assertTrue(mentoria.disponivelEm(DIA.plusDays(1)));
    }

    @ParameterizedTest
    @CsvSource({"BASICO, 50, 4, básico", "INTERMEDIARIO, 100, 8, intermediário", "AVANCADO, 150, 16, avançado"})
    void desafioEscalaComDificuldade(Dificuldade dificuldade, int xp, int horas, String rotulo) {
        DesafioDeProjeto desafio = new DesafioDeProjeto("API", "CRUD", dificuldade);
        assertEquals(dificuldade, desafio.dificuldade());
        assertEquals(xp, desafio.xp());
        assertEquals(horas, desafio.horas());
        assertEquals(rotulo, dificuldade.rotulo());
    }

    @Test
    void xpEPolimorficoSobreAHierarquiaSelada() {
        List<Conteudo> conteudos = List.of(
                new Curso("A", "a", 4),
                new Mentoria("B", "b", DIA),
                new DesafioDeProjeto("C", "c", Dificuldade.AVANCADO));
        assertEquals(40 + 30 + 150, conteudos.stream().mapToInt(Conteudo::xp).sum());
    }

    @Test
    void resumoDescreveCadaTipo() {
        assertEquals("Curso 'Java' (8h, 80 XP)", new Curso("Java", "d", 8).resumo());
        assertEquals("Mentoria 'Carreira' em 10/03/2030 (30 XP)", new Mentoria("Carreira", "d", DIA).toString());
        assertEquals("Desafio de projeto 'API' (básico, 50 XP)",
                new DesafioDeProjeto("API", "d", Dificuldade.BASICO).resumo());
    }

    @Test
    void recusaDadosInvalidos() {
        assertEquals("Título é obrigatório",
                assertThrows(IllegalArgumentException.class, () -> new Curso(null, "d", 1)).getMessage());
        assertEquals("Descrição é obrigatório",
                assertThrows(IllegalArgumentException.class, () -> new Curso("t", "  ", 1)).getMessage());
        assertEquals("Carga horária deve estar entre 1 e 200, recebido 0",
                assertThrows(IllegalArgumentException.class, () -> new Curso("t", "d", 0)).getMessage());
        assertThrows(IllegalArgumentException.class, () -> new Curso("t", "d", 201));
        assertEquals("Data da mentoria é obrigatório",
                assertThrows(IllegalArgumentException.class, () -> new Mentoria("t", "d", null)).getMessage());
        assertThrows(IllegalArgumentException.class, () -> new DesafioDeProjeto("t", "d", null));
    }

    @Test
    void periodoEhFechadoNasDuasPontas() {
        Periodo periodo = new Periodo(DIA, DIA.plusDays(2));
        assertFalse(periodo.contem(DIA.minusDays(1)));
        assertTrue(periodo.contem(DIA));
        assertTrue(periodo.contem(DIA.plusDays(2)));
        assertFalse(periodo.contem(DIA.plusDays(3)));
        assertEquals("10/03/2030 a 12/03/2030", periodo.toString());
        assertEquals("O fim (09/03/2030) não pode ser anterior ao início (10/03/2030)",
                assertThrows(IllegalArgumentException.class, () -> new Periodo(DIA, DIA.minusDays(1))).getMessage());
        assertThrows(IllegalArgumentException.class, () -> new Periodo(null, DIA));
        assertThrows(IllegalArgumentException.class, () -> new Periodo(DIA, null));
    }

    @Test
    void conclusaoExigeConteudoEData() {
        Curso curso = new Curso("A", "a", 1);
        assertEquals(DIA, new Conclusao(curso, DIA).data());
        assertThrows(IllegalArgumentException.class, () -> new Conclusao(null, DIA));
        assertThrows(IllegalArgumentException.class, () -> new Conclusao(curso, null));
    }
}
