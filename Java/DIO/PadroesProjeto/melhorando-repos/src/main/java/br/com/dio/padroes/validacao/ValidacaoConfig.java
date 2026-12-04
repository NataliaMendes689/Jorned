package br.com.dio.padroes.validacao;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import br.com.dio.padroes.cliente.ClienteRepository;

/** Monta a cadeia uma única vez como bean Singleton: formato do CEP, nome completo e nome único. */
@Configuration
public class ValidacaoConfig {

    @Bean
    public RegraCliente validacaoCliente(ClienteRepository clientes) {
        RegraCliente inicio = new CepFormatoRegra();
        inicio.encadear(new NomeCompletoRegra()).encadear(new NomeUnicoRegra(clientes));
        return inicio;
    }
}
