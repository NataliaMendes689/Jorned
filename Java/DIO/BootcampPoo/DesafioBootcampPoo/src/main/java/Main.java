import br.com.dio.desafio.dominio.Bootcamp;
import br.com.dio.desafio.dominio.Curso;
import br.com.dio.desafio.dominio.Dev;
import br.com.dio.desafio.dominio.Mentoria;

import java.time.LocalDate;

/**
 * Monta um bootcamp com dois cursos e uma mentoria e mostra o progresso de dois devs fictícios.
 */
public class Main {

    public static void main(String[] args) {
        Curso curso1 = new Curso();
        curso1.setTitulo("curso java");
        curso1.setDescricao("descrição curso java");
        curso1.setCargaHoraria(8);

        Curso curso2 = new Curso();
        curso2.setTitulo("curso js");
        curso2.setDescricao("descrição curso js");
        curso2.setCargaHoraria(4);

        Mentoria mentoria = new Mentoria();
        mentoria.setTitulo("mentoria de java");
        mentoria.setDescricao("descrição mentoria java");
        mentoria.setData(LocalDate.now());

        Bootcamp bootcamp = new Bootcamp();
        bootcamp.setNome("Bootcamp Java Developer");
        bootcamp.setDescricao("Descrição Bootcamp Java Developer");
        bootcamp.getConteudos().add(curso1);
        bootcamp.getConteudos().add(curso2);
        bootcamp.getConteudos().add(mentoria);

        Dev devBianca = new Dev();
        devBianca.setNome("Bianca");
        devBianca.inscreverBootcamp(bootcamp);
        System.out.println("Conteúdos Inscritos Bianca:" + devBianca.getConteudosInscritos());
        devBianca.progredir();
        devBianca.progredir();
        System.out.println("-");
        System.out.println("Conteúdos Inscritos Bianca:" + devBianca.getConteudosInscritos());
        System.out.println("Conteúdos Concluídos Bianca:" + devBianca.getConteudosConcluidos());
        System.out.println("XP:" + devBianca.calcularTotalXp());

        System.out.println("-------");

        Dev devOtavio = new Dev();
        devOtavio.setNome("Otavio");
        devOtavio.inscreverBootcamp(bootcamp);
        System.out.println("Conteúdos Inscritos Otavio:" + devOtavio.getConteudosInscritos());
        devOtavio.progredir();
        devOtavio.progredir();
        devOtavio.progredir();
        System.out.println("-");
        System.out.println("Conteúdos Inscritos Otavio:" + devOtavio.getConteudosInscritos());
        System.out.println("Conteúdos Concluídos Otavio:" + devOtavio.getConteudosConcluidos());
        System.out.println("XP:" + devOtavio.calcularTotalXp());
    }
}
