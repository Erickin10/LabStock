package com.integrador.labstock.infra.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final SecurityFilter securityFilter;
    private final String allowedOrigins;

    public SecurityConfig(
            SecurityFilter securityFilter,
            @Value("${api.security.cors.allowed-origins}") String allowedOrigins) {
        this.securityFilter = securityFilter;
        this.allowedOrigins = allowedOrigins;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                // CSRF desligado: a API e stateless, usa token no header (nao cookie de sessao)
                .csrf(csrf -> csrf.disable())
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Dois erros diferentes, e o front precisa saber qual e qual:
                //   401 = nao esta autenticado (sem token, token invalido ou expirado)
                //   403 = esta logado, mas a role dele nao tem permissao para esta rota
                .exceptionHandling(erro -> erro
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                // ATENCAO: o Spring usa a PRIMEIRA regra que combinar. As especificas vem antes das gerais.
                .authorizeHttpRequests(authorize -> authorize

                        // ---- Publicas (sem token) ----
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/auth/login", "/auth/register").permitAll()
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        // Ao responder 403, o servidor chama internamente /error (sem o token).
                        // Se /error exigisse login, o 403 viraria 401.
                        .requestMatchers("/error").permitAll()

                        // ---- Itens: todos veem, so LAB altera ----
                        .requestMatchers(HttpMethod.GET, "/items/**").authenticated()
                        .requestMatchers("/items/**").hasAuthority("LAB")

                        // ---- Projetos: todos veem, so TEACHER altera (inclui vincular itens) ----
                        .requestMatchers(HttpMethod.GET, "/projects/**").authenticated()
                        .requestMatchers("/projects/**").hasAuthority("TEACHER")

                        // ---- Emprestimos: aluno solicita e ve os seus; LAB gerencia ----
                        .requestMatchers(HttpMethod.POST, "/lendings").hasAuthority("STUDENT")
                        .requestMatchers(HttpMethod.GET, "/lendings/my").hasAuthority("STUDENT")
                        .requestMatchers("/lendings/**").hasAuthority("LAB")

                        // ---- So LAB ----
                        .requestMatchers("/damaged/**").hasAuthority("LAB")
                        .requestMatchers("/purchases/**").hasAuthority("LAB")

                        // ---- Usuarios: qualquer logado lista professores e edita o proprio perfil; o resto e LAB ----
                        .requestMatchers(HttpMethod.GET, "/users/teachers").authenticated()
                        .requestMatchers(HttpMethod.PUT, "/users/*/profile").authenticated()
                        .requestMatchers("/users/**").hasAuthority("LAB")

                        // ---- Qualquer outra rota exige estar logado ----
                        .anyRequest().authenticated()
                )
                .addFilterBefore(securityFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    // CORS: quais enderecos de front podem chamar a API
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .toList());
        configuration.setAllowedMethods(List.of(
                HttpMethod.GET.name(),
                HttpMethod.POST.name(),
                HttpMethod.PUT.name(),
                HttpMethod.PATCH.name(),
                HttpMethod.DELETE.name(),
                HttpMethod.OPTIONS.name()
        ));
        // Authorization precisa estar aqui, senao o navegador bloqueia o envio do token
        configuration.setAllowedHeaders(List.of(
                HttpHeaders.AUTHORIZATION,
                HttpHeaders.CONTENT_TYPE,
                HttpHeaders.ACCEPT
        ));
        configuration.setAllowCredentials(false);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    // Codifica a senha (BCrypt) ao salvar e compara a senha digitada no login
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
