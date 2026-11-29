package com.integrador.labstock.auth;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.integrador.labstock.config.JwtServiceGenerator;
import com.integrador.labstock.entity.User;
import com.integrador.labstock.exception.BusinessException;
import com.integrador.labstock.repository.UserRepository;

@Service
public class LoginService {

	@Autowired
	private UserRepository userRepository;
	@Autowired
	private JwtServiceGenerator jwtService;

	// Em "username" o cliente manda o EMAIL do usuário (a tabela users não tem coluna username)
	public String logar(Login login) {
		return this.gerarToken(login);
	}

	public String gerarToken(Login login) {
		User user = userRepository.findByEmailAndDeletedAtIsNull(login.getUsername())
				.orElseThrow(() -> new BusinessException("Email ou senha inválidos"));

		// Mesma comparação que o UserService.login já usa (senha salva sem hash)
		if (!user.getPassword().equals(login.getPassword())) {
			throw new BusinessException("Email ou senha inválidos");
		}

		return jwtService.generateToken(user);
	}

}
