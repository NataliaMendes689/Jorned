package br.com.dio.academia.avaliacao;

import br.com.dio.academia.aluno.Aluno;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/** Medida de um aluno num momento; lado dono da relação com {@link Aluno}. Crie por {@link Aluno#avaliar}. */
@Entity
@Table(name = "avaliacoes_fisicas")
public class AvaliacaoFisica {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "aluno_id", nullable = false)
    private Aluno aluno;

    @Column(name = "data_da_avaliacao", nullable = false)
    private LocalDateTime dataDaAvaliacao;

    @Column(nullable = false)
    private double peso;

    @Column(nullable = false)
    private double altura;

    protected AvaliacaoFisica() {
    }

    public AvaliacaoFisica(Aluno aluno, double peso, double altura, LocalDateTime dataDaAvaliacao) {
        this.aluno = aluno;
        this.peso = peso;
        this.altura = altura;
        this.dataDaAvaliacao = dataDaAvaliacao;
    }

    /** IMC = peso / altura², arredondado a uma casa. */
    public double imc() {
        return Math.round(peso / (altura * altura) * 10) / 10.0;
    }

    public Long getId() {
        return id;
    }

    public Aluno getAluno() {
        return aluno;
    }

    public LocalDateTime getDataDaAvaliacao() {
        return dataDaAvaliacao;
    }

    public double getPeso() {
        return peso;
    }

    public double getAltura() {
        return altura;
    }
}
