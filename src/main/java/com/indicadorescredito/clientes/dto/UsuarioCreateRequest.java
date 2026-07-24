package com.indicadorescredito.clientes.dto;

import com.indicadorescredito.clientes.model.Papel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UsuarioCreateRequest(
        @NotBlank @Size(max = 255) String usuario,
        @NotBlank @Size(min = 8) String senha,
        @NotNull Papel papel) {
}
