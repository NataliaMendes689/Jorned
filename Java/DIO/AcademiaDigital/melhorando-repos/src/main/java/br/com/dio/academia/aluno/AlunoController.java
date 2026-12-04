package br.com.dio.academia.aluno;

import br.com.dio.academia.avaliacao.AvaliacaoResponse;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

@RestController
@RequestMapping("/alunos")
class AlunoController {

    private final AlunoService service;

    AlunoController(AlunoService service) {
        this.service = service;
    }

    @PostMapping
    ResponseEntity<AlunoResponse> criar(@Valid @RequestBody AlunoRequest pedido, UriComponentsBuilder uri) {
        AlunoResponse criado = service.criar(pedido);
        return ResponseEntity.created(uri.path("/alunos/{id}").build(criado.id())).body(criado);
    }

    @GetMapping
    Page<AlunoResponse> listar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate nascidoDe,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate nascidoAte,
            @PageableDefault(size = 20, sort = "nome") Pageable pagina) {
        return service.listar(nascidoDe, nascidoAte, pagina);
    }

    @GetMapping("/{id}")
    AlunoResponse buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    @PutMapping("/{id}")
    AlunoResponse atualizar(@PathVariable Long id, @Valid @RequestBody AlunoUpdateRequest pedido) {
        return service.atualizar(id, pedido);
    }

    @DeleteMapping("/{id}")
    ResponseEntity<Void> excluir(@PathVariable Long id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/avaliacoes")
    List<AvaliacaoResponse> avaliacoes(@PathVariable Long id) {
        return service.avaliacoes(id);
    }
}
