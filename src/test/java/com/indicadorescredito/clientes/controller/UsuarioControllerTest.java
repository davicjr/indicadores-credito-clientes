package com.indicadorescredito.clientes.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.indicadorescredito.clientes.IntegrationTestBase;
import com.indicadorescredito.clientes.dto.TrocarSenhaRequest;
import com.indicadorescredito.clientes.dto.UsuarioCreateRequest;
import com.indicadorescredito.clientes.dto.UsuarioUpdateRequest;
import com.indicadorescredito.clientes.model.Papel;
import com.indicadorescredito.clientes.model.Usuario;
import com.indicadorescredito.clientes.repository.UsuarioRepository;
import com.indicadorescredito.clientes.security.JwtService;
import com.indicadorescredito.clientes.service.AuthService;
import com.indicadorescredito.clientes.service.UsuarioService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
class UsuarioControllerTest extends IntegrationTestBase {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private AuthService authService;

    @Autowired
    private UsuarioRepository usuarioRepository;

    /** DB é compartilhado pela suíte inteira (container singleton) e o BootstrapAdminRunner já
     * semeou um admin — testes de "último admin" precisam neutralizar qualquer outro admin ativo
     * pra garantir o cenário exato de "sobra só este". */
    private void inativarTodosOsAdminsAtivosExceto(UUID idParaManter) {
        usuarioRepository.findAll().stream()
                .filter(u -> u.getPapel() == Papel.ADMIN && u.isAtivo() && !u.getId().equals(idParaManter))
                .forEach(u -> usuarioService.inativar(u.getId()));
    }

    @Test
    void criarComTokenDeAdminRetorna201() throws Exception {
        String tokenAdmin = jwtService.gerar(UUID.randomUUID(), Papel.ADMIN);

        mockMvc.perform(post("/usuarios")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UsuarioCreateRequest("novo1", "senhaSegura123", Papel.ANALISTA))))
                .andExpect(status().isCreated());
    }

    @Test
    void criarComTokenDeAnalistaRetorna403() throws Exception {
        String tokenAnalista = jwtService.gerar(UUID.randomUUID(), Papel.ANALISTA);

        mockMvc.perform(post("/usuarios")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenAnalista)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UsuarioCreateRequest("novo2", "senhaSegura123", Papel.ANALISTA))))
                .andExpect(status().isForbidden());
    }

    @Test
    void criarSemTokenRetorna401() throws Exception {
        mockMvc.perform(post("/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UsuarioCreateRequest("novo3", "senhaSegura123", Papel.ANALISTA))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void criarComUsuarioDuplicadoRetorna409() throws Exception {
        usuarioService.criar("duplicado", "senhaSegura123", Papel.ANALISTA);
        String tokenAdmin = jwtService.gerar(UUID.randomUUID(), Papel.ADMIN);

        mockMvc.perform(post("/usuarios")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UsuarioCreateRequest("duplicado", "outraSenha123", Papel.ADMIN))))
                .andExpect(status().isConflict());
    }

    @Test
    void meComTokenValidoRetornaOProprioUsuario() throws Exception {
        Usuario usuario = usuarioService.criar("perfil", "senhaSegura123", Papel.ANALISTA);
        String token = jwtService.gerar(usuario.getId(), Papel.ANALISTA);

        mockMvc.perform(get("/usuarios/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario").value("perfil"))
                .andExpect(jsonPath("$.papel").value("ANALISTA"));
    }

    @Test
    void meSemTokenRetorna401() throws Exception {
        mockMvc.perform(get("/usuarios/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void trocarSenhaComSenhaAtualCorretaRetorna200EPermiteLoginComANova() throws Exception {
        Usuario usuario = usuarioService.criar("trocasenha", "senhaAntiga123", Papel.ANALISTA);
        String token = jwtService.gerar(usuario.getId(), Papel.ANALISTA);

        mockMvc.perform(put("/usuarios/me/senha")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new TrocarSenhaRequest("senhaAntiga123", "senhaNova456"))))
                .andExpect(status().isOk());

        String novoToken = authService.login("trocasenha", "senhaNova456");
        org.assertj.core.api.Assertions.assertThat(novoToken).isNotBlank();
    }

    @Test
    void trocarSenhaComSenhaAtualErradaRetorna401() throws Exception {
        Usuario usuario = usuarioService.criar("senhaerrada", "senhaCorreta123", Papel.ANALISTA);
        String token = jwtService.gerar(usuario.getId(), Papel.ANALISTA);

        mockMvc.perform(put("/usuarios/me/senha")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new TrocarSenhaRequest("senhaErrada000", "senhaNova456"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void trocarSenhaComNovaSenhaCurtaRetorna422() throws Exception {
        Usuario usuario = usuarioService.criar("senhacurta", "senhaCorreta123", Papel.ANALISTA);
        String token = jwtService.gerar(usuario.getId(), Papel.ANALISTA);

        mockMvc.perform(put("/usuarios/me/senha")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new TrocarSenhaRequest("senhaCorreta123", "curta"))))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void listarComTokenDeAdminRetorna200() throws Exception {
        usuarioService.criar("listagem1", "senhaSegura123", Papel.ANALISTA);
        String tokenAdmin = jwtService.gerar(UUID.randomUUID(), Papel.ADMIN);

        mockMvc.perform(get("/usuarios").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void listarSemSortUsaUsuarioAscendentePorPadrao() throws Exception {
        usuarioService.criar("zzz-ordem-padrao", "senhaSegura123", Papel.ANALISTA);
        usuarioService.criar("aaa-ordem-padrao", "senhaSegura123", Papel.ANALISTA);
        String tokenAdmin = jwtService.gerar(UUID.randomUUID(), Papel.ADMIN);

        String corpo = mockMvc.perform(get("/usuarios")
                        .param("size", "10000")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        List<String> usuarios = objectMapper.readTree(corpo).get("content").findValuesAsText("usuario");
        assertThat(usuarios.indexOf("aaa-ordem-padrao"))
                .isLessThan(usuarios.indexOf("zzz-ordem-padrao"));
    }

    @Test
    void listarComTokenDeAnalistaRetorna403() throws Exception {
        String tokenAnalista = jwtService.gerar(UUID.randomUUID(), Papel.ANALISTA);

        mockMvc.perform(get("/usuarios").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenAnalista))
                .andExpect(status().isForbidden());
    }

    @Test
    void inativarComTokenDeAdminRetorna200ComAtivoFalse() throws Exception {
        Usuario usuario = usuarioService.criar("inativar", "senhaSegura123", Papel.ANALISTA);
        String tokenAdmin = jwtService.gerar(UUID.randomUUID(), Papel.ADMIN);

        mockMvc.perform(patch("/usuarios/{id}/inativar", usuario.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(false));
    }

    @Test
    void inativarComTokenDeAnalistaRetorna403() throws Exception {
        Usuario usuario = usuarioService.criar("inativar2", "senhaSegura123", Papel.ANALISTA);
        String tokenAnalista = jwtService.gerar(UUID.randomUUID(), Papel.ANALISTA);

        mockMvc.perform(patch("/usuarios/{id}/inativar", usuario.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenAnalista))
                .andExpect(status().isForbidden());
    }

    @Test
    void buscarPorIdComTokenDeAdminRetorna200() throws Exception {
        Usuario usuario = usuarioService.criar("buscarid1", "senhaSegura123", Papel.ANALISTA);
        String tokenAdmin = jwtService.gerar(UUID.randomUUID(), Papel.ADMIN);

        mockMvc.perform(get("/usuarios/{id}", usuario.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario").value("buscarid1"));
    }

    @Test
    void buscarPorIdComTokenDeAnalistaRetorna403() throws Exception {
        Usuario usuario = usuarioService.criar("buscarid2", "senhaSegura123", Papel.ANALISTA);
        String tokenAnalista = jwtService.gerar(UUID.randomUUID(), Papel.ANALISTA);

        mockMvc.perform(get("/usuarios/{id}", usuario.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenAnalista))
                .andExpect(status().isForbidden());
    }

    @Test
    void buscarPorIdComIdInexistenteRetorna404() throws Exception {
        String tokenAdmin = jwtService.gerar(UUID.randomUUID(), Papel.ADMIN);

        mockMvc.perform(get("/usuarios/{id}", UUID.randomUUID())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenAdmin))
                .andExpect(status().isNotFound());
    }

    @Test
    void atualizarComTokenDeAdminRetorna200ComOsNovosDados() throws Exception {
        Usuario usuario = usuarioService.criar("atualizar1", "senhaSegura123", Papel.ANALISTA);
        String tokenAdmin = jwtService.gerar(UUID.randomUUID(), Papel.ADMIN);

        mockMvc.perform(put("/usuarios/{id}", usuario.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UsuarioUpdateRequest("atualizado1", Papel.ADMIN))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario").value("atualizado1"))
                .andExpect(jsonPath("$.papel").value("ADMIN"));
    }

    @Test
    void atualizarComTokenDeAnalistaRetorna403() throws Exception {
        Usuario usuario = usuarioService.criar("atualizar2", "senhaSegura123", Papel.ANALISTA);
        String tokenAnalista = jwtService.gerar(UUID.randomUUID(), Papel.ANALISTA);

        mockMvc.perform(put("/usuarios/{id}", usuario.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenAnalista)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UsuarioUpdateRequest("qualquer", Papel.ANALISTA))))
                .andExpect(status().isForbidden());
    }

    @Test
    void atualizarComIdInexistenteRetorna404() throws Exception {
        String tokenAdmin = jwtService.gerar(UUID.randomUUID(), Papel.ADMIN);

        mockMvc.perform(put("/usuarios/{id}", UUID.randomUUID())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UsuarioUpdateRequest("qualquer", Papel.ANALISTA))))
                .andExpect(status().isNotFound());
    }

    @Test
    void atualizarComUsuarioJaCadastradoRetorna409() throws Exception {
        usuarioService.criar("jaexiste", "senhaSegura123", Papel.ANALISTA);
        Usuario usuario = usuarioService.criar("atualizar3", "senhaSegura123", Papel.ANALISTA);
        String tokenAdmin = jwtService.gerar(UUID.randomUUID(), Papel.ADMIN);

        mockMvc.perform(put("/usuarios/{id}", usuario.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UsuarioUpdateRequest("jaexiste", Papel.ANALISTA))))
                .andExpect(status().isConflict());
    }

    @Test
    void atualizarComMesmoUsuarioDoProprioUsuarioNaoConflita() throws Exception {
        Usuario usuario = usuarioService.criar("mesmousuario", "senhaSegura123", Papel.ANALISTA);
        String tokenAdmin = jwtService.gerar(UUID.randomUUID(), Papel.ADMIN);

        mockMvc.perform(put("/usuarios/{id}", usuario.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UsuarioUpdateRequest("mesmousuario", Papel.ADMIN))))
                .andExpect(status().isOk());
    }

    @Test
    void atualizarRebaixandoOUnicoAdminAtivoRetorna409() throws Exception {
        Usuario unicoAdmin = usuarioService.criar("unicoadmin1", "senhaSegura123", Papel.ADMIN);
        inativarTodosOsAdminsAtivosExceto(unicoAdmin.getId());
        String tokenAdmin = jwtService.gerar(UUID.randomUUID(), Papel.ADMIN);

        mockMvc.perform(put("/usuarios/{id}", unicoAdmin.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UsuarioUpdateRequest("unicoadmin1", Papel.ANALISTA))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.erro").value("ultimo_admin"));
    }

    @Test
    void atualizarRebaixandoAdminQuandoHaOutroAdminAtivoRetorna200() throws Exception {
        Usuario admin1 = usuarioService.criar("doisadmins1", "senhaSegura123", Papel.ADMIN);
        inativarTodosOsAdminsAtivosExceto(admin1.getId());
        Usuario admin2 = usuarioService.criar("doisadmins2", "senhaSegura123", Papel.ADMIN);
        String tokenAdmin = jwtService.gerar(UUID.randomUUID(), Papel.ADMIN);

        mockMvc.perform(put("/usuarios/{id}", admin2.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UsuarioUpdateRequest("doisadmins2", Papel.ANALISTA))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.papel").value("ANALISTA"));
    }

    @Test
    void excluirComTokenDeAdminRetorna204() throws Exception {
        Usuario usuario = usuarioService.criar("excluir1", "senhaSegura123", Papel.ANALISTA);
        String tokenAdmin = jwtService.gerar(UUID.randomUUID(), Papel.ADMIN);

        mockMvc.perform(delete("/usuarios/{id}", usuario.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenAdmin))
                .andExpect(status().isNoContent());

        org.assertj.core.api.Assertions.assertThat(usuarioRepository.findById(usuario.getId())).isEmpty();
    }

    @Test
    void excluirComTokenDeAnalistaRetorna403() throws Exception {
        Usuario usuario = usuarioService.criar("excluir2", "senhaSegura123", Papel.ANALISTA);
        String tokenAnalista = jwtService.gerar(UUID.randomUUID(), Papel.ANALISTA);

        mockMvc.perform(delete("/usuarios/{id}", usuario.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenAnalista))
                .andExpect(status().isForbidden());
    }

    @Test
    void excluirComIdInexistenteRetorna404() throws Exception {
        String tokenAdmin = jwtService.gerar(UUID.randomUUID(), Papel.ADMIN);

        mockMvc.perform(delete("/usuarios/{id}", UUID.randomUUID())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenAdmin))
                .andExpect(status().isNotFound());
    }

    @Test
    void excluirAPropriaContaRetorna409() throws Exception {
        Usuario usuario = usuarioService.criar("autoexclusao", "senhaSegura123", Papel.ADMIN);
        String token = jwtService.gerar(usuario.getId(), Papel.ADMIN);

        mockMvc.perform(delete("/usuarios/{id}", usuario.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.erro").value("auto_exclusao"));
    }

    @Test
    void excluirOUnicoAdminAtivoRetorna409() throws Exception {
        Usuario unicoAdmin = usuarioService.criar("unicoadmin2", "senhaSegura123", Papel.ADMIN);
        inativarTodosOsAdminsAtivosExceto(unicoAdmin.getId());
        String tokenAdmin = jwtService.gerar(UUID.randomUUID(), Papel.ADMIN);

        mockMvc.perform(delete("/usuarios/{id}", unicoAdmin.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenAdmin))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.erro").value("ultimo_admin"));
    }

    @Test
    void excluirAnalistaComAdminAtivoDeSobraRetorna204() throws Exception {
        Usuario admin = usuarioService.criar("adminDeSobra", "senhaSegura123", Papel.ADMIN);
        inativarTodosOsAdminsAtivosExceto(admin.getId());
        Usuario analista = usuarioService.criar("analistaParaExcluir", "senhaSegura123", Papel.ANALISTA);
        String tokenAdmin = jwtService.gerar(UUID.randomUUID(), Papel.ADMIN);

        mockMvc.perform(delete("/usuarios/{id}", analista.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenAdmin))
                .andExpect(status().isNoContent());
    }
}
