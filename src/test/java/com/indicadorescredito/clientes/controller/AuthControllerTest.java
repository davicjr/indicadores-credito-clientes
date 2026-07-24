package com.indicadorescredito.clientes.controller;

import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.indicadorescredito.clientes.IntegrationTestBase;
import com.indicadorescredito.clientes.dto.LoginRequest;
import com.indicadorescredito.clientes.model.Papel;
import com.indicadorescredito.clientes.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
class AuthControllerTest extends IntegrationTestBase {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UsuarioService usuarioService;

    @Test
    void loginComCredenciaisValidasRetornaToken() throws Exception {
        usuarioService.criar("analista1", "senhaSegura123", Papel.ANALISTA);

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest("analista1", "senhaSegura123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", not(is(""))));
    }

    @Test
    void loginComSenhaErradaRetorna401ComMensagemGenerica() throws Exception {
        usuarioService.criar("analista2", "senhaSegura123", Papel.ANALISTA);

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest("analista2", "senhaErrada"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.erro", is("credenciais_invalidas")))
                .andExpect(jsonPath("$.mensagem", is("usuário ou senha inválidos")));
    }

    @Test
    void loginComUsuarioInexistenteRetorna401ComMesmaMensagemGenerica() throws Exception {
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest("nao-existe", "qualquerSenha"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensagem", is("usuário ou senha inválidos")));
    }
}
