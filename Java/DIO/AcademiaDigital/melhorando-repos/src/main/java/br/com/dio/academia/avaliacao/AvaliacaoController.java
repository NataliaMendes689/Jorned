package br.com.dio.academia.avaliacao;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

@RestController
@RequestMapping("/avaliacoes")
class AvaliacaoController {

    private final AvaliacaoService service;

    AvaliacaoController(AvaliacaoService service) {
        this.service = service;
    }

    @PostMapping
    ResponseEntity<AvaliacaoResponse> criar(@Valid @RequestBody AvaliacaoRequest pedido, UriComponentsBuilder uri) {
        AvaliacaoResponse criada = service.criar(pedido);
        return ResponseEntity.created(uri.path("/avaliacoes/{id}").build(criada.id())).body(criada);
    }

    @GetMapping
    Page<AvaliacaoResponse> listar(@PageableDefault(size = 20, sort = "dataDaAvaliacao") Pageable pagina) {
        return service.listar(pagina);
    }

    @DeleteMapping("/{id}")
    ResponseEntity<Void> excluir(@PathVariable Long id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
