package com.alura.reservasalas.domain;

import com.alura.reservasalas.exception.ValidacaoDominioException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "usuarios", uniqueConstraints = @UniqueConstraint(name = "uk_usuario_email", columnNames = "email"))
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Identificador usado para relacionar o usuário às reservas.

    @NotBlank
    @Size(max = 120)
    @Column(nullable = false, length = 120)
    private String nome; // Nome da pessoa responsável pela reserva.

    @NotBlank
    @Email
    @Size(max = 254)
    @Column(nullable = false, length = 254)
    private String email; // Contato e identificador único para evitar usuários duplicados.

    protected Usuario() {
    }

    public Usuario(String nome, String email) {
        atualizar(nome, email);
    }

    public void atualizar(String nome, String email) {
        if (nome == null || nome.isBlank()) {
            throw new ValidacaoDominioException("O nome do usuário é obrigatório.");
        }
        if (nome.length() > 120) {
            throw new ValidacaoDominioException("O nome do usuário deve ter no máximo 120 caracteres.");
        }
        if (email == null || email.isBlank()) {
            throw new ValidacaoDominioException("O e-mail do usuário é obrigatório.");
        }
        if (email.length() > 254 || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new ValidacaoDominioException("O e-mail do usuário é inválido.");
        }
        this.nome = nome.trim();
        this.email = email.trim().toLowerCase();
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getEmail() {
        return email;
    }
}
