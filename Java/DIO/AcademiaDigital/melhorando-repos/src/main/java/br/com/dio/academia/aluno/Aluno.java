package br.com.dio.academia.aluno;

import br.com.dio.academia.avaliacao.AvaliacaoFisica;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Raiz do agregado aluno → avaliações: as avaliações só nascem e morrem por aqui
 * ({@code cascade = ALL} + {@code orphanRemoval}), então apagar o aluno ou tirar uma
 * avaliação da lista apaga a linha no banco.
 */
@Entity
@Table(name = "alunos")
public class Aluno {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String nome;

    @Column(nullable = false, unique = true, length = 11)
    private String cpf;

    @Column(nullable = false, length = 50)
    private String bairro;

    @Column(name = "data_de_nascimento", nullable = false)
    private LocalDate dataDeNascimento;

    @OneToMany(mappedBy = "aluno", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("dataDaAvaliacao")
    private List<AvaliacaoFisica> avaliacoes = new ArrayList<>();

    protected Aluno() {
    }

    public Aluno(String nome, String cpf, String bairro, LocalDate dataDeNascimento) {
        this.nome = nome;
        this.cpf = cpf;
        this.bairro = bairro;
        this.dataDeNascimento = dataDeNascimento;
    }

    public void atualizar(String nome, String bairro, LocalDate dataDeNascimento) {
        this.nome = nome;
        this.bairro = bairro;
        this.dataDeNascimento = dataDeNascimento;
    }

    /** Cria a avaliação já ligada dos dois lados da relação. */
    public AvaliacaoFisica avaliar(double peso, double altura, LocalDateTime quando) {
        AvaliacaoFisica avaliacao = new AvaliacaoFisica(this, peso, altura, quando);
        avaliacoes.add(avaliacao);
        return avaliacao;
    }

    public void removerAvaliacao(AvaliacaoFisica avaliacao) {
        avaliacoes.remove(avaliacao);
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getCpf() {
        return cpf;
    }

    public String getBairro() {
        return bairro;
    }

    public LocalDate getDataDeNascimento() {
        return dataDeNascimento;
    }

    public List<AvaliacaoFisica> getAvaliacoes() {
        return Collections.unmodifiableList(avaliacoes);
    }
}
