package com.indicadorescredito.clientes.controller;

import static org.hamcrest.Matchers.is;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.indicadorescredito.clientes.IntegrationTestBase;
import com.indicadorescredito.clientes.dto.ClienteCreateRequest;
import com.indicadorescredito.clientes.dto.ClienteUpdateRequest;
import com.indicadorescredito.clientes.dto.DadosFinanceirosRequest;
import com.indicadorescredito.clientes.model.Cliente;
import com.indicadorescredito.clientes.model.Papel;
import com.indicadorescredito.clientes.security.JwtService;
import com.indicadorescredito.clientes.service.ClienteService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** /clientes/** exige autenticação (qualquer papel) desde o módulo autenticacao — todo request
 * passa por comAuth() pra anexar um JWT de teste válido. */
@AutoConfigureMockMvc
class ClienteControllerTest extends IntegrationTestBase {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ClienteService clienteService;

    @Autowired
    private JwtService jwtService;

    private String token;

    @BeforeEach
    void gerarTokenDeTeste() {
        token = jwtService.gerar(UUID.randomUUID(), Papel.ANALISTA);
    }

    private MockHttpServletRequestBuilder comAuth(MockHttpServletRequestBuilder builder) {
        return builder.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }

    private ClienteCreateRequest requestValido(String documento) {
        DadosFinanceirosRequest dadosFinanceiros = new DadosFinanceirosRequest(
                new BigDecimal("5000.00"), 2, new BigDecimal("0.5"), new BigDecimal("0.3"),
                8, 1, 0, 0, 0);
        return new ClienteCreateRequest(
                "João Souza", documento, "joao@example.com", "11999999999",
                LocalDate.of(1985, 3, 10), dadosFinanceiros);
    }

    @Test
    void criarRetorna201ComLocationEBody() throws Exception {
        mockMvc.perform(comAuth(post("/clientes"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestValido("47238587335"))))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.documento", is("47238587335")))
                .andExpect(jsonPath("$.ativo", is(true)));
    }

    @Test
    void criarSemTokenRetorna401() throws Exception {
        mockMvc.perform(post("/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestValido("47238587335"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.erro", is("nao_autenticado")));
    }

    @Test
    void criarComCpfInvalidoRetorna422ComCampoDetalhado() throws Exception {
        mockMvc.perform(comAuth(post("/clientes"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestValido("11111111111"))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.campos.documento").exists());
    }

    @Test
    void criarComDocumentoDuplicadoRetorna409() throws Exception {
        clienteService.criar(requestValido("74655787368"));

        mockMvc.perform(comAuth(post("/clientes"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestValido("746.557.873-68"))))
                .andExpect(status().isConflict());
    }

    @Test
    void buscarPorIdExistenteRetorna200() throws Exception {
        Cliente cliente = clienteService.criar(requestValido("06550459028"));

        mockMvc.perform(comAuth(get("/clientes/{id}", cliente.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(cliente.getId().toString())));
    }

    @Test
    void buscarPorIdInexistenteRetorna404() throws Exception {
        mockMvc.perform(comAuth(get("/clientes/{id}", UUID.randomUUID())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.erro", is("cliente_nao_encontrado")));
    }

    @Test
    void listarRetornaSoAtivos() throws Exception {
        Cliente ativo = clienteService.criar(requestValido("83046465017"));
        Cliente inativo = clienteService.criar(requestValido("55853301012"));
        clienteService.inativar(inativo.getId());

        mockMvc.perform(comAuth(get("/clientes")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.id=='" + ativo.getId() + "')]").exists())
                .andExpect(jsonPath("$.content[?(@.id=='" + inativo.getId() + "')]").doesNotExist());
    }

    @Test
    void listarComStatusInativoRetornaSoInativos() throws Exception {
        Cliente ativo = clienteService.criar(requestValido("06550542080"));
        Cliente inativo = clienteService.criar(requestValido("77219695000"));
        clienteService.inativar(inativo.getId());

        mockMvc.perform(comAuth(get("/clientes").param("status", "inativo")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.id=='" + inativo.getId() + "')]").exists())
                .andExpect(jsonPath("$.content[?(@.id=='" + ativo.getId() + "')]").doesNotExist());
    }

    @Test
    void listarComStatusTodosRetornaAtivosEInativos() throws Exception {
        Cliente ativo = clienteService.criar(requestValido("36447569070"));
        Cliente inativo = clienteService.criar(requestValido("50964295000"));
        clienteService.inativar(inativo.getId());

        mockMvc.perform(comAuth(get("/clientes").param("status", "todos")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.id=='" + ativo.getId() + "')]").exists())
                .andExpect(jsonPath("$.content[?(@.id=='" + inativo.getId() + "')]").exists());
    }

    @Test
    void listarComBuscaPorNomeFiltraCaseInsensitive() throws Exception {
        Cliente ana = clienteService.criar(new ClienteCreateRequest(
                "Ana Ribeiro", "35730594040", "ana@example.com", "11999999999",
                LocalDate.of(1985, 3, 10), requestValido("35730594040").dadosFinanceiros()));
        Cliente bruno = clienteService.criar(new ClienteCreateRequest(
                "Bruno Alves", "56537980090", "bruno@example.com", "11999999999",
                LocalDate.of(1985, 3, 10), requestValido("56537980090").dadosFinanceiros()));

        mockMvc.perform(comAuth(get("/clientes").param("nome", "ana")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.id=='" + ana.getId() + "')]").exists())
                .andExpect(jsonPath("$.content[?(@.id=='" + bruno.getId() + "')]").doesNotExist());
    }

    @Test
    void listarComFiltroPorFaixaRetornaSoCorrespondentes() throws Exception {
        Cliente bom = clienteService.criar(requestValido("64451097005"));
        Cliente ruim = clienteService.criar(requestValido("83757390009"));
        clienteService.atualizarScore(bom.getId(), 705, "Bom", 1, "logistic");
        clienteService.atualizarScore(ruim.getId(), 400, "Ruim", 0, "logistic");

        mockMvc.perform(comAuth(get("/clientes").param("faixa", "Bom")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.id=='" + bom.getId() + "')]").exists())
                .andExpect(jsonPath("$.content[?(@.id=='" + ruim.getId() + "')]").doesNotExist());
    }

    @Test
    void listarComFiltroPorSegmentoRetornaSoCorrespondentes() throws Exception {
        Cliente segmento0 = clienteService.criar(requestValido("81862797070"));
        Cliente segmento1 = clienteService.criar(requestValido("38583715070"));
        clienteService.atualizarScore(segmento0.getId(), 705, "Bom", 0, "logistic");
        clienteService.atualizarScore(segmento1.getId(), 400, "Ruim", 1, "logistic");

        mockMvc.perform(comAuth(get("/clientes").param("segmento", "0")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.id=='" + segmento0.getId() + "')]").exists())
                .andExpect(jsonPath("$.content[?(@.id=='" + segmento1.getId() + "')]").doesNotExist());
    }

    @Test
    void listarComOrdenacaoPorNomeRespeitaSort() throws Exception {
        clienteService.criar(new ClienteCreateRequest(
                "Zeca", "07958971070", "zeca@example.com", "11999999999",
                LocalDate.of(1985, 3, 10), requestValido("07958971070").dadosFinanceiros()));
        clienteService.criar(new ClienteCreateRequest(
                "Ana", "12283462040", "ana2@example.com", "11999999999",
                LocalDate.of(1985, 3, 10), requestValido("12283462040").dadosFinanceiros()));

        mockMvc.perform(comAuth(get("/clientes").param("sort", "nome,asc")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].nome", is("Ana")));
    }

    @Test
    void listarSemSortUsaNomeAscendentePorPadrao() throws Exception {
        clienteService.criar(new ClienteCreateRequest(
                "Zzz Ordem Padrao", "93817462069", "zzz-ordem@example.com", "11999999999",
                LocalDate.of(1985, 3, 10), requestValido("93817462069").dadosFinanceiros()));
        clienteService.criar(new ClienteCreateRequest(
                "Aaa Ordem Padrao", "28476093187", "aaa-ordem@example.com", "11999999999",
                LocalDate.of(1985, 3, 10), requestValido("28476093187").dadosFinanceiros()));

        String corpo = mockMvc.perform(comAuth(get("/clientes").param("size", "10000")))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        List<String> nomes = objectMapper.readTree(corpo).get("content").findValuesAsText("nome");
        assertThat(nomes.indexOf("Aaa Ordem Padrao"))
                .isLessThan(nomes.indexOf("Zzz Ordem Padrao"));
    }

    @Test
    void atualizarRetorna200ComNomeAtualizado() throws Exception {
        Cliente cliente = clienteService.criar(requestValido("94120795080"));
        ClienteUpdateRequest update = new ClienteUpdateRequest(
                "Nome Novo", "novo@example.com", "11977777777",
                LocalDate.of(1985, 3, 10), requestValido("94120795080").dadosFinanceiros());

        mockMvc.perform(comAuth(put("/clientes/{id}", cliente.getId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome", is("Nome Novo")));
    }

    @Test
    void inativarRetorna200ComAtivoFalse() throws Exception {
        Cliente cliente = clienteService.criar(requestValido("31504958063"));

        mockMvc.perform(comAuth(patch("/clientes/{id}/inativar", cliente.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo", is(false)));
    }

    @Test
    void ativarRetorna200ComAtivoTrue() throws Exception {
        Cliente cliente = clienteService.criar(requestValido("64189737046"));
        clienteService.inativar(cliente.getId());

        mockMvc.perform(comAuth(patch("/clientes/{id}/ativar", cliente.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo", is(true)));
    }

    @Test
    void resumoComTokenValidoRetorna200ComFormatoEsperado() throws Exception {
        mockMvc.perform(comAuth(get("/clientes/resumo")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalClientes").exists())
                .andExpect(jsonPath("$.distribuicaoPorFaixa").isArray())
                .andExpect(jsonPath("$.distribuicaoPorSegmento").isArray());
    }

    @Test
    void resumoSemTokenRetorna401() throws Exception {
        mockMvc.perform(get("/clientes/resumo"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.erro", is("nao_autenticado")));
    }

    @Test
    void resumoRefleteClienteRecemCriadoComScore() throws Exception {
        Cliente cliente = clienteService.criar(requestValido("87271948080"));
        clienteService.atualizarScore(cliente.getId(), 620, "Regular", 3, "logistic");

        mockMvc.perform(comAuth(get("/clientes/resumo")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.distribuicaoPorFaixa[?(@.faixa=='Regular')].quantidade").exists())
                .andExpect(jsonPath("$.distribuicaoPorSegmento[?(@.segmento==3)].quantidade").exists());
    }

    @Test
    void resumoComFiltroDeFaixaQueryParamRetorna200SoComAquelaFaixa() throws Exception {
        Cliente cliente = clienteService.criar(requestValido("64165984000"));
        clienteService.atualizarScore(cliente.getId(), 610, "Regular", 0, "logistic");

        mockMvc.perform(comAuth(get("/clientes/resumo").param("faixa", "Regular")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.distribuicaoPorFaixa[?(@.faixa=='Regular')].quantidade").exists())
                .andExpect(jsonPath("$.distribuicaoPorFaixa[?(@.faixa=='Bom')]").isEmpty());
    }

    @Test
    void resumoComSegmentoNaoNumericoRetorna400() throws Exception {
        mockMvc.perform(comAuth(get("/clientes/resumo").param("segmento", "abc")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro", is("parametro_invalido")));
    }

    @Test
    void resumoComFaixaInexistenteRetorna200Vazio() throws Exception {
        mockMvc.perform(comAuth(get("/clientes/resumo").param("faixa", "Faixa_Que_Nao_Existe")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalClientes", is(0)))
                .andExpect(jsonPath("$.distribuicaoPorFaixa").isEmpty());
    }

    @Test
    void resumoComFiltroDeMetricaRetornaSoClientesDoIntervalo() throws Exception {
        ClienteCreateRequest base = requestValido("74190624006");
        DadosFinanceirosRequest d = base.dadosFinanceiros();
        ClienteCreateRequest request = new ClienteCreateRequest(
                base.nome(), base.documento(), base.email(), base.telefone(), base.dataNascimento(),
                new DadosFinanceirosRequest(
                        new BigDecimal("96543.21"), d.numeroDependentes(), d.utilizacaoCreditoRotativo(),
                        d.razaoDividaRenda(), d.linhasCreditoAbertas(), d.emprestimosImobiliarios(),
                        d.atrasos30a59Dias(), d.atrasos60a89Dias(), d.atrasos90DiasOuMais()));
        clienteService.criar(request);

        mockMvc.perform(comAuth(get("/clientes/resumo"))
                        .param("metrica", "rendaMensal")
                        .param("min", "96543.21")
                        .param("max", "96543.21"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalClientes", is(1)));
    }

    @Test
    void distribuicaoPorMetricaComFiltroDeSegmentoRetorna200Filtrado() throws Exception {
        Cliente cliente = clienteService.criar(requestValido("35745387000"));
        clienteService.atualizarScore(cliente.getId(), 780, "Excelente", 1, "logistic");

        mockMvc.perform(comAuth(get("/clientes/distribuicao/idade").param("segmento", "1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metrica", is("idade")))
                .andExpect(jsonPath("$.faixas").isArray());
    }

    @Test
    void distribuicaoPorMetricaAceitaFiltroOriginadoEmOutraMetrica() throws Exception {
        mockMvc.perform(comAuth(get("/clientes/distribuicao/idade"))
                        .param("metrica", "rendaMensal")
                        .param("min", "5000")
                        .param("max", "5000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metrica", is("idade")))
                .andExpect(jsonPath("$.faixas").isArray());
    }

    @Test
    void distribuicaoPorMetricaComTokenValidoRetorna200() throws Exception {
        mockMvc.perform(comAuth(get("/clientes/distribuicao/idade")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metrica", is("idade")))
                .andExpect(jsonPath("$.faixas").isArray());
    }

    @Test
    void distribuicaoPorMetricaComMetricaInexistenteRetorna404() throws Exception {
        mockMvc.perform(comAuth(get("/clientes/distribuicao/campo_que_nao_existe")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.erro", is("metrica_desconhecida")));
    }

    @Test
    void distribuicaoPorMetricaSemTokenRetorna401() throws Exception {
        mockMvc.perform(get("/clientes/distribuicao/idade"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void buscarPorIdMostraScoreNuloAntesENuloDepoisDeAtualizarScore() throws Exception {
        Cliente cliente = clienteService.criar(requestValido("81520493606"));

        mockMvc.perform(comAuth(get("/clientes/{id}", cliente.getId())))
                .andExpect(jsonPath("$.score").doesNotExist());

        clienteService.atualizarScore(cliente.getId(), 705, "Bom", 1, "gradient_boosting");

        mockMvc.perform(comAuth(get("/clientes/{id}", cliente.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score", is(705)))
                .andExpect(jsonPath("$.faixa", is("Bom")))
                .andExpect(jsonPath("$.segmento", is(1)))
                .andExpect(jsonPath("$.modeloUsado", is("gradient_boosting")))
                .andExpect(jsonPath("$.scoreAtualizadoEm").exists());
    }

    @Test
    void recalcularScoresComTokenDeAnalistaRetorna403() throws Exception {
        mockMvc.perform(comAuth(post("/clientes/recalcular-scores")))
                .andExpect(status().isForbidden());
    }

    @Test
    void recalcularScoresSemTokenRetorna401() throws Exception {
        mockMvc.perform(post("/clientes/recalcular-scores"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void recalcularScoresComTokenDeAdminRetorna200EQuantidadeEnfileirada() throws Exception {
        clienteService.criar(requestValido("11455407699"));
        String tokenAdmin = jwtService.gerar(UUID.randomUUID(), Papel.ADMIN);

        mockMvc.perform(post("/clientes/recalcular-scores")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clientesEnfileirados", org.hamcrest.Matchers.greaterThanOrEqualTo(1)));
    }
}
