package com.indicadorescredito.clientes.dto;

import com.indicadorescredito.clientes.model.DadosFinanceiros;
import java.math.BigDecimal;

public record DadosFinanceirosResponse(
        BigDecimal rendaMensal,
        Integer numeroDependentes,
        BigDecimal utilizacaoCreditoRotativo,
        BigDecimal razaoDividaRenda,
        Integer linhasCreditoAbertas,
        Integer emprestimosImobiliarios,
        Integer atrasos30a59Dias,
        Integer atrasos60a89Dias,
        Integer atrasos90DiasOuMais) {

    public static DadosFinanceirosResponse from(DadosFinanceiros dadosFinanceiros) {
        return new DadosFinanceirosResponse(
                dadosFinanceiros.getRendaMensal(),
                dadosFinanceiros.getNumeroDependentes(),
                dadosFinanceiros.getUtilizacaoCreditoRotativo(),
                dadosFinanceiros.getRazaoDividaRenda(),
                dadosFinanceiros.getLinhasCreditoAbertas(),
                dadosFinanceiros.getEmprestimosImobiliarios(),
                dadosFinanceiros.getAtrasos30a59Dias(),
                dadosFinanceiros.getAtrasos60a89Dias(),
                dadosFinanceiros.getAtrasos90DiasOuMais());
    }
}
