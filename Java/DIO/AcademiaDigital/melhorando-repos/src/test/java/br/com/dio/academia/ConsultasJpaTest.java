package br.com.dio.academia;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.dio.academia.aluno.Aluno;
import br.com.dio.academia.avaliacao.AvaliacaoFisica;
import br.com.dio.academia.matricula.Matricula;
import br.com.dio.academia.matricula.MatriculaRepository;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

/** Prova, contando SQL pelas estatísticas do Hibernate, o mapeamento e a ausência de N+1. */
@DataJpaTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
class ConsultasJpaTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 1, 10, 8, 0);

    @Autowired
    private EntityManager em;

    @Autowired
    private MatriculaRepository matriculas;

    private Statistics estatisticas;

    @BeforeEach
    void matricularTresAlunos() {
        String[][] dados = {
            {"Bianca Rocha", "12345678909", "Centro"},
            {"Caio Prado", "98765432100", "Jardim Azul"},
            {"Diana Luz", "11144477735", "Centro"},
        };
        for (String[] d : dados) {
            Aluno aluno = new Aluno(d[0], d[1], d[2], LocalDate.of(1995, 5, 20));
            em.persist(aluno);
            em.persist(new Matricula(aluno, AGORA));
        }
        em.flush();
        em.clear();
        estatisticas = em.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        estatisticas.clear();
    }

    @Test
    void findAllSemGrafoDisparaUmaConsultaPorAluno() {
        List<Matricula> todas = matriculas.findAll();
        todas.forEach(m -> m.getAluno().getNome());

        assertThat(estatisticas.getPrepareStatementCount()).isEqualTo(1 + todas.size());
    }

    @Test
    void entityGraphCarregaMatriculasEAlunosNumaConsultaSo() {
        List<String> nomes = matriculas.findAllByOrderByIdAsc().stream().map(m -> m.getAluno().getNome()).toList();

        assertThat(nomes).containsExactly("Bianca Rocha", "Caio Prado", "Diana Luz");
        assertThat(estatisticas.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void joinFetchPorBairroTambemUsaUmaConsulta() {
        List<String> nomes = matriculas.buscarPorBairro("Centro").stream().map(m -> m.getAluno().getNome()).toList();

        assertThat(nomes).containsExactly("Bianca Rocha", "Diana Luz");
        assertThat(estatisticas.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void orphanRemovalApagaAvaliacaoTiradaDaLista() {
        Aluno aluno = new Aluno("Elisa Moura", "24681357928", "Vila Nova", LocalDate.of(2000, 2, 2));
        aluno.avaliar(70.0, 1.75, AGORA);
        aluno.avaliar(68.5, 1.75, AGORA.plusMonths(1));
        em.persist(aluno);
        em.flush();

        AvaliacaoFisica primeira = aluno.getAvaliacoes().get(0);
        aluno.removerAvaliacao(primeira);
        em.flush();
        em.clear();

        Long restantes = em.createQuery("select count(a) from AvaliacaoFisica a", Long.class).getSingleResult();
        assertThat(restantes).isEqualTo(1);
        assertThat(em.find(AvaliacaoFisica.class, primeira.getId())).isNull();
    }
}
