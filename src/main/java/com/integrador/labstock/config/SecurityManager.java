package com.integrador.labstock.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import com.integrador.labstock.repository.UserRepository;

@Configuration
public class SecurityManager {

	@Autowired
	private UserRepository userRepository;

	// Usado pelo JwtAuthenticationFilter para carregar o usuário a partir do email do token
	@Bean
	public UserDetailsService userDetailsService() {
		return email -> userRepository.findByEmailAndDeletedAtIsNull(email)
				.map(u -> org.springframework.security.core.userdetails.User
						.withUsername(u.getEmail())
						.password(u.getPassword())
						.authorities("ROLE_" + u.getRole().name())
						.build())
				.orElseThrow(() -> new UsernameNotFoundException("Usuário não encontrado"));
	}

}
