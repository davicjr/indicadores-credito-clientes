package com.indicadorescredito.clientes.controller;

import com.indicadorescredito.clientes.dto.TrocarSenhaRequest;
import com.indicadorescredito.clientes.dto.UsuarioCreateRequest;
import com.indicadorescredito.clientes.dto.UsuarioResponse;
import com.indicadorescredito.clientes.dto.UsuarioUpdateRequest;
import com.indicadorescredito.clientes.model.Usuario;
import com.indicadorescredito.clientes.service.UsuarioService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** /usuarios/** é admin-only, exceto /usuarios/me e /usuarios/me/senha (qualquer usuário
 * autenticado mexe no próprio perfil) — autorização garantida no SecurityConfig, este
 * controller não precisa checar papel de novo. */
@RestController
@RequestMapping("/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @PostMapping
    public ResponseEntity<UsuarioResponse> criar(@Valid @RequestBody UsuarioCreateRequest request) {
        Usuario usuario = usuarioService.criar(request.usuario(), request.senha(), request.papel());
        return ResponseEntity.created(URI.create("/usuarios/" + usuario.getId()))
                .body(UsuarioResponse.from(usuario));
    }

    @GetMapping
    public Page<UsuarioResponse> listar(@PageableDefault(sort = "usuario") Pageable pageable) {
        return usuarioService.listar(pageable).map(UsuarioResponse::from);
    }

    @GetMapping("/{id}")
    public UsuarioResponse buscarPorId(@PathVariable UUID id) {
        return UsuarioResponse.from(usuarioService.buscarPorId(id));
    }

    @GetMapping("/me")
    public UsuarioResponse me(Authentication authentication) {
        UUID id = UUID.fromString(authentication.getName());
        return UsuarioResponse.from(usuarioService.buscarPorId(id));
    }

    @PutMapping("/me/senha")
    public UsuarioResponse trocarSenha(Authentication authentication, @Valid @RequestBody TrocarSenhaRequest request) {
        UUID id = UUID.fromString(authentication.getName());
        Usuario usuario = usuarioService.trocarSenha(id, request.senhaAtual(), request.novaSenha());
        return UsuarioResponse.from(usuario);
    }

    @PatchMapping("/{id}/inativar")
    public UsuarioResponse inativar(@PathVariable UUID id) {
        return UsuarioResponse.from(usuarioService.inativar(id));
    }

    @PutMapping("/{id}")
    public UsuarioResponse atualizar(@PathVariable UUID id, @Valid @RequestBody UsuarioUpdateRequest request) {
        return UsuarioResponse.from(usuarioService.atualizar(id, request.usuario(), request.papel()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable UUID id, Authentication authentication) {
        UUID idUsuarioLogado = UUID.fromString(authentication.getName());
        usuarioService.excluir(id, idUsuarioLogado);
        return ResponseEntity.noContent().build();
    }
}
