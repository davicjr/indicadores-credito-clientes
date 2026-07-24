package com.indicadorescredito.clientes.service;

import com.indicadorescredito.clientes.exception.CredenciaisInvalidasException;
import com.indicadorescredito.clientes.model.Usuario;
import com.indicadorescredito.clientes.repository.UsuarioRepository;
import com.indicadorescredito.clientes.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional(readOnly = true)
    public String login(String nomeUsuario, String senha) {
        Usuario usuario = usuarioRepository.findByUsuario(nomeUsuario)
                .filter(Usuario::isAtivo)
                .orElseThrow(CredenciaisInvalidasException::new);

        if (!passwordEncoder.matches(senha, usuario.getSenhaHash())) {
            throw new CredenciaisInvalidasException();
        }

        return jwtService.gerar(usuario.getId(), usuario.getPapel());
    }
}
