package com.indicadorescredito.clientes.dto;

import com.indicadorescredito.clientes.validation.Cpf;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import java.time.LocalDate;

public record ClienteCreateRequest(
        @NotBlank String nome,
        @NotBlank @Cpf String documento,
        @NotBlank @Email String email,
        @NotBlank String telefone,
        @NotNull @Past LocalDate dataNascimento,
        @NotNull @Valid DadosFinanceirosRequest dadosFinanceiros) {
}
