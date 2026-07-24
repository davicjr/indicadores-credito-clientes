package com.indicadorescredito.clientes.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;

/** rendaMensal e numeroDependentes ficam sem @NotNull de propósito — nulo é aceito (mesma regra
 * do contrato de evento), mas quando vierem precisam ser >= 0. */
public record DadosFinanceirosRequest(
        @PositiveOrZero BigDecimal rendaMensal,
        @PositiveOrZero Integer numeroDependentes,
        @NotNull @PositiveOrZero BigDecimal utilizacaoCreditoRotativo,
        @NotNull @PositiveOrZero BigDecimal razaoDividaRenda,
        @NotNull @PositiveOrZero Integer linhasCreditoAbertas,
        @NotNull @PositiveOrZero Integer emprestimosImobiliarios,
        @NotNull @PositiveOrZero Integer atrasos30a59Dias,
        @NotNull @PositiveOrZero Integer atrasos60a89Dias,
        @NotNull @PositiveOrZero Integer atrasos90DiasOuMais) {
}
