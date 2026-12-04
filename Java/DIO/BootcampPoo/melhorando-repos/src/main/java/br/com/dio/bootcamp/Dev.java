package br.com.dio.bootcamp;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Dev da plataforma. A identidade é o {@code usuario} (imutável e sem diferença de maiúsculas), então
 * {@code equals}/{@code hashCode} não mudam conforme o dev progride.
 */
public final class Dev {

    private static final Pattern FORMATO_USUARIO = Pattern.compile("[a-z0-9][a-z0-9._-]{2,29}");

    private final String usuario;
    private final String nome;
    private final List<Matricula> matriculas = new ArrayList<>();

    public Dev(String usuario, String nome) {
        String normalizado = Validacao.texto(usuario, "Usuário").toLowerCase(Locale.ROOT);
        if (!FORMATO_USUARIO.matcher(normalizado).matches()) {
            throw new IllegalArgumentException(
                    "Usuário deve ter de 3 a 30 caracteres entre letras, números, ponto, hífen e sublinhado: " + usuario);
        }
        this.usuario = normalizado;
        this.nome = Validacao.texto(nome, "Nome");
    }

    public String usuario() {
        return usuario;
    }

    public String nome() {
        return nome;
    }

    /** Inscreve o dev no bootcamp, respeitando o prazo de inscrição e sem duplicidade. */
    public Matricula inscrever(Bootcamp bootcamp) {
        Matricula matricula = Validacao.obrigatorio(bootcamp, "Bootcamp").matricular(this);
        matriculas.add(matricula);
        return matricula;
    }

    /** Conclui o próximo conteúdo pendente do bootcamp, na ordem definida por ele. */
    public Conteudo progredir(Bootcamp bootcamp) {
        Validacao.obrigatorio(bootcamp, "Bootcamp");
        return matriculaEm(bootcamp)
                .orElseThrow(() -> new ProgressoRecusadoException(
                        "%s não está inscrito(a) no %s".formatted(nome, bootcamp.nome())))
                .progredir();
    }

    public Optional<Matricula> matriculaEm(Bootcamp bootcamp) {
        return matriculas.stream().filter(m -> m.bootcamp() == bootcamp).findFirst();
    }

    public List<Matricula> matriculas() {
        return List.copyOf(matriculas);
    }

    /** XP somado de todos os conteúdos concluídos, em todos os bootcamps. */
    public int xpTotal() {
        return matriculas.stream().mapToInt(Matricula::xp).sum();
    }

    @Override
    public boolean equals(Object outro) {
        return this == outro || outro instanceof Dev dev && usuario.equals(dev.usuario);
    }

    @Override
    public int hashCode() {
        return usuario.hashCode();
    }

    @Override
    public String toString() {
        return nome + " (@" + usuario + ")";
    }
}
