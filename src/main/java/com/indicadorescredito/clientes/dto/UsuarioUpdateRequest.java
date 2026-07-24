package com.indicadorescredito.clientes.dto;

import com.indicadorescredito.clientes.model.Papel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UsuarioUpdateRequest(
        @NotBlank @Size(max = 255) String usuario,
        @NotNull Papel papel) {
}
