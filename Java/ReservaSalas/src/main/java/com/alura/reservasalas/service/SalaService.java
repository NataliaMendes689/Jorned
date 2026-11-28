package com.alura.reservasalas.service;

import com.alura.reservasalas.cache.CacheInvalidationService;
import com.alura.reservasalas.cache.CacheNames;
import com.alura.reservasalas.cache.PaginaSalaCache;
import com.alura.reservasalas.domain.Sala;
import com.alura.reservasalas.dto.SalaRequest;
import com.alura.reservasalas.dto.SalaResponse;
import com.alura.reservasalas.exception.RecursoNaoEncontradoException;
import com.alura.reservasalas.repository.SalaRepository;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SalaService {

    private final SalaRepository salaRepository;
    private final CacheManager cacheManager;
    private final CacheInvalidationService cacheInvalidationService;

    public SalaService(
            SalaRepository salaRepository,
            CacheManager cacheManager,
            CacheInvalidationService cacheInvalidationService) {
        this.salaRepository = salaRepository;
        this.cacheManager = cacheManager;
        this.cacheInvalidationService = cacheInvalidationService;
    }

    @Transactional(readOnly = true)
    public Page<SalaResponse> listar(Pageable pageable) {
        Cache cache = cacheManager.getCache(CacheNames.SALAS_LISTA);
        String chave = pageable.getPageNumber() + ":" + pageable.getPageSize();
        if (cache == null) {
            return salaRepository.findAll(pageable).map(SalaResponse::from);
        }
        PaginaSalaCache resultado = cache.get(chave, () ->
                PaginaSalaCache.from(salaRepository.findAll(pageable).map(SalaResponse::from)));
        return resultado != null ? resultado.toPage() : Page.empty(pageable);
    }

    @Transactional(readOnly = true)
    public SalaResponse buscar(Long id) {
        Cache cache = cacheManager.getCache(CacheNames.SALAS_DETALHE);
        if (cache == null) {
            return SalaResponse.from(obterSala(id));
        }
        return cache.get(id, () -> SalaResponse.from(obterSala(id)));
    }

    public SalaResponse criar(SalaRequest request) {
        Sala sala = new Sala(request.nome(), request.capacidade(), request.localizacao());
        sala.definirAtiva(request.ativa());
        Sala salva = salaRepository.save(sala);
        cacheInvalidationService.invalidarCachesDeSala(salva.getId());
        return SalaResponse.from(salva);
    }

    public SalaResponse atualizar(Long id, SalaRequest request) {
        Sala sala = obterSala(id);
        sala.atualizar(request.nome(), request.capacidade(), request.localizacao());
        sala.definirAtiva(request.ativa());
        SalaResponse response = SalaResponse.from(sala);
        cacheInvalidationService.invalidarCachesDeSala(id);
        return response;
    }

    public void remover(Long id) {
        salaRepository.delete(obterSala(id));
        cacheInvalidationService.invalidarCachesDeSala(id);
    }

    private Sala obterSala(Long id) {
        return salaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Sala", id));
    }
}
