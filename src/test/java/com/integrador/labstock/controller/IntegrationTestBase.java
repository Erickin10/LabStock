package com.integrador.labstock.controller;

import com.integrador.labstock.entity.Item;
import com.integrador.labstock.entity.User;
import com.integrador.labstock.enums.Category;
import com.integrador.labstock.enums.Role;
import com.integrador.labstock.repository.ItemRepository;
import com.integrador.labstock.repository.UserRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.TestSecurityContextHolder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

// Base dos testes de integracao COM BANCO (H2 em memoria).
//
// @SpringBootTest        -> sobe a aplicacao inteira (controller + service + repository + banco)
// @AutoConfigureMockMvc  -> cria o MockMvc, que "simula" requisicoes HTTP sem abrir porta
// @ActiveProfiles("test")-> usa o application-test.properties (H2 em vez de PostgreSQL)
// @Transactional         -> cada teste roda numa transacao que e DESFEITA no final,
//                           entao um teste nunca atrapalha o outro (o banco volta ao vazio)
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
abstract class IntegrationTestBase {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected ItemRepository itemRepository;

    @Autowired
    protected PasswordEncoder passwordEncoder;

    // Perfil com que os testes da classe "fazem login" por padrao.
    // Cada classe de teste sobrescreve se precisar (ex.: ProjectControllerTest usa TEACHER).
    // Retornar null = ninguem logado (usado nas rotas publicas, como /auth/login).
    protected Role perfilPadrao() {
        return Role.LAB;
    }

    // Antes de cada teste, deixa um usuario do perfil padrao "logado" no contexto de seguranca.
    // O MockMvc enxerga esse contexto em toda requisicao, entao os testes nao precisam enviar token.
    // O usuario NAO e salvo no banco (id -1) para nao atrapalhar contagens e listagens.
    @BeforeEach
    void loginPadrao() {
        if (perfilPadrao() == null) {
            TestSecurityContextHolder.clearContext();
        } else {
            autenticarComo(perfilPadrao());
        }
    }

    @AfterEach
    void limparLogin() {
        TestSecurityContextHolder.clearContext();
    }

    // Troca o usuario logado pelo resto do teste: um usuario "de mentira" do perfil informado
    protected void autenticarComo(Role role) {
        User user = new User();
        user.setId(-1L);
        user.setName("Logado " + role);
        user.setEmail(role.name().toLowerCase() + "-logado@email.com");
        user.setRole(role);
        autenticarComo(user);
    }

    // Troca o usuario logado pelo resto do teste: um usuario especifico (ex.: um aluno salvo no banco)
    protected void autenticarComo(User user) {
        TestSecurityContextHolder.setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));
    }

    // Faz UMA requisicao como o usuario informado, sem mudar o login do resto do teste:
    // mockMvc.perform(post("/lendings").with(comoUsuario(aluno)))
    protected RequestPostProcessor comoUsuario(User user) {
        return SecurityMockMvcRequestPostProcessors.authentication(
                new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));
    }

    // Faz UMA requisicao sem ninguem logado (para testar o 401)
    protected RequestPostProcessor semLogin() {
        return SecurityMockMvcRequestPostProcessors.anonymous();
    }

    // Salva um usuario direto no banco (preparacao do cenario do teste)
    protected User salvarUsuario(String nome, String email, Role role) {
        User user = new User();
        user.setName(nome);
        user.setEmail(email);
        // a senha e guardada com hash BCrypt, igual ao sistema real (o login compara com o hash)
        user.setPassword(passwordEncoder.encode("123456"));
        user.setRole(role);
        return userRepository.save(user);
    }

    // Salva um item direto no banco (preparacao do cenario do teste)
    protected Item salvarItem(String nome, Category categoria, int quantidade, int minimo) {
        Item item = new Item();
        item.setName(nome);
        item.setCategory(categoria);
        item.setQuantity(quantidade);
        item.setMinQuantity(minimo);
        item.setIsInactive(false);
        return itemRepository.save(item);
    }

    // Le o campo data.id da resposta JSON de uma requisicao
    protected Long extrairId(MvcResult resultado) throws Exception {
        Number id = JsonPath.read(resultado.getResponse().getContentAsString(), "$.data.id");
        return id.longValue();
    }
}
