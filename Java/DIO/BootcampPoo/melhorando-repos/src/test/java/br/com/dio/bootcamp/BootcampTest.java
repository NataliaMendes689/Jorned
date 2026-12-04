package br.com.dio.bootcamp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.dio.bootcamp.DesafioDeProjeto.Dificuldade;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BootcampTest {

    private static final LocalDate INICIO = LocalDate.of(2030, 3, 4);

    private RelogioManual relogio;

    @BeforeEach
    void preparar() {
        relogio = new RelogioManual(INICIO, ZoneOffset.UTC);
    }

    private Bootcamp.Builder base() {
        return Bootcamp.builder("Bootcamp Java")
                .descricao("Trilha de back-end")
                .relogio(relogio)
                .conteudo(new Curso("Java", "Fundamentos", 8));
    }

    @Test
    void usaOsPadroesDaReferenciaComDatasDoRelogio() {
        Bootcamp bootcamp = base().build();
        assertEquals("Bootcamp Java", bootcamp.nome());
        assertEquals("Trilha de back-end", bootcamp.descricao());
        assertEquals(INICIO, bootcamp.dataInicial());
        assertEquals(INICIO.plusDays(45), bootcamp.dataFinal());
        assertEquals(new Periodo(INICIO, INICIO.plusDays(45)), bootcamp.periodo());
        assertEquals(INICIO.plusDays(7), bootcamp.inscricoesAte());
        assertEquals("Bootcamp Java (04/03/2030 a 18/04/2030, 1 conteúdos)", bootcamp.toString());
    }

    @Test
    void aceitaInicioDuracaoEPrazoExplicitos() {
        Bootcamp bootcamp = base()
                .inicio(INICIO.plusDays(10))
                .duracaoDias(30)
                .inscricoesAte(INICIO.plusDays(12))
                .conteudo(new Mentoria("Carreira", "Ao vivo", INICIO.plusDays(40)))
                .conteudo(new DesafioDeProjeto("API", "CRUD", Dificuldade.AVANCADO))
                .build();
        assertEquals(new Periodo(INICIO.plusDays(10), INICIO.plusDays(40)), bootcamp.periodo());
        assertEquals(INICIO.plusDays(12), bootcamp.inscricoesAte());
        assertEquals(8 + 2 + 16, bootcamp.cargaHoraria());
        assertEquals(80 + 30 + 150, bootcamp.xpMaximo());
    }

    @Test
    void usaORelogioDoSistemaPorPadrao() {
        Bootcamp bootcamp = Bootcamp.builder("Bootcamp").descricao("d").conteudo(new Curso("A", "a", 1)).build();
        assertEquals(LocalDate.now(Clock.systemDefaultZone()), bootcamp.dataInicial());
    }

    @Test
    void validaOBuilder() {
        assertThrows(IllegalArgumentException.class, () -> Bootcamp.builder(" "));
        assertEquals("Descrição do bootcamp é obrigatório",
                assertThrows(IllegalArgumentException.class,
                        () -> Bootcamp.builder("B").conteudo(new Curso("A", "a", 1)).build()).getMessage());
        assertThrows(IllegalArgumentException.class, () -> base().relogio(null));
        assertThrows(IllegalArgumentException.class, () -> base().inicio(null));
        assertThrows(IllegalArgumentException.class, () -> base().inscricoesAte(null));
        assertThrows(IllegalArgumentException.class, () -> base().conteudo(null));
        assertThrows(IllegalArgumentException.class, () -> base().duracaoDias(0));
        assertThrows(IllegalArgumentException.class, () -> base().duracaoDias(366));
        assertEquals("Um bootcamp precisa de pelo menos um conteúdo",
                assertThrows(IllegalArgumentException.class,
                        () -> Bootcamp.builder("B").descricao("d").build()).getMessage());
        assertEquals("O prazo de inscrição (19/04/2030) passa do fim do bootcamp (18/04/2030)",
                assertThrows(IllegalArgumentException.class,
                        () -> base().inscricoesAte(INICIO.plusDays(46)).build()).getMessage());
        assertEquals("Conteúdo repetido: JAVA",
                assertThrows(IllegalArgumentException.class,
                        () -> base().conteudo(new Curso("JAVA", "outro", 2)).build()).getMessage());
        assertEquals("A mentoria 'Tarde' (19/04/2030) está fora do período 04/03/2030 a 18/04/2030",
                assertThrows(IllegalArgumentException.class,
                        () -> base().conteudo(new Mentoria("Tarde", "d", INICIO.plusDays(46))).build()).getMessage());
        assertThrows(IllegalArgumentException.class,
                () -> base().conteudo(new Mentoria("Cedo", "d", INICIO.minusDays(1))).build());
    }

    @Test
    void controlaOPrazoDeInscricao() {
        Bootcamp bootcamp = base().build();
        relogio.avancarDias(7);
        assertTrue(bootcamp.inscricoesAbertas());
        new Dev("bianca", "Bianca").inscrever(bootcamp);
        relogio.avancarDias(1);
        assertFalse(bootcamp.inscricoesAbertas());
        Dev otavio = new Dev("otavio", "Otavio");
        assertEquals("Inscrições do Bootcamp Java encerradas em 11/03/2030",
                assertThrows(InscricaoRecusadaException.class, () -> otavio.inscrever(bootcamp)).getMessage());
        assertTrue(otavio.matriculas().isEmpty());
        assertEquals(1, bootcamp.devsInscritos().size());
    }

    @Test
    void recusaInscricaoDuplicadaMesmoComOutraInstanciaDoDev() {
        Bootcamp bootcamp = base().build();
        Dev bianca = new Dev("bianca", "Bianca");
        Matricula matricula = bianca.inscrever(bootcamp);
        assertSame(bootcamp, matricula.bootcamp());
        assertSame(bianca, matricula.dev());
        assertEquals(INICIO, matricula.inscritaEm());
        assertEquals("Bianca (@bianca) já está inscrito(a) no Bootcamp Java",
                assertThrows(InscricaoRecusadaException.class, () -> bianca.inscrever(bootcamp)).getMessage());
        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> new Dev("BIANCA", "Outra Bianca").inscrever(bootcamp));
        assertTrue(erro instanceof InscricaoRecusadaException);
        assertEquals(List.of(bianca), bootcamp.devsInscritos());
        assertEquals(List.of(matricula), bootcamp.matriculas());
        assertEquals(1, bianca.matriculas().size());
    }

    @Test
    void expoeColecoesImutaveis() {
        Bootcamp bootcamp = base().build();
        new Dev("bianca", "Bianca").inscrever(bootcamp);
        Curso extra = new Curso("Extra", "e", 1);
        Dev intruso = new Dev("intruso", "Intruso");
        assertThrows(UnsupportedOperationException.class, () -> bootcamp.conteudos().add(extra));
        assertThrows(UnsupportedOperationException.class, () -> bootcamp.devsInscritos().add(intruso));
        assertThrows(UnsupportedOperationException.class, () -> bootcamp.matriculas().clear());
        assertThrows(UnsupportedOperationException.class, () -> bootcamp.ranking().clear());
    }

    @Test
    void rankingOrdenaPorXpEDividePosicaoNoEmpate() {
        Bootcamp bootcamp = base()
                .conteudo(new Curso("Streams", "s", 4))
                .conteudo(new DesafioDeProjeto("API", "CRUD", Dificuldade.BASICO))
                .build();
        Dev carla = new Dev("carla", "Carla");
        Dev bruno = new Dev("bruno", "Bruno");
        Dev ana = new Dev("ana", "Ana");
        Dev ana2 = new Dev("ana.2", "Ana");
        Dev davi = new Dev("davi", "Davi");
        List.of(carla, bruno, ana, ana2, davi).forEach(dev -> dev.inscrever(bootcamp));
        carla.progredir(bootcamp);
        bruno.progredir(bootcamp);
        ana2.progredir(bootcamp);
        ana2.progredir(bootcamp);
        ana2.progredir(bootcamp);

        List<PosicaoRanking> ranking = bootcamp.ranking();

        assertEquals(List.of(1, 2, 2, 4, 4), ranking.stream().map(PosicaoRanking::posicao).toList());
        assertEquals(List.of(ana2, bruno, carla, ana, davi), ranking.stream().map(PosicaoRanking::dev).toList());
        assertEquals(List.of(170, 80, 80, 0, 0), ranking.stream().map(PosicaoRanking::xp).toList());
        assertEquals(List.of(100, 33, 33, 0, 0), ranking.stream().map(PosicaoRanking::percentual).toList());
        assertEquals("1º Ana               170 XP  100%", ranking.getFirst().linha());
    }

    @Test
    void rankingVazioSemInscritos() {
        assertTrue(base().build().ranking().isEmpty());
    }

    @Test
    void bootcampTemIdentidadeDeEntidade() {
        Bootcamp a = base().build();
        Bootcamp b = base().build();
        assertNotEquals(a, b);
        assertEquals(a, a);
    }

    @Test
    void relogioManualAvancaETrocaDeZona() {
        Clock outraZona = relogio.withZone(ZoneId.of("America/Sao_Paulo"));
        assertEquals(ZoneOffset.UTC, relogio.getZone());
        assertEquals(ZoneId.of("America/Sao_Paulo"), outraZona.getZone());
        assertEquals(relogio.instant(), outraZona.instant());
        relogio.avancarDias(2);
        assertEquals(INICIO.plusDays(2), LocalDate.now(relogio));
        assertEquals(INICIO, LocalDate.now(outraZona));
    }
}
