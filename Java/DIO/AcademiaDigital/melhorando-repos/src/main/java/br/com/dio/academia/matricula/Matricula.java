package br.com.dio.academia.matricula;

import br.com.dio.academia.aluno.Aluno;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/**
 * Uma matrícula por aluno ({@code aluno_id} único). Sem cascade para o aluno: cancelar a
 * matrícula não apaga o cadastro, como acontecia com {@code CascadeType.ALL} no projeto da aula.
 */
@Entity
@Table(name = "matriculas")
public class Matricula {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "aluno_id", nullable = false, unique = true)
    private Aluno aluno;

    @Column(name = "data_da_matricula", nullable = false)
    private LocalDateTime dataDaMatricula;

    protected Matricula() {
    }

    public Matricula(Aluno aluno, LocalDateTime dataDaMatricula) {
        this.aluno = aluno;
        this.dataDaMatricula = dataDaMatricula;
    }

    public Long getId() {
        return id;
    }

    public Aluno getAluno() {
        return aluno;
    }

    public LocalDateTime getDataDaMatricula() {
        return dataDaMatricula;
    }
}
