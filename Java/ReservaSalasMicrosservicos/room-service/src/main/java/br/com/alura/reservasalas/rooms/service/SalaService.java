package br.com.alura.reservasalas.rooms.service;

import br.com.alura.reservasalas.rooms.domain.Sala;
import br.com.alura.reservasalas.rooms.dto.SalaRequest;
import br.com.alura.reservasalas.rooms.dto.SalaResponse;
import br.com.alura.reservasalas.rooms.exception.SalaDuplicadaException;
import br.com.alura.reservasalas.rooms.exception.SalaNaoEncontradaException;
import br.com.alura.reservasalas.rooms.repository.SalaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SalaService {

    private final SalaRepository salaRepository;

    public List<SalaResponse> listarTodas() {
        return salaRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    public SalaResponse buscarPorId(Long id) {
        return toResponse(buscarEntidade(id));
    }

    @Transactional
    public SalaResponse criar(SalaRequest request) {
        if (salaRepository.existsByNome(request.nome())) {
            throw new SalaDuplicadaException(request.nome());
        }
        Sala sala = new Sala();
        sala.setNome(request.nome());
        sala.setCapacidade(request.capacidade());
        sala.setAndar(request.andar());
        sala.setAtiva(request.ativa() == null || request.ativa());
        return toResponse(salaRepository.save(sala));
    }

    @Transactional
    public SalaResponse atualizar(Long id, SalaRequest request) {
        Sala sala = buscarEntidade(id);
        sala.setNome(request.nome());
        sala.setCapacidade(request.capacidade());
        sala.setAndar(request.andar());
        if (request.ativa() != null) {
            sala.setAtiva(request.ativa());
        }
        return toResponse(salaRepository.save(sala));
    }

    @Transactional
    public void desativar(Long id) {
        Sala sala = buscarEntidade(id);
        sala.setAtiva(false);
        salaRepository.save(sala);
    }

    private Sala buscarEntidade(Long id) {
        return salaRepository.findById(id)
                .orElseThrow(() -> new SalaNaoEncontradaException(id));
    }

    private SalaResponse toResponse(Sala sala) {
        return new SalaResponse(sala.getId(), sala.getNome(), sala.getCapacidade(), sala.getAndar(), sala.isAtiva());
    }
}
