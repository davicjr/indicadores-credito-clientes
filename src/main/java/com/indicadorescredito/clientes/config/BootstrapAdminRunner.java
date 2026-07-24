package com.indicadorescredito.clientes.config;

import com.indicadorescredito.clientes.model.Papel;
import com.indicadorescredito.clientes.service.UsuarioService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/** Cria o admin inicial só se não existir nenhum usuário — nunca sobrescreve, nunca roda de
 * novo depois do primeiro usuário existir. Credenciais vêm do .env, nunca hardcoded/commitadas. */
@Component
public class BootstrapAdminRunner implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(BootstrapAdminRunner.class);

    private final UsuarioService usuarioService;

    @Value("${indicadores-credito.admin.usuario}")
    private String adminUsuario;

    @Value("${indicadores-credito.admin.senha}")
    private String adminSenha;

    public BootstrapAdminRunner(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @Override
    public void run(String... args) {
        if (usuarioService.contarUsuarios() == 0) {
            usuarioService.criar(adminUsuario, adminSenha, Papel.ADMIN);
            logger.info("admin inicial criado: {}", adminUsuario);
        }
    }
}
