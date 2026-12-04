package br.com.dio.bootcamp;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Vínculo de um dev com um bootcamp. Guarda as conclusões em ordem e é o único lugar em que o
 * progresso muda; só o {@link Bootcamp} cria matrículas.
 */
public final class Matricula {

    private final Dev dev;
    private final Bootcamp bootcamp;
    private final LocalDate inscritaEm;
    private final List<Conclusao> conclusoes = new ArrayList<>();

    Matricula(Dev dev, Bootcamp bootcamp, LocalDate inscritaEm) {
        this.dev = dev;
        this.bootcamp = bootcamp;
        this.inscritaEm = inscritaEm;
    }

    public Dev dev() {
        return dev;
    }

    public Bootcamp bootcamp() {
        return bootcamp;
    }

    public LocalDate inscritaEm() {
        return inscritaEm;
    }

    public List<Conclusao> conclusoes() {
        return List.copyOf(conclusoes);
    }

    public List<Conteudo> concluidos() {
        return conclusoes.stream().map(Conclusao::conteudo).toList();
    }

    /** Conteúdos ainda não concluídos, na ordem do bootcamp. */
    public List<Conteudo> pendentes() {
        List<Conteudo> todos = bootcamp.conteudos();
        return todos.subList(conclusoes.size(), todos.size());
    }

    public Optional<Conteudo> proximo() {
        return pendentes().stream().findFirst();
    }

    /**
     * Conclui o próximo conteúdo pendente. Recusa fora do período do bootcamp, quando o conteúdo
     * ainda não está disponível (mentoria futura) ou quando não há nada pendente.
     */
    Conteudo progredir() {
        LocalDate hoje = bootcamp.hoje();
        Periodo periodo = bootcamp.periodo();
        if (hoje.isBefore(periodo.inicio())) {
            throw new ProgressoRecusadoException("O %s só começa em %s"
                    .formatted(bootcamp.nome(), Formatos.data(periodo.inicio())));
        }
        if (hoje.isAfter(periodo.fim())) {
            throw new ProgressoRecusadoException("O %s foi encerrado em %s"
                    .formatted(bootcamp.nome(), Formatos.data(periodo.fim())));
        }
        Conteudo conteudo = proximo().orElseThrow(() -> new ProgressoRecusadoException(
                "%s já concluiu todos os conteúdos do %s".formatted(dev.nome(), bootcamp.nome())));
        if (!conteudo.disponivelEm(hoje)) {
            throw new ProgressoRecusadoException("'%s' ainda não está disponível em %s"
                    .formatted(conteudo.titulo(), Formatos.data(hoje)));
        }
        conclusoes.add(new Conclusao(conteudo, hoje));
        return conteudo;
    }

    public boolean concluida() {
        return conclusoes.size() == bootcamp.conteudos().size();
    }

    /** Percentual concluído, arredondado para baixo (2 de 3 conteúdos = 66%). */
    public int percentual() {
        return conclusoes.size() * 100 / bootcamp.conteudos().size();
    }

    public int xp() {
        return conclusoes.stream().mapToInt(c -> c.conteudo().xp()).sum();
    }

    public int horas() {
        return conclusoes.stream().mapToInt(c -> c.conteudo().horas()).sum();
    }

    /** Emite o certificado; exige todos os conteúdos concluídos. */
    public Certificado certificado() {
        if (!concluida()) {
            throw new CertificadoIndisponivelException("%s concluiu %d%% do %s; o certificado exige 100%%"
                    .formatted(dev.nome(), percentual(), bootcamp.nome()));
        }
        LocalDate concluidoEm = conclusoes.getLast().data();
        String codigo = "CERT-%08X".formatted(Objects.hash(bootcamp.nome(), dev.usuario(), concluidoEm));
        return new Certificado(codigo, dev.nome(), bootcamp.nome(), horas(), xp(), concluidoEm);
    }
}
