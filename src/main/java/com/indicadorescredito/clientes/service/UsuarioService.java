package com.indicadorescredito.clientes.service;

import com.indicadorescredito.clientes.exception.AutoExclusaoException;
import com.indicadorescredito.clientes.exception.SenhaAtualInvalidaException;
import com.indicadorescredito.clientes.exception.UltimoAdminException;
import com.indicadorescredito.clientes.exception.UsuarioJaCadastradoException;
import com.indicadorescredito.clientes.exception.UsuarioNaoEncontradoException;
import com.indicadorescredito.clientes.model.Papel;
import com.indicadorescredito.clientes.model.Usuario;
import com.indicadorescredito.clientes.repository.UsuarioRepository;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Único lugar que sabe criar usuário — usado pelo endpoint admin-only e pelo
 * BootstrapAdminRunner, nunca duplica a lógica de hash/unicidade de usuario. */
@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public Usuario criar(String nomeUsuario, String senha, Papel papel) {
        String usuarioNormalizado = nomeUsuario.trim();
        if (usuarioRepository.findByUsuario(usuarioNormalizado).isPresent()) {
            throw new UsuarioJaCadastradoException(usuarioNormalizado);
        }
        Usuario usuario = Usuario.builder()
                .id(UUID.randomUUID())
                .usuario(usuarioNormalizado)
                .senhaHash(passwordEncoder.encode(senha))
                .papel(papel)
                .ativo(true)
                .build();
        return usuarioRepository.save(usuario);
    }

    public long contarUsuarios() {
        return usuarioRepository.count();
    }

    @Transactional(readOnly = true)
    public Usuario buscarPorId(UUID id) {
        return usuarioRepository.findById(id).orElseThrow(() -> new UsuarioNaoEncontradoException(id));
    }

    @Transactional(readOnly = true)
    public Page<Usuario> listar(Pageable pageable) {
        return usuarioRepository.findAll(pageable);
    }

    @Transactional
    public Usuario trocarSenha(UUID id, String senhaAtual, String novaSenha) {
        Usuario usuario = buscarPorId(id);
        if (!passwordEncoder.matches(senhaAtual, usuario.getSenhaHash())) {
            throw new SenhaAtualInvalidaException();
        }
        usuario.setSenhaHash(passwordEncoder.encode(novaSenha));
        return usuarioRepository.save(usuario);
    }

    /** Repetir a chamada não quebra nada — sempre resulta em ativo=false, mesmo padrão de
     * Cliente.inativar (idempotency-design). */
    @Transactional
    public Usuario inativar(UUID id) {
        Usuario usuario = buscarPorId(id);
        usuario.setAtivo(false);
        return usuarioRepository.save(usuario);
    }

    /** Full replace de usuario/papel (mesmo estilo de Cliente.atualizar) — rebaixar o único admin
     * ativo é bloqueado pra não travar o acesso ao /admin da plataforma. */
    @Transactional
    public Usuario atualizar(UUID id, String nomeUsuario, Papel papel) {
        String usuarioNormalizado = nomeUsuario.trim();
        Usuario usuario = buscarPorId(id);
        if (usuarioRepository.existsByUsuarioAndIdNot(usuarioNormalizado, id)) {
            throw new UsuarioJaCadastradoException(usuarioNormalizado);
        }
        if (rebaixaOUltimoAdminAtivo(usuario, papel)) {
            throw new UltimoAdminException();
        }
        usuario.setUsuario(usuarioNormalizado);
        usuario.setPapel(papel);
        return usuarioRepository.save(usuario);
    }

    /** Hard delete de verdade (Usuario não segue o soft-delete-only de Cliente — decisão de
     * produto, ver CLAUDE.md). Duas guardas: ninguém exclui a própria conta (evita lockout
     * acidental), e o último admin ativo nunca pode ser excluído (evitaria qualquer acesso a
     * /admin daí em diante, sem outro admin pra reverter). */
    @Transactional
    public void excluir(UUID id, UUID idUsuarioLogado) {
        if (id.equals(idUsuarioLogado)) {
            throw new AutoExclusaoException();
        }
        Usuario usuario = buscarPorId(id);
        if (usuario.isAtivo() && usuario.getPapel() == Papel.ADMIN && ultimoAdminAtivo()) {
            throw new UltimoAdminException();
        }
        usuarioRepository.delete(usuario);
    }

    private boolean rebaixaOUltimoAdminAtivo(Usuario usuario, Papel novoPapel) {
        boolean eraAdminAtivo = usuario.isAtivo() && usuario.getPapel() == Papel.ADMIN;
        boolean deixaDeSerAdmin = novoPapel != Papel.ADMIN;
        return eraAdminAtivo && deixaDeSerAdmin && ultimoAdminAtivo();
    }

    private boolean ultimoAdminAtivo() {
        return usuarioRepository.countByPapelAndAtivoTrue(Papel.ADMIN) <= 1;
    }
}
