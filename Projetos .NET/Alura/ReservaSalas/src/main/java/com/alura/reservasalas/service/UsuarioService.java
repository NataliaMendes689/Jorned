package com.alura.reservasalas.service;

import com.alura.reservasalas.domain.Usuario;
import com.alura.reservasalas.dto.UsuarioRequest;
import com.alura.reservasalas.dto.UsuarioResponse;
import com.alura.reservasalas.exception.RecursoNaoEncontradoException;
import com.alura.reservasalas.repository.UsuarioRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;

    public UsuarioService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public Page<UsuarioResponse> listar(Pageable pageable) {
        return usuarioRepository.findAll(pageable).map(UsuarioResponse::from);
    }

    @Transactional(readOnly = true)
    public UsuarioResponse buscar(Long id) {
        return UsuarioResponse.from(obterUsuario(id));
    }

    public UsuarioResponse criar(UsuarioRequest request) {
        Usuario usuario = new Usuario(request.nome(), request.email());
        return UsuarioResponse.from(usuarioRepository.save(usuario));
    }

    public UsuarioResponse atualizar(Long id, UsuarioRequest request) {
        Usuario usuario = obterUsuario(id);
        usuario.atualizar(request.nome(), request.email());
        return UsuarioResponse.from(usuario);
    }

    public void remover(Long id) {
        usuarioRepository.delete(obterUsuario(id));
    }

    private Usuario obterUsuario(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário", id));
    }
}
