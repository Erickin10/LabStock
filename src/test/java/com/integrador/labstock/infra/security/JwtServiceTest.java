package com.integrador.labstock.infra.security;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.integrador.labstock.entity.User;
import com.integrador.labstock.enums.Role;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

// Testes unitarios do JwtService (sem Spring, so a classe)
class JwtServiceTest {

    private final JwtService jwtService = new JwtService("segredo-de-teste", "labstock");

    private User usuario() {
        User user = new User();
        user.setId(7L);
        user.setEmail("lab@email.com");
        user.setRole(Role.LAB);
        return user;
    }

    @Test
    void cenario1_tokenGeradoEValidoEDevolveOEmail() {
        String token = jwtService.gerarToken(usuario());

        assertEquals("lab@email.com", jwtService.validarToken(token));
    }

    @Test
    void cenario2_tokenCarregaIdERole() {
        String token = jwtService.gerarToken(usuario());

        var decodificado = JWT.decode(token);
        assertEquals(7L, decodificado.getClaim("id").asLong());
        assertEquals("LAB", decodificado.getClaim("role").asString());
    }

    @Test
    void cenario3_tokenInventadoEInvalido() {
        assertNull(jwtService.validarToken("abc.def.ghi"));
    }

    @Test
    void cenario4_tokenAssinadoComOutraChaveEInvalido() {
        String tokenFalso = new JwtService("outro-segredo", "labstock").gerarToken(usuario());

        assertNull(jwtService.validarToken(tokenFalso));
    }

    @Test
    void cenario5_tokenExpiradoEInvalido() {
        String expirado = JWT.create()
                .withIssuer("labstock")
                .withSubject("lab@email.com")
                .withExpiresAt(Date.from(Instant.now().minusSeconds(60)))
                .sign(Algorithm.HMAC256("segredo-de-teste"));

        assertNull(jwtService.validarToken(expirado));
    }

    @Test
    void cenario6_tokenDeOutroEmissorEInvalido() {
        String outroEmissor = JWT.create()
                .withIssuer("outro-sistema")
                .withSubject("lab@email.com")
                .sign(Algorithm.HMAC256("segredo-de-teste"));

        assertNull(jwtService.validarToken(outroEmissor));
    }
}
