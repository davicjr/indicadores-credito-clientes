package com.indicadorescredito.clientes.service;

import com.indicadorescredito.clientes.dto.ClienteCreateRequest;
import com.indicadorescredito.clientes.dto.ClienteResumoResponse;
import com.indicadorescredito.clientes.dto.ClienteUpdateRequest;
import com.indicadorescredito.clientes.dto.DadosFinanceirosRequest;
import com.indicadorescredito.clientes.dto.DistribuicaoMetricaResponse;
import com.indicadorescredito.clientes.exception.ClienteNaoEncontradoException;
import com.indicadorescredito.clientes.exception.DocumentoJaCadastradoException;
import com.indicadorescredito.clientes.exception.MetricaDesconhecidaException;
import com.indicadorescredito.clientes.messaging.ClienteCadastradoEvento;
import com.indicadorescredito.clientes.messaging.ClienteCadastradoPublisher;
import com.indicadorescredito.clientes.model.Cliente;
import com.indicadorescredito.clientes.model.DadosFinanceiros;
import com.indicadorescredito.clientes.repository.ClienteRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClienteService {

    private final ClienteRepository clienteRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final ClienteCadastradoPublisher clienteCadastradoPublisher;

    public ClienteService(
            ClienteRepository clienteRepository,
            ApplicationEventPublisher eventPublisher,
            ClienteCadastradoPublisher clienteCadastradoPublisher) {
        this.clienteRepository = clienteRepository;
        this.eventPublisher = eventPublisher;
        this.clienteCadastradoPublisher = clienteCadastradoPublisher;
    }

    @Transactional
    public Cliente criar(ClienteCreateRequest request) {
        String documento = normalizarDocumento(request.documento());
        if (clienteRepository.findByDocumento(documento).isPresent()) {
            throw new DocumentoJaCadastradoException(documento);
        }
        Cliente cliente = Cliente.builder()
                .id(UUID.randomUUID())
                .nome(request.nome())
                .documento(documento)
                .email(request.email())
                .telefone(request.telefone())
                .dataNascimento(request.dataNascimento())
                .ativo(true)
                .dadosFinanceiros(paraDadosFinanceiros(request.dadosFinanceiros()))
                .build();
        Cliente salvo = clienteRepository.save(cliente);
        // só entregue de verdade depois do commit desta transação (ClienteCadastradoPublisher)
        eventPublisher.publishEvent(new ClienteCadastradoEvento(salvo));
        return salvo;
    }

    @Transactional(readOnly = true)
    public Cliente buscarPorId(UUID id) {
        return clienteRepository.findById(id).orElseThrow(() -> new ClienteNaoEncontradoException(id));
    }

    /** ativo=null lista ativos e inativos juntos; true/false filtra um dos dois. Quem decide o
     * default quando o request não especifica é o controller, não este método. */
    @Transactional(readOnly = true)
    public Page<Cliente> listar(String nome, String faixa, Integer segmento, Boolean ativo, Pageable pageable) {
        return clienteRepository.buscar(nome, faixa, segmento, ativo, pageable);
    }

    @Transactional
    public Cliente atualizar(UUID id, ClienteUpdateRequest request) {
        Cliente cliente = buscarPorId(id);
        cliente.setNome(request.nome());
        cliente.setEmail(request.email());
        cliente.setTelefone(request.telefone());
        cliente.setDataNascimento(request.dataNascimento());
        cliente.setDadosFinanceiros(paraDadosFinanceiros(request.dadosFinanceiros()));
        return clienteRepository.save(cliente);
    }

    /** Repetir a chamada não quebra nada — sempre resulta em ativo=false (idempotency-design). */
    @Transactional
    public Cliente inativar(UUID id) {
        Cliente cliente = buscarPorId(id);
        cliente.setAtivo(false);
        return clienteRepository.save(cliente);
    }

    /** Reverte inativar — inclusive pra cliente que nasceu inativo (nunca existiu fluxo de
     * criação inativa de verdade, mas nada aqui pressupõe que ativo=false só acontece via
     * inativar()). Idempotente como o par: repetir a chamada só resulta em ativo=true de novo. */
    @Transactional
    public Cliente ativar(UUID id) {
        Cliente cliente = buscarPorId(id);
        cliente.setAtivo(true);
        return clienteRepository.save(cliente);
    }

    /** Reentrega do mesmo score.calculado sobrescreve com o mesmo valor — idempotente por
     * construção, sem precisar de dedup por id de mensagem (idempotency-design). Assinatura em
     * campos primitivos, não no payload de mensageria — service não depende do pacote messaging. */
    @Transactional
    public Cliente atualizarScore(UUID clienteId, int score, String faixa, int segmento, String modeloUsado) {
        Cliente cliente = buscarPorId(clienteId);
        cliente.setScore(score);
        cliente.setFaixa(faixa);
        cliente.setSegmento(segmento);
        cliente.setModeloUsado(modeloUsado);
        cliente.setScoreAtualizadoEm(LocalDateTime.now());
        return clienteRepository.save(cliente);
    }

    /** Republica cliente.cadastrado pra todos os clientes ativos, forçando o -dados a
     * recalcular score/faixa/segmento com o modelo/escala atuais — não recalcula nada aqui
     * (não calcular score localmente é regra do projeto, ver CLAUDE.md). Reaproveita o MESMO
     * evento do cadastro normal (ver ClienteCadastradoPublisher.publicar) em vez de criar um
     * evento "recalculo" à parte — pro -dados o cálculo é sempre stateless a partir de
     * dados_financeiros, a origem do pedido não importa. Resposta chega depois, assíncrona, via
     * ScoreCalculadoConsumer, exatamente como um cadastro novo — método só dispara e retorna
     * quantos clientes entraram na fila, não espera a volta. Só ativos: cliente inativado não
     * precisa de score atualizado pra uma carteira que já não conta com ele (mesmo recorte que
     * resumo()/distribuicaoPorMetrica() já usam). */
    @Transactional(readOnly = true)
    public int recalcularScores() {
        List<Cliente> ativos = clienteRepository.buscarAtivos(null, null);
        ativos.forEach(clienteCadastradoPublisher::publicar);
        return ativos.size();
    }

    /** Carteira REAL (clientes cadastrados de verdade), não a base histórica de -dados —
     * scoreMedio e distribuições só consideram quem já tem score calculado (evento assíncrono
     * pode não ter chegado ainda). faixa/segmento/métrica opcionais (null = sem filtro) recalculam o
     * resumo só sobre o recorte filtrado — suporta o filtro cruzado do dashboard. */
    @Transactional(readOnly = true)
    public ClienteResumoResponse resumo(String faixa, Integer segmento) {
        return resumo(faixa, segmento, null, null, null);
    }

    /** Versão completa usada pelo dashboard: além de faixa/segmento, aceita o intervalo de
     * uma métrica selecionado numa barra do gráfico. */
    @Transactional(readOnly = true)
    public ClienteResumoResponse resumo(
            String faixa, Integer segmento, String metricaFiltro, Double min, Double max) {
        List<Cliente> ativos =
                filtrarPorMetrica(clienteRepository.buscarAtivos(faixa, segmento), metricaFiltro, min, max);
        List<Cliente> comScore = ativos.stream().filter(c -> c.getScore() != null).toList();

        Double scoreMedio = comScore.isEmpty()
                ? null
                : comScore.stream().mapToInt(Cliente::getScore).average().orElseThrow();

        Map<String, Long> porFaixa =
                comScore.stream().collect(Collectors.groupingBy(Cliente::getFaixa, Collectors.counting()));
        Map<Integer, Long> porSegmento =
                comScore.stream().collect(Collectors.groupingBy(Cliente::getSegmento, Collectors.counting()));

        List<ClienteResumoResponse.DistribuicaoFaixaItem> distribuicaoPorFaixa = porFaixa.entrySet().stream()
                .map(entry -> new ClienteResumoResponse.DistribuicaoFaixaItem(entry.getKey(), entry.getValue()))
                .toList();
        List<ClienteResumoResponse.DistribuicaoSegmentoItem> distribuicaoPorSegmento =
                porSegmento.entrySet().stream()
                        .map(entry ->
                                new ClienteResumoResponse.DistribuicaoSegmentoItem(entry.getKey(), entry.getValue()))
                        .toList();

        return new ClienteResumoResponse(ativos.size(), scoreMedio, distribuicaoPorFaixa, distribuicaoPorSegmento);
    }

    private static final Set<String> METRICAS_DISPONIVEIS = Set.of(
            "idade",
            "rendaMensal",
            "numeroDependentes",
            "utilizacaoCreditoRotativo",
            "razaoDividaRenda",
            "linhasCreditoAbertas",
            "emprestimosImobiliarios",
            "atrasos30a59Dias",
            "atrasos60a89Dias",
            "atrasos90DiasOuMais");

    // 8, não 5: teto de legibilidade de um bar chart de magnitude (1 hue, sequencial), não o
    // teto de identidade categórica (~5-6, esse é sobre diferenciar cor por CVD, não se aplica
    // aqui — é 1 série só). O algoritmo de agruparEmFaixas já é adaptativo: produz menos que o
    // teto quando não há variação real pra sustentar mais (ex.: métrica quase binária ainda sai
    // com 2 faixas, não infla artificialmente pra 8) — subir o teto só dá mais espaço pra
    // métrica com bastante variação discreta (ex.: atrasos) se espalhar em vez de espremer tudo
    // que passa do 5º valor distinto numa faixa só (achado real, via usuário revisando o
    // gráfico "Métricas dos clientes").
    private static final int MAX_FAIXAS = 8;

    /** Distribuição de uma métrica de entrada entre os clientes ativos reais — sem taxa de
     * inadimplência (diferente de -dados: não sabemos ainda se um cliente ativo vai
     * inadimplir). Faixas por quantil (até MAX_FAIXAS), não largura igual — mesmo motivo do qcut em
     * -dados: métrica com cauda longa empilharia quase tudo num bucket só. faixa/segmento/métrica
     * opcionais (null = sem filtro) recalculam a distribuição só sobre o recorte filtrado. */
    @Transactional(readOnly = true)
    public DistribuicaoMetricaResponse distribuicaoPorMetrica(String metrica, String faixa, Integer segmento) {
        return distribuicaoPorMetrica(metrica, faixa, segmento, null, null, null);
    }

    @Transactional(readOnly = true)
    public DistribuicaoMetricaResponse distribuicaoPorMetrica(
            String metrica,
            String faixa,
            Integer segmento,
            String metricaFiltro,
            Double min,
            Double max) {
        if (!METRICAS_DISPONIVEIS.contains(metrica)) {
            throw new MetricaDesconhecidaException(metrica);
        }

        List<Cliente> ativos = clienteRepository.buscarAtivos(faixa, segmento);
        validarFiltroMetrica(metricaFiltro, min, max);
        // Quando o próprio gráfico originou o filtro, mantém sua distribuição completa para
        // a barra selecionada continuar visível e poder ser clicada de novo para limpar.
        if (metricaFiltro != null && !metrica.equals(metricaFiltro)) {
            ativos = filtrarPorMetrica(ativos, metricaFiltro, min, max);
        }

        List<Double> valores = ativos.stream()
                .map(cliente -> valorDaMetrica(cliente, metrica))
                .filter(Objects::nonNull)
                .sorted()
                .toList();

        return new DistribuicaoMetricaResponse(metrica, agruparEmFaixas(valores));
    }

    private List<Cliente> filtrarPorMetrica(
            List<Cliente> clientes, String metricaFiltro, Double min, Double max) {
        validarFiltroMetrica(metricaFiltro, min, max);
        if (metricaFiltro == null) {
            return clientes;
        }
        return clientes.stream()
                .filter(cliente -> {
                    Double valor = valorDaMetrica(cliente, metricaFiltro);
                    return valor != null && valor >= min && valor <= max;
                })
                .toList();
    }

    private void validarFiltroMetrica(String metricaFiltro, Double min, Double max) {
        if (metricaFiltro == null) {
            return;
        }
        if (!METRICAS_DISPONIVEIS.contains(metricaFiltro)) {
            throw new MetricaDesconhecidaException(metricaFiltro);
        }
        if (min == null || max == null || !Double.isFinite(min) || !Double.isFinite(max) || min > max) {
            throw new IllegalArgumentException("intervalo da métrica inválido");
        }
    }

    private Double valorDaMetrica(Cliente cliente, String metrica) {
        DadosFinanceiros d = cliente.getDadosFinanceiros();
        return switch (metrica) {
            case "idade" -> (double) Period.between(cliente.getDataNascimento(), LocalDate.now()).getYears();
            case "rendaMensal" -> d.getRendaMensal() == null ? null : d.getRendaMensal().doubleValue();
            case "numeroDependentes" ->
                    d.getNumeroDependentes() == null ? null : d.getNumeroDependentes().doubleValue();
            case "utilizacaoCreditoRotativo" -> d.getUtilizacaoCreditoRotativo().doubleValue();
            case "razaoDividaRenda" -> d.getRazaoDividaRenda().doubleValue();
            case "linhasCreditoAbertas" -> (double) d.getLinhasCreditoAbertas();
            case "emprestimosImobiliarios" -> (double) d.getEmprestimosImobiliarios();
            case "atrasos30a59Dias" -> (double) d.getAtrasos30a59Dias();
            case "atrasos60a89Dias" -> (double) d.getAtrasos60a89Dias();
            case "atrasos90DiasOuMais" -> (double) d.getAtrasos90DiasOuMais();
            default -> throw new MetricaDesconhecidaException(metrica);
        };
    }

    /** Quantil que nunca parte um valor distinto no meio de duas faixas — achado real: pra
     * métrica com poucos valores distintos mas MUITO concentrada num deles (ex.:
     * atrasos30a59Dias, >80% das linhas em 0, mas com 12+ valores distintos ao todo, então o
     * guard antigo de "valoresDistintos <= MAX_FAIXAS" não pegava esse caso), corte por ÍNDICE
     * cru cortava a mesma sequência de zeros em várias faixas com rótulo idêntico ("0-0"
     * repetido MAX_FAIXAS-1 vezes) e toda a variação real (1 a 13) ficava espremida numa faixa
     * só — pro usuário parecia "gráfico quebrado, valores duplicados".
     *
     * Agrupa por valor exato primeiro (mesma ideia de antes), depois acumula grupos INTEIROS
     * (nunca uma fração de um grupo) até atingir o tamanho-alvo de cada faixa — um valor que
     * sozinho já ultrapassa o alvo vira sua própria faixa (correto: é isso que "muito
     * concentrado" significa). Tamanho-alvo é recalculado a cada faixa em cima do que SOBROU
     * (não do total original) — achado real: com alvo fixo, depois que "0" engolia bem mais que
     * sua fatia justa, o resto (ex.: valores 1 a 13) ainda cabia inteiro "abaixo do alvo
     * original" e virava uma faixa só ("1-13"), gorda e pouco informativa, mesmo sobrando slot
     * de faixa pra usar. Recalcular pelo que resta faz o resto se espalhar de verdade pelos
     * slots restantes, em vez de todo o resto virar 1 faixa gigante.
     * Produz até MAX_FAIXAS faixas, nunca duas com o mesmo min/max, podendo produzir menos que
     * MAX_FAIXAS quando há poucos valores distintos de verdade (mesmo comportamento de antes
     * pro caso simples — esse método agora cobre os dois casos com uma lógica só). */
    private List<DistribuicaoMetricaResponse.FaixaItem> agruparEmFaixas(List<Double> valoresOrdenados) {
        if (valoresOrdenados.isEmpty()) {
            return List.of();
        }

        List<double[]> grupos = new ArrayList<>(); // [valor, contagem], ordenado por valor
        double valorAtual = valoresOrdenados.get(0);
        long contagemAtual = 0;
        for (double valor : valoresOrdenados) {
            if (valor != valorAtual) {
                grupos.add(new double[] {valorAtual, contagemAtual});
                valorAtual = valor;
                contagemAtual = 0;
            }
            contagemAtual++;
        }
        grupos.add(new double[] {valorAtual, contagemAtual});

        List<DistribuicaoMetricaResponse.FaixaItem> faixas = new ArrayList<>();
        long totalRestante = valoresOrdenados.size();
        int i = 0;
        for (int faixaIdx = 0; faixaIdx < MAX_FAIXAS && i < grupos.size(); faixaIdx++) {
            int faixasRestantes = MAX_FAIXAS - faixaIdx;
            boolean ultimaFaixaPermitida = faixasRestantes == 1;
            double tamanhoAlvo = (double) totalRestante / faixasRestantes;
            double min = grupos.get(i)[0];
            double max = min;
            long contagemFaixa = 0;
            do {
                max = grupos.get(i)[0];
                contagemFaixa += (long) grupos.get(i)[1];
                i++;
                // última faixa permitida absorve TUDO que sobrar (senão o resto da cauda
                // desaparece) — as outras param assim que atingem o tamanho-alvo (recalculado
                // pro que resta, não o alvo do total original).
            } while (i < grupos.size() && (ultimaFaixaPermitida || contagemFaixa < tamanhoAlvo));
            faixas.add(new DistribuicaoMetricaResponse.FaixaItem(min, max, contagemFaixa));
            totalRestante -= contagemFaixa;
        }
        return faixas;
    }

    private String normalizarDocumento(String documento) {
        return documento.replaceAll("\\D", "");
    }

    private DadosFinanceiros paraDadosFinanceiros(DadosFinanceirosRequest request) {
        return DadosFinanceiros.builder()
                .rendaMensal(request.rendaMensal())
                .numeroDependentes(request.numeroDependentes())
                .utilizacaoCreditoRotativo(request.utilizacaoCreditoRotativo())
                .razaoDividaRenda(request.razaoDividaRenda())
                .linhasCreditoAbertas(request.linhasCreditoAbertas())
                .emprestimosImobiliarios(request.emprestimosImobiliarios())
                .atrasos30a59Dias(request.atrasos30a59Dias())
                .atrasos60a89Dias(request.atrasos60a89Dias())
                .atrasos90DiasOuMais(request.atrasos90DiasOuMais())
                .build();
    }
}
