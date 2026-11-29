package com.integrador.labstock.auth;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Login {

	// "username" é o EMAIL do usuário (a tabela users não tem coluna username)
	private String username;
	private String password;

}
