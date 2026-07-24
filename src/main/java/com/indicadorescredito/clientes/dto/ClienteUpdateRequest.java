package com.indicadorescredito.clientes.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import java.time.LocalDate;

/** Sem campo "documento" de propósito — CPF é imutável após o cadastro. */
public record ClienteUpdateRequest(
        @NotBlank String nome,
        @NotBlank @Email String email,
        @NotBlank String telefone,
        @NotNull @Past LocalDate dataNascimento,
        @NotNull @Valid DadosFinanceirosRequest dadosFinanceiros) {
}
