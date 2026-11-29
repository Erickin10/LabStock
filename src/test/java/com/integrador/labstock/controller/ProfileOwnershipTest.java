package com.integrador.labstock.controller;

import com.integrador.labstock.entity.User;
import com.integrador.labstock.enums.Role;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Testa a regra "cada um edita só o PRÓPRIO perfil (o LAB edita qualquer um)".
// O @WithMockUser de cada teste sobrescreve o da classe base; o "username" do usuário simulado
// é o email, que é o mesmo valor que o JWT guarda em "subject" no sistema real.
class ProfileOwnershipTest extends IntegrationTestBase {

    private static final String CORPO = """
            {"name":"Nome Novo"}
            """;

    @Test
    @WithMockUser(username = "joao@email.com", roles = "STUDENT")
    void aluno_editaOProprioPerfil() throws Exception {
        User joao = salvarUsuario("Joao", "joao@email.com", Role.STUDENT);

        mockMvc.perform(put("/users/{id}/profile", joao.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CORPO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Nome Novo"));
    }

    @Test
    @WithMockUser(username = "joao@email.com", roles = "STUDENT")
    void aluno_naoEditaPerfilDeOutroUsuario() throws Exception {
        salvarUsuario("Joao", "joao@email.com", Role.STUDENT);
        User maria = salvarUsuario("Maria", "maria@email.com", Role.TEACHER);

        mockMvc.perform(put("/users/{id}/profile", maria.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CORPO))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @WithMockUser(username = "lab@email.com", roles = "LAB")
    void lab_editaPerfilDeQualquerUsuario() throws Exception {
        User joao = salvarUsuario("Joao", "joao@email.com", Role.STUDENT);

        mockMvc.perform(put("/users/{id}/profile", joao.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CORPO))
                .andExpect(status().isOk());
    }
}
