package br.com.dio.bootcamp;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Bootcamp com período, prazo de inscrição e lista ordenada de conteúdos definidos na criação.
 * As datas vêm de um {@link Clock} injetado. Coleções são expostas como cópias imutáveis, e a
 * igualdade é por identidade: um bootcamp é uma entidade, não um valor.
 */
public final class Bootcamp {

    /** Duração padrão, igual à da implementação de referência. */
    public static final int DURACAO_PADRAO_DIAS = 45;

    /** Dias após o início em que as inscrições ainda ficam abertas, por padrão. */
    public static final int PRAZO_INSCRICAO_PADRAO_DIAS = 7;

    private final String nome;
    private final String descricao;
    private final Periodo periodo;
    private final LocalDate inscricoesAte;
    private final List<Conteudo> conteudos;
    private final Clock relogio;
    private final Map<Dev, Matricula> matriculas = new LinkedHashMap<>();

    private Bootcamp(Builder builder, Periodo periodo, LocalDate inscricoesAte) {
        this.nome = builder.nome;
        this.descricao = builder.descricao;
        this.periodo = periodo;
        this.inscricoesAte = inscricoesAte;
        this.conteudos = List.copyOf(builder.conteudos);
        this.relogio = builder.relogio;
    }

    public static Builder builder(String nome) {
        return new Builder(nome);
    }

    public String nome() {
        return nome;
    }

    public String descricao() {
        return descricao;
    }

    public Periodo periodo() {
        return periodo;
    }

    public LocalDate dataInicial() {
        return periodo.inicio();
    }

    public LocalDate dataFinal() {
        return periodo.fim();
    }

    public LocalDate inscricoesAte() {
        return inscricoesAte;
    }

    public List<Conteudo> conteudos() {
        return conteudos;
    }

    public List<Dev> devsInscritos() {
        return List.copyOf(matriculas.keySet());
    }

    public List<Matricula> matriculas() {
        return List.copyOf(matriculas.values());
    }

    LocalDate hoje() {
        return LocalDate.now(relogio);
    }

    public boolean inscricoesAbertas() {
        return !hoje().isAfter(inscricoesAte);
    }

    public int cargaHoraria() {
        return conteudos.stream().mapToInt(Conteudo::horas).sum();
    }

    public int xpMaximo() {
        return conteudos.stream().mapToInt(Conteudo::xp).sum();
    }

    Matricula matricular(Dev dev) {
        if (!inscricoesAbertas()) {
            throw new InscricaoRecusadaException("Inscrições do %s encerradas em %s"
                    .formatted(nome, Formatos.data(inscricoesAte)));
        }
        if (matriculas.containsKey(dev)) {
            throw new InscricaoRecusadaException("%s já está inscrito(a) no %s".formatted(dev, nome));
        }
        Matricula matricula = new Matricula(dev, this, hoje());
        matriculas.put(dev, matricula);
        return matricula;
    }

    /**
     * Ranking por XP decrescente, com desempate por nome e usuário. Empates de XP dividem a posição.
     */
    public List<PosicaoRanking> ranking() {
        List<Matricula> ordenadas = matriculas.values().stream()
                .sorted(Comparator.comparingInt(Matricula::xp).reversed()
                        .thenComparing(m -> m.dev().nome())
                        .thenComparing(m -> m.dev().usuario()))
                .toList();
        List<PosicaoRanking> ranking = new ArrayList<>();
        for (int i = 0; i < ordenadas.size(); i++) {
            Matricula atual = ordenadas.get(i);
            int posicao = i > 0 && ordenadas.get(i - 1).xp() == atual.xp() ? ranking.get(i - 1).posicao() : i + 1;
            ranking.add(new PosicaoRanking(posicao, atual.dev(), atual.xp(), atual.percentual()));
        }
        return List.copyOf(ranking);
    }

    @Override
    public String toString() {
        return "%s (%s, %d conteúdos)".formatted(nome, periodo, conteudos.size());
    }

    /**
     * Monta um bootcamp validado. Padrões: início hoje (pelo relógio), {@value #DURACAO_PADRAO_DIAS}
     * dias de duração e inscrições até {@value #PRAZO_INSCRICAO_PADRAO_DIAS} dias após o início.
     */
    public static final class Builder {

        private final String nome;
        private String descricao;
        private Clock relogio = Clock.systemDefaultZone();
        private LocalDate inicio;
        private int duracaoDias = DURACAO_PADRAO_DIAS;
        private LocalDate inscricoesAte;
        private final List<Conteudo> conteudos = new ArrayList<>();

        private Builder(String nome) {
            this.nome = Validacao.texto(nome, "Nome do bootcamp");
        }

        public Builder descricao(String descricao) {
            this.descricao = descricao;
            return this;
        }

        public Builder relogio(Clock relogio) {
            this.relogio = Validacao.obrigatorio(relogio, "Relógio");
            return this;
        }

        public Builder inicio(LocalDate inicio) {
            this.inicio = Validacao.obrigatorio(inicio, "Início");
            return this;
        }

        public Builder duracaoDias(int duracaoDias) {
            this.duracaoDias = Validacao.faixa(duracaoDias, 1, 365, "Duração em dias");
            return this;
        }

        public Builder inscricoesAte(LocalDate inscricoesAte) {
            this.inscricoesAte = Validacao.obrigatorio(inscricoesAte, "Prazo de inscrição");
            return this;
        }

        public Builder conteudo(Conteudo conteudo) {
            conteudos.add(Validacao.obrigatorio(conteudo, "Conteúdo"));
            return this;
        }

        public Bootcamp build() {
            descricao = Validacao.texto(descricao, "Descrição do bootcamp");
            LocalDate dataInicial = inicio != null ? inicio : LocalDate.now(relogio);
            Periodo periodo = new Periodo(dataInicial, dataInicial.plusDays(duracaoDias));
            LocalDate prazo = inscricoesAte != null ? inscricoesAte : dataInicial.plusDays(PRAZO_INSCRICAO_PADRAO_DIAS);
            if (prazo.isAfter(periodo.fim())) {
                throw new IllegalArgumentException("O prazo de inscrição (%s) passa do fim do bootcamp (%s)"
                        .formatted(Formatos.data(prazo), Formatos.data(periodo.fim())));
            }
            validarConteudos(periodo);
            return new Bootcamp(this, periodo, prazo);
        }

        private void validarConteudos(Periodo periodo) {
            if (conteudos.isEmpty()) {
                throw new IllegalArgumentException("Um bootcamp precisa de pelo menos um conteúdo");
            }
            Set<String> titulos = new HashSet<>();
            for (Conteudo conteudo : conteudos) {
                if (!titulos.add(conteudo.titulo().toLowerCase(Locale.ROOT))) {
                    throw new IllegalArgumentException("Conteúdo repetido: " + conteudo.titulo());
                }
                if (conteudo instanceof Mentoria mentoria && !periodo.contem(mentoria.data())) {
                    throw new IllegalArgumentException("A mentoria '%s' (%s) está fora do período %s"
                            .formatted(mentoria.titulo(), Formatos.data(mentoria.data()), periodo));
                }
            }
        }
    }
}
