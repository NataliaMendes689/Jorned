package com.alura.reservasalas.domain;

import com.alura.reservasalas.exception.ValidacaoDominioException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "salas", uniqueConstraints = @UniqueConstraint(name = "uk_sala_nome", columnNames = "nome"))
public class Sala {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Identificador estável usado nas rotas e nas referências das reservas.

    @NotBlank
    @Size(max = 100)
    @Column(nullable = false, length = 100)
    private String nome; // Nome legível e único para localizar a sala.

    @Min(1)
    @Column(nullable = false)
    private int capacidade; // Número máximo de pessoas; precisa ser positivo.

    @Column(nullable = false)
    private boolean ativa; // Salas inativas não podem receber novas reservas.

    @Size(max = 120)
    @Column(nullable = false, length = 120)
    private String localizacao = "Sede Principal"; // Localização física para filtros e sugestões.

    protected Sala() {
    }

    public Sala(String nome, int capacidade) {
        this(nome, capacidade, "Sede Principal");
    }

    public Sala(String nome, int capacidade, String localizacao) {
        atualizar(nome, capacidade, localizacao);
        this.ativa = true;
    }

    public void atualizar(String nome, int capacidade) {
        atualizar(nome, capacidade, this.localizacao);
    }

    public void atualizar(String nome, int capacidade, String localizacao) {
        if (nome == null || nome.isBlank()) {
            throw new ValidacaoDominioException("O nome da sala é obrigatório.");
        }
        if (nome.length() > 100) {
            throw new ValidacaoDominioException("O nome da sala deve ter no máximo 100 caracteres.");
        }
        if (capacidade < 1) {
            throw new ValidacaoDominioException("A capacidade da sala deve ser positiva.");
        }
        String localNormalizado = (localizacao == null || localizacao.isBlank())
                ? "Sede Principal"
                : localizacao.trim();
        if (localNormalizado.length() > 120) {
            throw new ValidacaoDominioException("A localização da sala deve ter no máximo 120 caracteres.");
        }
        this.nome = nome.trim();
        this.capacidade = capacidade;
        this.localizacao = localNormalizado;
    }

    public void definirAtiva(boolean ativa) {
        this.ativa = ativa;
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public int getCapacidade() {
        return capacidade;
    }

    public boolean isAtiva() {
        return ativa;
    }

    public String getLocalizacao() {
        return localizacao;
    }
}
