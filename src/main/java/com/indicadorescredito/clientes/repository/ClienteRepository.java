package com.indicadorescredito.clientes.repository;

import com.indicadorescredito.clientes.model.Cliente;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ClienteRepository extends JpaRepository<Cliente, UUID> {

    Optional<Cliente> findByDocumento(String documento);

    // CAST(:nome AS string) é necessário — sem ele, quando :nome é null, o driver do Postgres
    // não consegue inferir o tipo do parâmetro e cai pra bytea, quebrando LOWER() com
    // "function lower(bytea) does not exist" (achado real, via teste de verdade).
    // ativo=null -> sem filtro de status (mostra ativos e inativos); true/false filtra um dos
    // dois — quem decide o default (hoje: só ativos quando o request não pede status) é
    // ClienteController, não esta query.
    @Query("""
            SELECT c FROM Cliente c
            WHERE (:ativo IS NULL OR c.ativo = :ativo)
            AND (:nome IS NULL OR LOWER(c.nome) LIKE LOWER(CONCAT('%', CAST(:nome AS string), '%')))
            AND (:faixa IS NULL OR c.faixa = :faixa)
            AND (:segmento IS NULL OR c.segmento = :segmento)
            """)
    Page<Cliente> buscar(
            @Param("nome") String nome,
            @Param("faixa") String faixa,
            @Param("segmento") Integer segmento,
            @Param("ativo") Boolean ativo,
            Pageable pageable);

    @Query("""
            SELECT c FROM Cliente c
            WHERE c.ativo = true
            AND (:faixa IS NULL OR c.faixa = :faixa)
            AND (:segmento IS NULL OR c.segmento = :segmento)
            """)
    List<Cliente> buscarAtivos(@Param("faixa") String faixa, @Param("segmento") Integer segmento);
}
