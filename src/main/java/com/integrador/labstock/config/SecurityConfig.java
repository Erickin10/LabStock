package com.integrador.labstock.config;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Autowired
    private JwtAuthenticationFilter jwtAuthFilter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // API REST com token: não usa formulário nem sessão, então não precisa de CSRF
                .csrf(csrf -> csrf.disable())

                // CORS usando a configuração definida abaixo
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))

                // Sem sessão: cada requisição se identifica pelo token JWT
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                // Permissões por rota e por role (a regra mais específica vem primeiro)
                .authorizeHttpRequests(auth -> auth

                        // ---------- Públicas (sem token) ----------
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/api/login", "/auth/**").permitAll()
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()

                        // ---------- Itens: todos veem, só o LAB altera ----------
                        .requestMatchers(HttpMethod.GET, "/items", "/items/**").authenticated()
                        .requestMatchers("/items", "/items/**").hasRole("LAB")

                        // ---------- Projetos: todos veem, só o TEACHER altera ----------
                        .requestMatchers(HttpMethod.GET, "/projects", "/projects/**").authenticated()
                        .requestMatchers("/projects", "/projects/**").hasRole("TEACHER")

                        // ---------- Empréstimos ----------
                        .requestMatchers(HttpMethod.GET, "/lendings/my").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.POST, "/lendings").hasRole("STUDENT")
                        .requestMatchers("/lendings", "/lendings/**").hasRole("LAB")

                        // ---------- Só o LAB ----------
                        .requestMatchers("/damaged", "/damaged/**").hasRole("LAB")
                        .requestMatchers("/purchases", "/purchases/**").hasRole("LAB")

                        // ---------- Usuários ----------
                        // Qualquer logado edita o próprio perfil e consulta um usuário
                        .requestMatchers(HttpMethod.PUT, "/users/*/profile").authenticated()
                        .requestMatchers(HttpMethod.GET, "/users/*").authenticated()
                        // Listar, mudar role e remover: só o LAB
                        .requestMatchers("/users", "/users/**").hasRole("LAB")

                        // ---------- Demais rotas (ex.: /countries): basta estar logado ----------
                        .anyRequest().authenticated()
                )

                // Sem token ou token inválido -> 401 (o front manda para o login).
                // Logado sem a role certa -> 403 (padrão do Spring).
                .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))

                // O filtro lê o token do header "Authorization: Bearer ..." antes das regras acima
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    // CORS — permite que o Angular (porta 4200) acesse o backend (porta 8080)
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of("http://localhost:4200"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
