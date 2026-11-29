package com.integrador.labstock.controller;

import com.integrador.labstock.entity.Item;
import com.integrador.labstock.entity.User;
import com.integrador.labstock.enums.Category;
import com.integrador.labstock.enums.Role;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.time.LocalDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Testa as REGRAS DE AUTORIZACAO (quem pode acessar o que).
//   401 = nao esta logado (sem token / token invalido)
//   403 = esta logado, mas o perfil (role) nao tem permissao
//   2xx = perfil correto
// Os primeiros testes usam o TOKEN de verdade (login real + filtro JWT);
// os demais usam usuarios "logados" pelos helpers da base, so para conferir a tabela de permissoes.
class AuthorizationTest extends IntegrationTestBase {

    private static final String ITEM_JSON = """
            {"name":"Resistor","category":"ELETRONICA","quantity":10,"minQuantity":2}
            """;

    private User lab;
    private User professor;
    private User aluno;

    // Nenhum usuario logado por padrao: cada teste escolhe quem e
    @Override
    protected Role perfilPadrao() {
        return null;
    }

    @BeforeEach
    void setup() {
        lab = salvarUsuario("Lab", "lab@email.com", Role.LAB);
        professor = salvarUsuario("Maria Professora", "maria@email.com", Role.TEACHER);
        aluno = salvarUsuario("Joao Aluno", "joao@email.com", Role.STUDENT);
    }

    // Faz o login de verdade em /auth/login e devolve o token JWT
    private String login(String email) throws Exception {
        String resposta = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"123456\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(resposta, "$.data.token");
    }

    // ===================== token de verdade (filtro JWT) =====================

    @Test
    void cenario1_semTokenRetorna401() throws Exception {
        mockMvc.perform(get("/items"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void cenario2_tokenValidoLiberaAcesso() throws Exception {
        mockMvc.perform(get("/items").header("Authorization", "Bearer " + login("joao@email.com")))
                .andExpect(status().isOk());
    }

    @Test
    void cenario3_tokenInventadoRetorna401() throws Exception {
        mockMvc.perform(get("/items").header("Authorization", "Bearer abc.def.ghi"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void cenario4_cabecalhoSemBearerRetorna401() throws Exception {
        mockMvc.perform(get("/items").header("Authorization", login("joao@email.com")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void cenario5_bearerVazioRetorna401() throws Exception {
        mockMvc.perform(get("/items").header("Authorization", "Bearer "))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void cenario6_tokenDeUsuarioExcluidoPassaARetornar401() throws Exception {
        String token = login("joao@email.com");

        aluno.setDeletedAt(LocalDateTime.now());
        userRepository.save(aluno);

        mockMvc.perform(get("/items").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void cenario7_tokenDeAlunoNaoCriaItem() throws Exception {
        mockMvc.perform(post("/items")
                        .header("Authorization", "Bearer " + login("joao@email.com"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ITEM_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    void cenario8_tokenDeLabCriaItem() throws Exception {
        mockMvc.perform(post("/items")
                        .header("Authorization", "Bearer " + login("lab@email.com"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ITEM_JSON))
                .andExpect(status().isCreated());
    }

    // ===================== rotas publicas =====================

    @Test
    void cenario9_documentacaoSwaggerEPublica() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk());
    }

    @Test
    void cenario10_corsLiberaOFrontEBloqueiaOutrasOrigens() throws Exception {
        mockMvc.perform(options("/items")
                        .header("Origin", "http://localhost:4200")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"));

        mockMvc.perform(options("/items")
                        .header("Origin", "http://site-malicioso.com")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
    }

    // ===================== itens: todos veem, so LAB altera =====================

    @Test
    void cenario11_itens() throws Exception {
        Item item = salvarItem("Motor", Category.ELETROMECANICA, 5, 1);

        autenticarComo(aluno);
        mockMvc.perform(get("/items")).andExpect(status().isOk());
        mockMvc.perform(post("/items").contentType(MediaType.APPLICATION_JSON).content(ITEM_JSON))
                .andExpect(status().isForbidden());

        autenticarComo(professor);
        mockMvc.perform(delete("/items/{id}", item.getId())).andExpect(status().isForbidden());

        autenticarComo(lab);
        mockMvc.perform(delete("/items/{id}", item.getId())).andExpect(status().isOk());
    }

    // ===================== projetos: todos veem, so TEACHER altera =====================

    @Test
    void cenario12_projetos() throws Exception {
        String projeto = "{\"name\":\"Robo Sumo\"}";

        autenticarComo(aluno);
        mockMvc.perform(get("/projects")).andExpect(status().isOk());
        mockMvc.perform(post("/projects").contentType(MediaType.APPLICATION_JSON).content(projeto))
                .andExpect(status().isForbidden());

        autenticarComo(lab);
        mockMvc.perform(post("/projects").contentType(MediaType.APPLICATION_JSON).content(projeto))
                .andExpect(status().isForbidden());

        autenticarComo(professor);
        mockMvc.perform(post("/projects").contentType(MediaType.APPLICATION_JSON).content(projeto))
                .andExpect(status().isCreated());
    }

    // ===================== emprestimos =====================

    @Test
    void cenario13_soAlunoSolicitaEmprestimo() throws Exception {
        Item item = salvarItem("Motor", Category.ELETROMECANICA, 5, 1);
        String pedido = """
                {"itemId":%d,"teacherId":%d,"studentId":%d,"quantity":1}
                """.formatted(item.getId(), professor.getId(), aluno.getId());

        autenticarComo(lab);
        mockMvc.perform(post("/lendings").contentType(MediaType.APPLICATION_JSON).content(pedido))
                .andExpect(status().isForbidden());

        autenticarComo(professor);
        mockMvc.perform(post("/lendings").contentType(MediaType.APPLICATION_JSON).content(pedido))
                .andExpect(status().isForbidden());

        autenticarComo(aluno);
        mockMvc.perform(post("/lendings").contentType(MediaType.APPLICATION_JSON).content(pedido))
                .andExpect(status().isCreated());
    }

    @Test
    void cenario14_alunoNaoConsegueSolicitarEmNomeDeOutro() throws Exception {
        User outroAluno = salvarUsuario("Pedro Aluno", "pedro@email.com", Role.STUDENT);
        Item item = salvarItem("Motor", Category.ELETROMECANICA, 5, 1);
        // O Joao tenta mandar o id do Pedro no corpo da requisicao
        String pedido = """
                {"itemId":%d,"teacherId":%d,"studentId":%d,"quantity":1}
                """.formatted(item.getId(), professor.getId(), outroAluno.getId());

        autenticarComo(aluno);
        mockMvc.perform(post("/lendings").contentType(MediaType.APPLICATION_JSON).content(pedido))
                .andExpect(status().isCreated())
                // o backend ignora o id do corpo e usa o de quem esta logado
                .andExpect(jsonPath("$.data.studentName").value("Joao Aluno"));
    }

    @Test
    void cenario15_soLabGerenciaEmprestimos() throws Exception {
        autenticarComo(aluno);
        mockMvc.perform(get("/lendings")).andExpect(status().isForbidden());
        mockMvc.perform(put("/lendings/{id}/approve", 1)).andExpect(status().isForbidden());

        autenticarComo(professor);
        mockMvc.perform(get("/lendings")).andExpect(status().isForbidden());

        autenticarComo(lab);
        mockMvc.perform(get("/lendings")).andExpect(status().isOk());
    }

    @Test
    void cenario16_meusEmprestimosSoParaAluno() throws Exception {
        autenticarComo(aluno);
        mockMvc.perform(get("/lendings/my")).andExpect(status().isOk());

        autenticarComo(lab);
        mockMvc.perform(get("/lendings/my")).andExpect(status().isForbidden());
    }

    // ===================== so LAB =====================

    @Test
    void cenario17_avariasEComprasSoParaLab() throws Exception {
        autenticarComo(aluno);
        mockMvc.perform(get("/damaged")).andExpect(status().isForbidden());
        mockMvc.perform(get("/purchases")).andExpect(status().isForbidden());

        autenticarComo(professor);
        mockMvc.perform(get("/damaged")).andExpect(status().isForbidden());
        mockMvc.perform(get("/purchases")).andExpect(status().isForbidden());

        autenticarComo(lab);
        mockMvc.perform(get("/damaged")).andExpect(status().isOk());
        mockMvc.perform(get("/purchases")).andExpect(status().isOk());
    }

    // ===================== usuarios =====================

    @Test
    void cenario18_listaDeUsuariosSoParaLab() throws Exception {
        autenticarComo(aluno);
        mockMvc.perform(get("/users")).andExpect(status().isForbidden());
        mockMvc.perform(put("/users/{id}/role", professor.getId())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"LAB\"}"))
                .andExpect(status().isForbidden());

        autenticarComo(lab);
        mockMvc.perform(get("/users")).andExpect(status().isOk());
    }

    @Test
    void cenario19_qualquerLogadoListaProfessores() throws Exception {
        autenticarComo(aluno);
        mockMvc.perform(get("/users/teachers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].name").value("Maria Professora"));
    }

    @Test
    void cenario20_soODonoEditaOProprioPerfil() throws Exception {
        String corpo = "{\"name\":\"Nome Novo\"}";

        // Joao tenta editar o perfil da Maria -> 403 com a mensagem padrao
        autenticarComo(aluno);
        mockMvc.perform(put("/users/{id}/profile", professor.getId())
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Acesso negado"));

        // ate o LAB so edita o proprio perfil
        autenticarComo(lab);
        mockMvc.perform(put("/users/{id}/profile", aluno.getId())
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isForbidden());

        // o dono consegue
        autenticarComo(aluno);
        mockMvc.perform(put("/users/{id}/profile", aluno.getId())
                        .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Nome Novo"));
    }

    @Test
    void cenario21_semLoginNaoEditaPerfil() throws Exception {
        mockMvc.perform(put("/users/{id}/profile", aluno.getId()).with(semLogin())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Nome Novo\"}"))
                .andExpect(status().isUnauthorized());
    }
}
