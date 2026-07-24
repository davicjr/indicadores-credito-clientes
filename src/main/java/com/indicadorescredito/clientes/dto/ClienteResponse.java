package com.indicadorescredito.clientes.dto;

import com.indicadorescredito.clientes.model.Cliente;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.UUID;

public record ClienteResponse(
        UUID id,
        String nome,
        String documento,
        String email,
        String telefone,
        LocalDate dataNascimento,
        int idade,
        boolean ativo,
        DadosFinanceirosResponse dadosFinanceiros,
        Integer score,
        String faixa,
        Integer segmento,
        String modeloUsado,
        LocalDateTime scoreAtualizadoEm) {

    public static ClienteResponse from(Cliente cliente) {
        int idade = Period.between(cliente.getDataNascimento(), LocalDate.now()).getYears();
        return new ClienteResponse(
                cliente.getId(),
                cliente.getNome(),
                cliente.getDocumento(),
                cliente.getEmail(),
                cliente.getTelefone(),
                cliente.getDataNascimento(),
                idade,
                cliente.isAtivo(),
                DadosFinanceirosResponse.from(cliente.getDadosFinanceiros()),
                cliente.getScore(),
                cliente.getFaixa(),
                cliente.getSegmento(),
                cliente.getModeloUsado(),
                cliente.getScoreAtualizadoEm());
    }
}
