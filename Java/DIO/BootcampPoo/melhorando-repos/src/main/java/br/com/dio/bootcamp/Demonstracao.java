package br.com.dio.bootcamp;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.function.Supplier;

/**
 * Roteiro executável: monta um bootcamp fictício, simula a passagem dos dias com um relógio manual
 * e mostra inscrições, recusas, progresso, ranking e certificado.
 */
public final class Demonstracao {

    private Demonstracao() {
    }

    public static void main(String[] args) {
        RelogioManual relogio = new RelogioManual(LocalDate.of(2030, 3, 1), ZoneId.of("America/Sao_Paulo"));

        Bootcamp bootcamp = Bootcamp.builder("Bootcamp Java Developer")
                .descricao("Trilha de back-end com Java, do zero ao primeiro projeto")
                .relogio(relogio)
                .inicio(LocalDate.of(2030, 3, 4))
                .conteudo(new Curso("Fundamentos de Java", "Sintaxe, tipos e controle de fluxo", 8))
                .conteudo(new Curso("Coleções e Streams", "List, Set, Map e pipelines funcionais", 4))
                .conteudo(new Mentoria("Carreira em back-end", "Bate-papo ao vivo com a comunidade",
                        LocalDate.of(2030, 3, 10)))
                .conteudo(new DesafioDeProjeto("API de biblioteca", "CRUD de livros com regras de empréstimo",
                        DesafioDeProjeto.Dificuldade.INTERMEDIARIO))
                .build();

        System.out.println("=== " + bootcamp + " ===");
        System.out.println("Inscrições até " + Formatos.data(bootcamp.inscricoesAte())
                + " | carga horária " + bootcamp.cargaHoraria() + "h | XP máximo " + bootcamp.xpMaximo());
        bootcamp.conteudos().forEach(c -> System.out.println("  - " + c.resumo()));

        Dev bianca = new Dev("bianca.rocha", "Bianca Rocha");
        Dev otavio = new Dev("otavio_lins", "Otavio Lins");
        Dev larissa = new Dev("larissa.prado", "Larissa Prado");

        dia(relogio);
        bianca.inscrever(bootcamp);
        otavio.inscrever(bootcamp);
        System.out.println("Inscritos: " + bootcamp.devsInscritos());
        tentar(() -> new Dev("Bianca.Rocha", "Bianca R.").inscrever(bootcamp));
        progredir(bianca, bootcamp);

        relogio.avancarDias(3);
        dia(relogio);
        progredir(bianca, bootcamp);
        progredir(bianca, bootcamp);
        progredir(bianca, bootcamp);
        progredir(otavio, bootcamp);

        relogio.avancarDias(8);
        dia(relogio);
        tentar(() -> larissa.inscrever(bootcamp));
        progredir(bianca, bootcamp);
        progredir(bianca, bootcamp);
        progredir(bianca, bootcamp);
        tentar(() -> otavio.matriculaEm(bootcamp).orElseThrow().certificado());
        progredir(larissa, bootcamp);

        System.out.println();
        System.out.println("Ranking:");
        bootcamp.ranking().forEach(p -> System.out.println("  " + p.linha()));

        System.out.println();
        System.out.println(bianca.matriculaEm(bootcamp).orElseThrow().certificado().texto());

        relogio.avancarDias(40);
        dia(relogio);
        progredir(otavio, bootcamp);
        System.out.println("Pendentes de " + otavio.nome() + ": "
                + otavio.matriculaEm(bootcamp).orElseThrow().pendentes().size());
    }

    private static void dia(RelogioManual relogio) {
        System.out.println();
        System.out.println("--- " + Formatos.data(LocalDate.now(relogio)) + " ---");
    }

    private static void progredir(Dev dev, Bootcamp bootcamp) {
        tentar(() -> dev.nome() + " concluiu " + dev.progredir(bootcamp).resumo());
    }

    private static void tentar(Supplier<?> acao) {
        try {
            System.out.println("OK: " + acao.get());
        } catch (RegraDeNegocioException e) {
            System.out.println("Recusado: " + e.getMessage());
        }
    }
}
