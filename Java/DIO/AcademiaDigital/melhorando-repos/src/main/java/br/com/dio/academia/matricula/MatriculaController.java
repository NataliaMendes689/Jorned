package br.com.dio.academia.matricula;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

@RestController
@RequestMapping("/matriculas")
class MatriculaController {

    private final MatriculaService service;

    MatriculaController(MatriculaService service) {
        this.service = service;
    }

    @PostMapping
    ResponseEntity<MatriculaResponse> criar(@Valid @RequestBody MatriculaRequest pedido, UriComponentsBuilder uri) {
        MatriculaResponse criada = service.criar(pedido);
        return ResponseEntity.created(uri.path("/matriculas/{id}").build(criada.id())).body(criada);
    }

    @GetMapping
    List<MatriculaResponse> listar(@RequestParam(required = false) String bairro) {
        return service.listar(bairro);
    }

    @DeleteMapping("/{id}")
    ResponseEntity<Void> cancelar(@PathVariable Long id) {
        service.cancelar(id);
        return ResponseEntity.noContent().build();
    }
}
