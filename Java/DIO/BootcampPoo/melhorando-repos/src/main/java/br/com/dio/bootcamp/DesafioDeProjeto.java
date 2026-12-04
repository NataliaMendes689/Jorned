package br.com.dio.bootcamp;

/**
 * Desafio de projeto prático: o XP e as horas estimadas crescem com a dificuldade.
 */
public final class DesafioDeProjeto extends Conteudo {

    /** Nível do desafio, com o multiplicador de XP e as horas estimadas. */
    public enum Dificuldade {
        BASICO("básico", 1, 4),
        INTERMEDIARIO("intermediário", 2, 8),
        AVANCADO("avançado", 3, 16);

        private final String rotulo;
        private final int multiplicador;
        private final int horas;

        Dificuldade(String rotulo, int multiplicador, int horas) {
            this.rotulo = rotulo;
            this.multiplicador = multiplicador;
            this.horas = horas;
        }

        public String rotulo() {
            return rotulo;
        }

        public int multiplicador() {
            return multiplicador;
        }

        public int horas() {
            return horas;
        }
    }

    /** XP de um desafio básico; intermediário e avançado multiplicam este valor. */
    public static final int XP_BASE = XP_PADRAO * 5;

    private final Dificuldade dificuldade;

    public DesafioDeProjeto(String titulo, String descricao, Dificuldade dificuldade) {
        super(titulo, descricao);
        this.dificuldade = Validacao.obrigatorio(dificuldade, "Dificuldade");
    }

    public Dificuldade dificuldade() {
        return dificuldade;
    }

    @Override
    public int xp() {
        return XP_BASE * dificuldade.multiplicador();
    }

    @Override
    public int horas() {
        return dificuldade.horas();
    }
}
