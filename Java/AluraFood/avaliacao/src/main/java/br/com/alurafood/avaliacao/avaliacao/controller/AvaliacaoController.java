package br.com.alurafood.avaliacao.avaliacao.controller;

import br.com.alurafood.avaliacao.avaliacao.dto.AvaliacaoRegistroDto;
import br.com.alurafood.avaliacao.avaliacao.service.AvaliacaoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collection;

@RestController
@RequestMapping("/avaliacoes")
@RequiredArgsConstructor
public class AvaliacaoController {

    private final AvaliacaoService service;

    @GetMapping
    public Collection<AvaliacaoRegistroDto> listar() {
        return service.listarTodas();
    }

    @GetMapping("/{pagamentoId}")
    public ResponseEntity<AvaliacaoRegistroDto> buscarPorPagamento(@PathVariable Long pagamentoId) {
        return service.buscarPorPagamentoId(pagamentoId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
