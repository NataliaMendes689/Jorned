package br.com.alura.reservasalas.users.repository;

import br.com.alura.reservasalas.users.domain.TokenRevogado;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TokenRevogadoRepository extends JpaRepository<TokenRevogado, Long> {
    boolean existsByJti(String jti);
}
