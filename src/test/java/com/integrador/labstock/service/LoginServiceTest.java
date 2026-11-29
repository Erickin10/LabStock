package com.integrador.labstock.service;

import com.integrador.labstock.dto.request.LoginRequest;
import com.integrador.labstock.dto.response.LoginResponse;
import com.integrador.labstock.entity.User;
import com.integrador.labstock.enums.Role;
import com.integrador.labstock.exception.BusinessException;
import com.integrador.labstock.infra.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

// Testes unitarios do LoginService (AuthenticationManager e JwtService mockados)
@ExtendWith(MockitoExtension.class)
class LoginServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private LoginService loginService;

    @Test
    void cenario1_loginComSucessoDevolveDadosETokenDoUsuario() {
        User user = new User();
        user.setId(1L);
        user.setName("Joao Silva");
        user.setEmail("joao@email.com");
        user.setRole(Role.STUDENT);
        when(authenticationManager.authenticate(any()))
                .thenReturn(new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));
        when(jwtService.gerarToken(user)).thenReturn("token-falso");

        LoginResponse response = loginService.login(new LoginRequest("joao@email.com", "123456"));

        assertEquals(1L, response.getId());
        assertEquals("Joao Silva", response.getName());
        assertEquals("STUDENT", response.getRole());
        assertEquals("token-falso", response.getToken());
    }

    @Test
    void cenario2_loginComCredenciaisInvalidasLancaMensagemPadrao() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("ruim"));

        // E-mail inexistente e senha errada geram a mesma mensagem (nao revela qual dos dois falhou)
        BusinessException erro = assertThrows(BusinessException.class,
                () -> loginService.login(new LoginRequest("joao@email.com", "errada")));

        assertEquals("Email ou senha inválidos", erro.getMessage());
    }
}
