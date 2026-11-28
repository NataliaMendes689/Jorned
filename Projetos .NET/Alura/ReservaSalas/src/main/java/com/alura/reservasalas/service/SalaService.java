package com.alura.reservasalas.service;

import com.alura.reservasalas.domain.Sala;
import com.alura.reservasalas.dto.SalaRequest;
import com.alura.reservasalas.dto.SalaResponse;
import com.alura.reservasalas.exception.RecursoNaoEncontradoException;
import com.alura.reservasalas.repository.SalaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SalaService {

    private final SalaRepository salaRepository;

    public SalaService(SalaRepository salaRepository) {
        this.salaRepository = salaRepository;
    }

    @Transactional(readOnly = true)
    public Page<SalaResponse> listar(Pageable pageable) {
        return salaRepository.findAll(pageable).map(SalaResponse::from);
    }

    @Transactional(readOnly = true)
    public SalaResponse buscar(Long id) {
        return SalaResponse.from(obterSala(id));
    }

    public SalaResponse criar(SalaRequest request) {
        Sala sala = new Sala(request.nome(), request.capacidade());
        sala.definirAtiva(request.ativa());
        return SalaResponse.from(salaRepository.save(sala));
    }

    public SalaResponse atualizar(Long id, SalaRequest request) {
        Sala sala = obterSala(id);
        sala.atualizar(request.nome(), request.capacidade());
        sala.definirAtiva(request.ativa());
        return SalaResponse.from(sala);
    }

    public void remover(Long id) {
        salaRepository.delete(obterSala(id));
    }

    private Sala obterSala(Long id) {
        return salaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Sala", id));
    }
}
