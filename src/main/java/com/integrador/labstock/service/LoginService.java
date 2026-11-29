package com.integrador.labstock.service;

import com.integrador.labstock.dto.request.LoginRequest;
import com.integrador.labstock.dto.response.LoginResponse;
import com.integrador.labstock.entity.User;
import com.integrador.labstock.exception.BusinessException;
import com.integrador.labstock.infra.security.JwtService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;

@Service
public class LoginService {

    private static final Logger logger = LoggerFactory.getLogger(LoginService.class);

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public LoginService(AuthenticationManager authenticationManager, JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    public LoginResponse login(LoginRequest request) {
        try {
            // O Spring busca o usuario pelo e-mail e compara a senha digitada com o hash BCrypt
            var autenticacao = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword()));
            User usuario = (User) autenticacao.getPrincipal();

            LoginResponse response = new LoginResponse();
            response.setId(usuario.getId());
            response.setName(usuario.getName());
            response.setEmail(usuario.getEmail());
            response.setRole(usuario.getRole().name());
            response.setToken(jwtService.gerarToken(usuario));
            return response;
        } catch (AuthenticationException e) {
            // Mesma mensagem para e-mail inexistente e senha errada (nao revela qual dos dois falhou)
            logger.warn("Login recusado para email={}", request.getEmail());
            throw new BusinessException("Email ou senha inválidos");
        }
    }
}
