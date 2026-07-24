package com.indicadorescredito.clientes.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Espelha o objeto "dados_financeiros" do contrato de evento (ver
 * indicadores-credito-infra/docs/contrato-eventos.md) — rendaMensal e numeroDependentes aceitam
 * null (o -dados já sabe tratar isso), os demais são obrigatórios no contrato.
 */
@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DadosFinanceiros {

    @Column(name = "renda_mensal")
    private BigDecimal rendaMensal;

    @Column(name = "numero_dependentes")
    private Integer numeroDependentes;

    @Column(name = "utilizacao_credito_rotativo", nullable = false)
    private BigDecimal utilizacaoCreditoRotativo;

    @Column(name = "razao_divida_renda", nullable = false)
    private BigDecimal razaoDividaRenda;

    @Column(name = "linhas_credito_abertas", nullable = false)
    private Integer linhasCreditoAbertas;

    @Column(name = "emprestimos_imobiliarios", nullable = false)
    private Integer emprestimosImobiliarios;

    @Column(name = "atrasos_30_59_dias", nullable = false)
    private Integer atrasos30a59Dias;

    @Column(name = "atrasos_60_89_dias", nullable = false)
    private Integer atrasos60a89Dias;

    @Column(name = "atrasos_90_dias_ou_mais", nullable = false)
    private Integer atrasos90DiasOuMais;
}
