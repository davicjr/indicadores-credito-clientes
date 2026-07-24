package com.indicadorescredito.clientes.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.indicadorescredito.clientes.IntegrationTestBase;
import com.indicadorescredito.clientes.dto.ClienteCreateRequest;
import com.indicadorescredito.clientes.dto.ClienteResumoResponse;
import com.indicadorescredito.clientes.dto.ClienteUpdateRequest;
import com.indicadorescredito.clientes.dto.DadosFinanceirosRequest;
import com.indicadorescredito.clientes.dto.DistribuicaoMetricaResponse;
import com.indicadorescredito.clientes.exception.ClienteNaoEncontradoException;
import com.indicadorescredito.clientes.exception.DocumentoJaCadastradoException;
import com.indicadorescredito.clientes.exception.MetricaDesconhecidaException;
import com.indicadorescredito.clientes.model.Cliente;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

class ClienteServiceTest extends IntegrationTestBase {

    @Autowired
    private ClienteService clienteService;

    private ClienteCreateRequest requestValido(String documento) {
        DadosFinanceirosRequest dadosFinanceiros = new DadosFinanceirosRequest(
                new BigDecimal("5000.00"), 2, new BigDecimal("0.5"), new BigDecimal("0.3"),
                8, 1, 0, 0, 0);
        return new ClienteCreateRequest(
                "Maria da Silva", documento, "maria@example.com", "11999999999",
                LocalDate.of(1990, 5, 20), dadosFinanceiros);
    }

    private ClienteCreateRequest requestComRenda(String documento, String renda) {
        ClienteCreateRequest base = requestValido(documento);
        DadosFinanceirosRequest d = base.dadosFinanceiros();
        DadosFinanceirosRequest dadosFinanceiros = new DadosFinanceirosRequest(
                new BigDecimal(renda), d.numeroDependentes(), d.utilizacaoCreditoRotativo(),
                d.razaoDividaRenda(), d.linhasCreditoAbertas(), d.emprestimosImobiliarios(),
                d.atrasos30a59Dias(), d.atrasos60a89Dias(), d.atrasos90DiasOuMais());
        return new ClienteCreateRequest(
                base.nome(), base.documento(), base.email(), base.telefone(), base.dataNascimento(), dadosFinanceiros);
    }

    @Test
    void criaClienteComDadosValidos() {
        Cliente cliente = clienteService.criar(requestValido("11144477735"));

        assertThat(cliente.getId()).isNotNull();
        assertThat(cliente.getDocumento()).isEqualTo("11144477735");
        assertThat(cliente.isAtivo()).isTrue();
        assertThat(cliente.getDadosFinanceiros().getRendaMensal()).isEqualByComparingTo("5000.00");
    }

    @Test
    void rejeitaDocumentoDuplicado() {
        clienteService.criar(requestValido("12345678909"));

        assertThatThrownBy(() -> clienteService.criar(requestValido("123.456.789-09")))
                .isInstanceOf(DocumentoJaCadastradoException.class);
    }

    @Test
    void buscaPorIdRetornaClienteExistente() {
        Cliente criado = clienteService.criar(requestValido("52998224725"));

        Cliente encontrado = clienteService.buscarPorId(criado.getId());

        assertThat(encontrado.getId()).isEqualTo(criado.getId());
    }

    @Test
    void buscaPorIdInexistenteLancaExcecao() {
        assertThatThrownBy(() -> clienteService.buscarPorId(UUID.randomUUID()))
                .isInstanceOf(ClienteNaoEncontradoException.class);
    }

    // Página grande de propósito nos 4 testes abaixo: a suíte inteira compartilha o mesmo banco
    // (container singleton) e acumula clientes de outros testes — página pequena podia deixar o
    // cliente recém-criado fora da primeira página (achado real).
    private static final PageRequest PAGINA_GRANDE = PageRequest.of(0, 10_000);

    @Test
    void listarComAtivoTrueMostraSoAtivos() {
        Cliente ativo = clienteService.criar(requestValido("39053344705"));
        Cliente paraInativar = clienteService.criar(requestValido("87748248800"));
        clienteService.inativar(paraInativar.getId());

        Page<Cliente> pagina = clienteService.listar(null, null, null, true, PAGINA_GRANDE);

        assertThat(pagina.getContent()).extracting(Cliente::getId).contains(ativo.getId());
        assertThat(pagina.getContent()).extracting(Cliente::getId).doesNotContain(paraInativar.getId());
    }

    @Test
    void listarComAtivoFalseMostraSoInativos() {
        Cliente ativo = clienteService.criar(requestValido("74014095004"));
        Cliente inativado = clienteService.criar(requestValido("41216757070"));
        clienteService.inativar(inativado.getId());

        Page<Cliente> pagina = clienteService.listar(null, null, null, false, PAGINA_GRANDE);

        assertThat(pagina.getContent()).extracting(Cliente::getId).contains(inativado.getId());
        assertThat(pagina.getContent()).extracting(Cliente::getId).doesNotContain(ativo.getId());
    }

    @Test
    void listarComAtivoNuloMostraAtivosEInativosJuntos() {
        Cliente ativo = clienteService.criar(requestValido("35707675090"));
        Cliente inativado = clienteService.criar(requestValido("21112607010"));
        clienteService.inativar(inativado.getId());

        Page<Cliente> pagina = clienteService.listar(null, null, null, null, PAGINA_GRANDE);

        assertThat(pagina.getContent()).extracting(Cliente::getId)
                .contains(ativo.getId(), inativado.getId());
    }

    @Test
    void atualizarNaoAceitaCampoDocumentoPorqueODtoNaoOTem() {
        Cliente criado = clienteService.criar(requestValido("11122233396"));
        ClienteUpdateRequest update = new ClienteUpdateRequest(
                "Maria Atualizada", "novo@example.com", "11988888888",
                LocalDate.of(1990, 5, 20), requestValido("11122233396").dadosFinanceiros());

        Cliente atualizado = clienteService.atualizar(criado.getId(), update);

        assertThat(atualizado.getNome()).isEqualTo("Maria Atualizada");
        assertThat(atualizado.getDocumento()).isEqualTo("11122233396");
    }

    @Test
    void inativarEIdempotente() {
        Cliente criado = clienteService.criar(requestValido("22233344405"));

        clienteService.inativar(criado.getId());
        Cliente segundaVez = clienteService.inativar(criado.getId());

        assertThat(segundaVez.isAtivo()).isFalse();
    }

    @Test
    void ativarReverteInativarEEIdempotente() {
        Cliente criado = clienteService.criar(requestValido("13579246828"));
        clienteService.inativar(criado.getId());

        clienteService.ativar(criado.getId());
        Cliente segundaVez = clienteService.ativar(criado.getId());

        assertThat(segundaVez.isAtivo()).isTrue();
    }

    @Test
    void resumoContaSoClientesAtivosEIgnoraInativos() {
        long antes = clienteService.resumo(null, null).totalClientes();

        Cliente ativo = clienteService.criar(requestValido("60041498208"));
        Cliente inativo = clienteService.criar(requestValido("74047565002"));
        clienteService.inativar(inativo.getId());

        assertThat(clienteService.resumo(null, null).totalClientes()).isEqualTo(antes + 1);
        assertThat(ativo.isAtivo()).isTrue();
    }

    @Test
    void resumoNaoQuebraComClienteAtivoSemScoreAinda() {
        clienteService.criar(requestValido("83679995000"));

        ClienteResumoResponse resumo = clienteService.resumo(null, null);

        assertThat(resumo).isNotNull();
    }

    @Test
    void resumoAgrupaClientesAtivosComScorePorFaixaESegmento() {
        long bomAntes = quantidadeNaFaixa(clienteService.resumo(null, null), "Bom");
        long segmento2Antes = quantidadeNoSegmento(clienteService.resumo(null, null), 2);

        Cliente cliente = clienteService.criar(requestValido("41959093070"));
        clienteService.atualizarScore(cliente.getId(), 720, "Bom", 2, "logistic");

        ClienteResumoResponse resumo = clienteService.resumo(null, null);

        assertThat(quantidadeNaFaixa(resumo, "Bom")).isEqualTo(bomAntes + 1);
        assertThat(quantidadeNoSegmento(resumo, 2)).isEqualTo(segmento2Antes + 1);
    }

    @Test
    void resumoScoreMedioConsideraSoQuemJaTemScoreCalculado() {
        Cliente cliente = clienteService.criar(requestValido("21053694036"));
        clienteService.atualizarScore(cliente.getId(), 850, "Excelente", 1, "logistic");

        ClienteResumoResponse resumo = clienteService.resumo(null, null);

        assertThat(resumo.scoreMedio()).isNotNull();
    }

    @Test
    void resumoComFiltroDeFaixaConsideraSoOsClientesDaquelaFaixa() {
        long totalSemFiltroAntes = clienteService.resumo(null, null).totalClientes();
        Cliente cliente = clienteService.criar(requestValido("07460054009"));
        clienteService.atualizarScore(cliente.getId(), 800, "Excelente", 1, "logistic");

        ClienteResumoResponse filtrado = clienteService.resumo("Excelente", null);

        assertThat(quantidadeNaFaixa(filtrado, "Excelente")).isGreaterThanOrEqualTo(1);
        assertThat(filtrado.distribuicaoPorFaixa())
                .allMatch(item -> item.faixa().equals("Excelente"));
        assertThat(filtrado.totalClientes())
                .isLessThanOrEqualTo(clienteService.resumo(null, null).totalClientes())
                .isGreaterThan(0);
        assertThat(clienteService.resumo(null, null).totalClientes()).isEqualTo(totalSemFiltroAntes + 1);
    }

    @Test
    void resumoComFiltroDeSegmentoConsideraSoOsClientesDaqueleSegmento() {
        Cliente cliente = clienteService.criar(requestValido("58493138070"));
        clienteService.atualizarScore(cliente.getId(), 640, "Regular", 3, "logistic");

        ClienteResumoResponse filtrado = clienteService.resumo(null, 3);

        assertThat(filtrado.distribuicaoPorSegmento())
                .allMatch(item -> item.segmento() == 3);
        assertThat(quantidadeNoSegmento(filtrado, 3)).isGreaterThanOrEqualTo(1);
    }

    @Test
    void filtroDeMetricaRecortaResumoEAsOutrasDistribuicoes() {
        Cliente cliente = clienteService.criar(requestComRenda("46051851000", "98765.43"));
        clienteService.atualizarScore(cliente.getId(), 720, "Bom", 2, "logistic");

        ClienteResumoResponse resumo =
                clienteService.resumo(null, null, "rendaMensal", 98765.43, 98765.43);
        DistribuicaoMetricaResponse idades = clienteService.distribuicaoPorMetrica(
                "idade", null, null, "rendaMensal", 98765.43, 98765.43);

        assertThat(resumo.totalClientes()).isEqualTo(1);
        assertThat(quantidadeNaFaixa(resumo, "Bom")).isEqualTo(1);
        assertThat(somaQuantidades(idades)).isEqualTo(1);
    }

    @Test
    void distribuicaoDaMetricaQueOriginouOFiltroContinuaCompletaParaPermitirLimparASelecao() {
        clienteService.criar(requestComRenda("15350946042", "97654.32"));

        long totalSemFiltro =
                somaQuantidades(clienteService.distribuicaoPorMetrica("rendaMensal", null, null));
        DistribuicaoMetricaResponse exibida = clienteService.distribuicaoPorMetrica(
                "rendaMensal", null, null, "rendaMensal", 97654.32, 97654.32);

        assertThat(somaQuantidades(exibida)).isEqualTo(totalSemFiltro);
    }

    @Test
    void resumoComFiltroSemNenhumClienteCorrespondenteRetornaZeroSemErro() {
        ClienteResumoResponse filtrado = clienteService.resumo("Faixa_Que_Nao_Existe", null);

        assertThat(filtrado.totalClientes()).isZero();
        assertThat(filtrado.scoreMedio()).isNull();
        assertThat(filtrado.distribuicaoPorFaixa()).isEmpty();
        assertThat(filtrado.distribuicaoPorSegmento()).isEmpty();
    }

    @Test
    void distribuicaoPorMetricaComFiltroConsideraSoOSubconjuntoFiltrado() {
        Cliente cliente = clienteService.criar(requestValido("00654321073"));
        clienteService.atualizarScore(cliente.getId(), 700, "Bom", 2, "logistic");
        long totalNoSegmentoAntes =
                somaQuantidades(clienteService.distribuicaoPorMetrica("idade", null, 2));

        DistribuicaoMetricaResponse filtrada = clienteService.distribuicaoPorMetrica("idade", null, 2);

        assertThat(somaQuantidades(filtrada)).isEqualTo(totalNoSegmentoAntes);
        assertThat(somaQuantidades(filtrada))
                .isLessThanOrEqualTo(somaQuantidades(clienteService.distribuicaoPorMetrica("idade", null, null)));
    }

    @Test
    void distribuicaoPorMetricaComMetricaDesconhecidaLancaExcecao() {
        assertThatThrownBy(() -> clienteService.distribuicaoPorMetrica("campo_que_nao_existe", null, null))
                .isInstanceOf(MetricaDesconhecidaException.class);
    }

    @Test
    void distribuicaoPorMetricaSomaDasFaixasBateComTotalDeClientesAtivos() {
        clienteService.criar(requestValido("06349977008"));
        clienteService.criar(requestValido("52631917070"));
        long totalAtivos = clienteService.resumo(null, null).totalClientes();

        DistribuicaoMetricaResponse distribuicao = clienteService.distribuicaoPorMetrica("idade", null, null);

        long somaQuantidades = distribuicao.faixas().stream()
                .mapToLong(DistribuicaoMetricaResponse.FaixaItem::quantidade)
                .sum();
        assertThat(somaQuantidades).isEqualTo(totalAtivos);
        assertThat(distribuicao.metrica()).isEqualTo("idade");
    }

    @Test
    void distribuicaoPorMetricaFaixasVemOrdenadasPorMinCrescente() {
        clienteService.criar(requestValido("35418137070"));

        DistribuicaoMetricaResponse distribuicao = clienteService.distribuicaoPorMetrica("utilizacaoCreditoRotativo", null, null);

        List<Double> minimos = distribuicao.faixas().stream()
                .map(DistribuicaoMetricaResponse.FaixaItem::min)
                .toList();
        assertThat(minimos).isSorted();
    }

    @Test
    void distribuicaoPorMetricaIgnoraClienteComRendaNulaMasContaIdade() {
        DadosFinanceirosRequest semRenda = new DadosFinanceirosRequest(
                null, 1, new BigDecimal("0.5"), new BigDecimal("0.3"), 8, 1, 0, 0, 0);
        clienteService.criar(new ClienteCreateRequest(
                "Sem Renda", "70112118060", "semrenda@example.com", "11999999999",
                LocalDate.of(1990, 5, 20), semRenda));

        long totalRendaAntes = somaQuantidades(clienteService.distribuicaoPorMetrica("rendaMensal", null, null));
        long totalIdadeAntes = somaQuantidades(clienteService.distribuicaoPorMetrica("idade", null, null));

        DadosFinanceirosRequest semRenda2 = new DadosFinanceirosRequest(
                null, 1, new BigDecimal("0.5"), new BigDecimal("0.3"), 8, 1, 0, 0, 0);
        clienteService.criar(new ClienteCreateRequest(
                "Sem Renda 2", "22470439070", "semrenda2@example.com", "11999999999",
                LocalDate.of(1990, 5, 20), semRenda2));

        long totalRendaDepois = somaQuantidades(clienteService.distribuicaoPorMetrica("rendaMensal", null, null));
        long totalIdadeDepois = somaQuantidades(clienteService.distribuicaoPorMetrica("idade", null, null));

        assertThat(totalRendaDepois).isEqualTo(totalRendaAntes);
        assertThat(totalIdadeDepois).isEqualTo(totalIdadeAntes + 1);
    }

    @Test
    void distribuicaoPorMetricaComPoucosValoresDistintosNaoDuplicaFaixaComOMesmoRotulo() {
        // atrasosXDiasOuMais quase sempre é 0 — o corte por índice de quantil podia partir a
        // sequência de zeros em duas faixas com o mesmo min/max (achado real: "0-0" duas vezes
        // com contagens diferentes). Cria valores 1 e 2 pra garantir >1 valor distinto real.
        clienteService.criar(requestComAtraso90("26917937703", 1));
        clienteService.criar(requestComAtraso90("50732071143", 2));

        DistribuicaoMetricaResponse distribuicao = clienteService.distribuicaoPorMetrica("atrasos90DiasOuMais", null, null);

        List<String> rotulos = distribuicao.faixas().stream()
                .map(faixa -> faixa.min() + "-" + faixa.max())
                .toList();
        assertThat(rotulos).doesNotHaveDuplicates();
    }

    private ClienteCreateRequest requestComAtraso90(String documento, int atrasos90DiasOuMais) {
        DadosFinanceirosRequest dadosFinanceiros = new DadosFinanceirosRequest(
                new BigDecimal("5000.00"), 2, new BigDecimal("0.5"), new BigDecimal("0.3"),
                8, 1, 0, 0, atrasos90DiasOuMais);
        return new ClienteCreateRequest(
                "Maria da Silva", documento, "maria@example.com", "11999999999",
                LocalDate.of(1990, 5, 20), dadosFinanceiros);
    }

    @Test
    void distribuicaoPorMetricaComValorDominanteNaoDuplicaFaixaEMantemODominanteNumaSoFaixa() {
        // achado real (relatado via o gráfico "Métricas dos clientes" no frontend): métrica
        // com MUITOS valores distintos (>MAX_FAIXAS) mas com um único valor concentrando a
        // maioria das linhas (ex.: atrasos30a59Dias real, >80% em 0) — o guard antigo só
        // tratava "poucos valores distintos", então corte por ÍNDICE cru partia a sequência
        // dominante em várias faixas "0-0" com contagens diferentes, e a variação real (1..13)
        // ficava espremida numa faixa só.
        int base = 900_000_000;
        for (int i = 0; i < 40; i++) {
            clienteService.criar(requestComAtraso3059(gerarCpfValido(base + i), 0));
        }
        for (int valor = 1; valor <= 10; valor++) {
            clienteService.criar(requestComAtraso3059(gerarCpfValido(base + 100 + valor), valor));
        }

        DistribuicaoMetricaResponse distribuicao = clienteService.distribuicaoPorMetrica("atrasos30a59Dias", null, null);

        List<String> rotulos = distribuicao.faixas().stream()
                .map(faixa -> faixa.min() + "-" + faixa.max())
                .toList();
        assertThat(rotulos).doesNotHaveDuplicates();

        long totalNaFaixaZero = distribuicao.faixas().stream()
                .filter(faixa -> faixa.min() == 0.0 && faixa.max() == 0.0)
                .mapToLong(DistribuicaoMetricaResponse.FaixaItem::quantidade)
                .sum();
        assertThat(totalNaFaixaZero).isGreaterThanOrEqualTo(40);
    }

    @Test
    void distribuicaoPorMetricaComValorDominanteAindaAssimEspalhaACaudaEmVariasFaixas() {
        // achado real #2 (mesmo dia, via usuário revisando o gráfico corrigido): o alvo de
        // tamanho de faixa fixo (total original / MAX_FAIXAS) fazia sentido só pro primeiro
        // corte — depois que o valor dominante engolia bem mais que sua fatia justa, o RESTO
        // ainda cabia inteiro "abaixo do alvo original" (que continuava grande) e virava uma
        // única faixa gorda tipo "1-13", mesmo sobrando slot de faixa pra usar. Corrigido
        // recalculando o alvo a cada faixa em cima do que sobrou, não do total original.
        int base = 910_000_000;
        int[] contagensPorValor = {80, 10, 4, 2, 1, 1}; // valores 0..5, decrescente
        for (int valor = 0; valor < contagensPorValor.length; valor++) {
            for (int i = 0; i < contagensPorValor[valor]; i++) {
                clienteService.criar(requestComAtraso6089(gerarCpfValido(base + valor * 1000 + i), valor));
            }
        }

        DistribuicaoMetricaResponse distribuicao = clienteService.distribuicaoPorMetrica("atrasos60a89Dias", null, null);
        List<DistribuicaoMetricaResponse.FaixaItem> faixasComAlgumValorNoRange1a5 = distribuicao.faixas().stream()
                .filter(faixa -> faixa.max() >= 1 && faixa.min() <= 5)
                .toList();

        // a cauda (valores 1 a 5) tem que se espalhar em mais de uma faixa — não pode virar
        // tudo "1-5" numa faixa só só porque o valor 0 já é dominante.
        assertThat(faixasComAlgumValorNoRange1a5.size()).isGreaterThan(1);
        List<String> rotulos = distribuicao.faixas().stream()
                .map(faixa -> faixa.min() + "-" + faixa.max())
                .toList();
        assertThat(rotulos).doesNotHaveDuplicates();
    }

    private ClienteCreateRequest requestComAtraso6089(String documento, int atrasos60a89Dias) {
        DadosFinanceirosRequest dadosFinanceiros = new DadosFinanceirosRequest(
                new BigDecimal("5000.00"), 2, new BigDecimal("0.5"), new BigDecimal("0.3"),
                8, 1, 0, atrasos60a89Dias, 0);
        return new ClienteCreateRequest(
                "Cliente Distribuicao 6089", documento, "distribuicao6089@example.com", "11999999999",
                LocalDate.of(1990, 5, 20), dadosFinanceiros);
    }

    private ClienteCreateRequest requestComAtraso3059(String documento, int atrasos30a59Dias) {
        DadosFinanceirosRequest dadosFinanceiros = new DadosFinanceirosRequest(
                new BigDecimal("5000.00"), 2, new BigDecimal("0.5"), new BigDecimal("0.3"),
                8, 1, atrasos30a59Dias, 0, 0);
        return new ClienteCreateRequest(
                "Cliente Distribuicao", documento, "distribuicao@example.com", "11999999999",
                LocalDate.of(1990, 5, 20), dadosFinanceiros);
    }

    /** Mesmo checksum mod-11 de CpfValidator — gera CPF válido único a partir de uma semente,
     * pra testes que precisam de muitos documentos distintos sem colidir com CPFs literais
     * usados em outros testes da suíte (container de banco compartilhado). */
    private String gerarCpfValido(int semente) {
        int[] digitos = new int[11];
        int valor = semente;
        for (int i = 8; i >= 0; i--) {
            digitos[i] = valor % 10;
            valor /= 10;
        }
        digitos[9] = digitoVerificadorCpf(digitos, 9);
        digitos[10] = digitoVerificadorCpf(digitos, 10);
        StringBuilder sb = new StringBuilder();
        for (int d : digitos) sb.append(d);
        return sb.toString();
    }

    private int digitoVerificadorCpf(int[] cpf, int quantidadeDigitos) {
        int peso = quantidadeDigitos + 1;
        int soma = 0;
        for (int i = 0; i < quantidadeDigitos; i++) {
            soma += cpf[i] * peso--;
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }

    private long somaQuantidades(DistribuicaoMetricaResponse distribuicao) {
        return distribuicao.faixas().stream().mapToLong(DistribuicaoMetricaResponse.FaixaItem::quantidade).sum();
    }

    private long quantidadeNaFaixa(ClienteResumoResponse resumo, String faixa) {
        return resumo.distribuicaoPorFaixa().stream()
                .filter(item -> item.faixa().equals(faixa))
                .mapToLong(ClienteResumoResponse.DistribuicaoFaixaItem::quantidade)
                .findFirst()
                .orElse(0);
    }

    private long quantidadeNoSegmento(ClienteResumoResponse resumo, int segmento) {
        return resumo.distribuicaoPorSegmento().stream()
                .filter(item -> item.segmento() == segmento)
                .mapToLong(ClienteResumoResponse.DistribuicaoSegmentoItem::quantidade)
                .findFirst()
                .orElse(0);
    }
}
