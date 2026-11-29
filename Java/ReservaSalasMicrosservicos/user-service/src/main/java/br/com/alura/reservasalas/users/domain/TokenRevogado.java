package br.com.alura.reservasalas.users.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Getter
@NoArgsConstructor
@Entity
@Table(name = "tokens_revogados")
public class TokenRevogado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String jti;

    @Column(nullable = false, updatable = false)
    private Instant revogadoEm = Instant.now();

    public TokenRevogado(String jti) {
        this.jti = jti;
    }
}
