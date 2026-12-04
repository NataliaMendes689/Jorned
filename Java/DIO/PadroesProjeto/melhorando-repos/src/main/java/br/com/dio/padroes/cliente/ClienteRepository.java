package br.com.dio.padroes.cliente;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Long id);
}
