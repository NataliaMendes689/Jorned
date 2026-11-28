package com.alura.reservasalas.cache;

import com.alura.reservasalas.event.ReservaAlteradaEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
public class CacheInvalidationService {

    private static final Logger log = LoggerFactory.getLogger(CacheInvalidationService.class);

    private final CacheManager cacheManager;

    public CacheInvalidationService(CacheManager cacheManager) {
        this.cacheManager = cacheManager;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void aoAlterarReserva(ReservaAlteradaEvent event) {
        invalidarDisponibilidade(event.salaId(), event.motivo());
    }

    public void invalidarDisponibilidade(Long salaId, String motivo) {
        Cache cache = cacheManager.getCache(CacheNames.DISPONIBILIDADE);
        if (cache != null) {
            cache.clear();
            log.info("Cache '{}' invalidado (salaId={}, motivo={})",
                    CacheNames.DISPONIBILIDADE, salaId, motivo);
        }
    }

    public void invalidarCachesDeSala(Long salaId) {
        Cache lista = cacheManager.getCache(CacheNames.SALAS_LISTA);
        if (lista != null) {
            lista.clear();
        }
        Cache detalhe = cacheManager.getCache(CacheNames.SALAS_DETALHE);
        if (detalhe != null && salaId != null) {
            detalhe.evict(salaId);
        }
        invalidarDisponibilidade(salaId, "ALTERACAO_SALA");
    }
}
