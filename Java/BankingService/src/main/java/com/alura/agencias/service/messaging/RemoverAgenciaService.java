package com.alura.agencias.service.messaging;

import br.com.alura.Agencia;
import com.alura.agencias.domain.messaging.AgenciaMessage;
import com.alura.agencias.repository.AgenciaRepository;
import io.quarkus.hibernate.reactive.panache.common.WithTransaction;
import io.quarkus.logging.Log;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.reactive.messaging.Incoming;

@ApplicationScoped
public class RemoverAgenciaService {

    private final AgenciaRepository agenciaRepository;

    public RemoverAgenciaService(AgenciaRepository agenciaRepository) {
        this.agenciaRepository = agenciaRepository;
    }

    @WithTransaction
    @Incoming("remover-agencia-channel")
    public Uni<Void> consumirMensagem(Agencia mensagem) {
        if (mensagem == null || mensagem.getCnpj() == null || mensagem.getCnpj().isBlank()) {
            Log.warn("Mensagem Avro invalida recebida para remocao de agencia");
            return Uni.createFrom().voidItem();
        }

        AgenciaMessage agenciaMessage = new AgenciaMessage(
                mensagem.getNome(),
                mensagem.getRazaoSocial(),
                mensagem.getCnpj(),
                mensagem.getSituacaoCadastral()
        );
        Log.infof("Processando remocao de agencia via Kafka/Avro: cnpj=%s", agenciaMessage.getCnpj());

        return agenciaRepository.findByCnpj(agenciaMessage.getCnpj())
                .onItem().transformToUni(agencia -> {
                    if (agencia == null) {
                        Log.infof("Agencia cnpj=%s nao encontrada para remocao", agenciaMessage.getCnpj());
                        return Uni.createFrom().voidItem();
                    }
                    return agenciaRepository.deleteById(agencia.getId()).replaceWithVoid();
                });
    }
}
