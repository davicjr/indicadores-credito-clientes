package com.indicadorescredito.clientes.controller;

import com.indicadorescredito.clientes.dto.ClienteCreateRequest;
import com.indicadorescredito.clientes.dto.ClienteResponse;
import com.indicadorescredito.clientes.dto.ClienteResumoResponse;
import com.indicadorescredito.clientes.dto.ClienteUpdateRequest;
import com.indicadorescredito.clientes.dto.DistribuicaoMetricaResponse;
import com.indicadorescredito.clientes.dto.RecalculoScoresResponse;
import com.indicadorescredito.clientes.model.Cliente;
import com.indicadorescredito.clientes.service.ClienteService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/clientes")
public class ClienteController {

    private final ClienteService clienteService;

    public ClienteController(ClienteService clienteService) {
        this.clienteService = clienteService;
    }

    @PostMapping
    public ResponseEntity<ClienteResponse> criar(@Valid @RequestBody ClienteCreateRequest request) {
        Cliente cliente = clienteService.criar(request);
        return ResponseEntity.created(URI.create("/clientes/" + cliente.getId()))
                .body(ClienteResponse.from(cliente));
    }

    @GetMapping("/{id}")
    public ClienteResponse buscarPorId(@PathVariable UUID id) {
        return ClienteResponse.from(clienteService.buscarPorId(id));
    }

    @GetMapping("/resumo")
    public ClienteResumoResponse resumo(
            @RequestParam(required = false) String faixa,
            @RequestParam(required = false) Integer segmento,
            @RequestParam(required = false) String metrica,
            @RequestParam(required = false) Double min,
            @RequestParam(required = false) Double max) {
        return clienteService.resumo(faixa, segmento, metrica, min, max);
    }

    @GetMapping("/distribuicao/{metrica}")
    public DistribuicaoMetricaResponse distribuicaoPorMetrica(
            @PathVariable String metrica,
            @RequestParam(required = false) String faixa,
            @RequestParam(required = false) Integer segmento,
            @RequestParam(name = "metrica", required = false) String metricaFiltro,
            @RequestParam(required = false) Double min,
            @RequestParam(required = false) Double max) {
        return clienteService.distribuicaoPorMetrica(metrica, faixa, segmento, metricaFiltro, min, max);
    }

    /** status: "ativo" (default — preserva o comportamento de antes do filtro existir),
     * "inativo" ou "todos". Valor desconhecido cai no default (ativo), não vira erro — mesmo
     * espírito de filtro opcional dos outros parâmetros deste endpoint. */
    @GetMapping
    public Page<ClienteResponse> listar(
            @RequestParam(required = false) String nome,
            @RequestParam(required = false) String faixa,
            @RequestParam(required = false) Integer segmento,
            @RequestParam(required = false, defaultValue = "ativo") String status,
            @PageableDefault(sort = "nome") Pageable pageable) {
        return clienteService.listar(nome, faixa, segmento, ativoDoStatus(status), pageable)
                .map(ClienteResponse::from);
    }

    private Boolean ativoDoStatus(String status) {
        return switch (status) {
            case "inativo" -> false;
            case "todos" -> null;
            default -> true;
        };
    }

    @PutMapping("/{id}")
    public ClienteResponse atualizar(@PathVariable UUID id, @Valid @RequestBody ClienteUpdateRequest request) {
        return ClienteResponse.from(clienteService.atualizar(id, request));
    }

    @PatchMapping("/{id}/inativar")
    public ClienteResponse inativar(@PathVariable UUID id) {
        return ClienteResponse.from(clienteService.inativar(id));
    }

    @PatchMapping("/{id}/ativar")
    public ClienteResponse ativar(@PathVariable UUID id) {
        return ClienteResponse.from(clienteService.ativar(id));
    }

    /** Admin-only (ver SecurityConfig): dispara recálculo de score pra toda a carteira ativa —
     * blast radius maior que qualquer outro endpoint de /clientes/**, não uma operação por
     * registro. */
    @PostMapping("/recalcular-scores")
    public RecalculoScoresResponse recalcularScores() {
        return new RecalculoScoresResponse(clienteService.recalcularScores());
    }
}
