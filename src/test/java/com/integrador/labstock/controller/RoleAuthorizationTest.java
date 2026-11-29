package com.integrador.labstock.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Testa as regras de acesso por role (SecurityConfig).
// A autorização acontece ANTES do controller, então o corpo da requisição não importa nos casos 401/403.
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RoleAuthorizationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void semToken_retorna401() throws Exception {
        mockMvc.perform(get("/items")).andExpect(status().isUnauthorized());
    }

    @Test
    void rotaPublicaDeCadastro_naoExigeToken() throws Exception {
        // corpo vazio: a validação responde 400, mas não 401/403 (a rota é pública)
        mockMvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void aluno_naoPodeCriarItem() throws Exception {
        mockMvc.perform(post("/items").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void aluno_naoPodeListarUsuarios() throws Exception {
        mockMvc.perform(get("/users")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "TEACHER")
    void professor_naoPodeSolicitarEmprestimo() throws Exception {
        mockMvc.perform(post("/lendings").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "LAB")
    void lab_naoPodeCriarProjeto() throws Exception {
        mockMvc.perform(post("/projects").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "LAB")
    void lab_podeListarUsuarios() throws Exception {
        mockMvc.perform(get("/users")).andExpect(status().isOk());
    }
}
