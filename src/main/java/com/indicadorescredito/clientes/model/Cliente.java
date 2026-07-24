package com.indicadorescredito.clientes.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "clientes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Cliente {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String nome;

    /** Imutável após o cadastro — dígitos normalizados (sem pontuação), checksum validado em {@link com.indicadorescredito.clientes.validation.Cpf}. */
    @Column(nullable = false, unique = true, length = 11)
    private String documento;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private String telefone;

    @Column(name = "data_nascimento", nullable = false)
    private LocalDate dataNascimento;

    @Column(nullable = false)
    private boolean ativo;

    @Embedded
    private DadosFinanceiros dadosFinanceiros;

    /** Preenchido de forma assíncrona pelo evento score.calculado — nulo até o evento chegar. */
    private Integer score;

    private String faixa;

    private Integer segmento;

    @Column(name = "modelo_usado")
    private String modeloUsado;

    @Column(name = "score_atualizado_em")
    private LocalDateTime scoreAtualizadoEm;
}
