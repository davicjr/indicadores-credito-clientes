package com.indicadorescredito.clientes.dto;

import com.indicadorescredito.clientes.model.Papel;
import com.indicadorescredito.clientes.model.Usuario;
import java.util.UUID;

public record UsuarioResponse(UUID id, String usuario, Papel papel, boolean ativo) {

    public static UsuarioResponse from(Usuario entidade) {
        return new UsuarioResponse(entidade.getId(), entidade.getUsuario(), entidade.getPapel(), entidade.isAtivo());
    }
}
