package com.integrador.labstock.entity;

import com.integrador.labstock.enums.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

// Implementa UserDetails: e o "formato de usuario" que o Spring Security entende.
// Os metodos getAuthorities, getUsername e isEnabled abaixo sao a ponte entre o nosso usuario e o Spring.
@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class User extends BaseEntity implements UserDetails {

    // @Column(nullable = false) = NOT NULL no banco
    @Column(nullable = false)
    private String name;

    // unique = true cria um indice UNIQUE no banco — nao permite emails repetidos
    @Column(nullable = false, unique = true)
    private String email;

    // Guardada como hash BCrypt, nunca em texto puro
    @Column(nullable = false)
    private String password;

    // @Enumerated(EnumType.STRING) salva o enum como texto no banco ("STUDENT", "TEACHER", "LAB")
    // Sem isso, o JPA salvaria como numero (0, 1, 2) — o que e confuso de ler no banco
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role = Role.STUDENT;

    // A role vira a "authority" do Spring, sem prefixo: por isso as regras usam hasAuthority("LAB")
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority(role.name()));
    }

    // O login do sistema e o e-mail
    @Override
    public String getUsername() {
        return email;
    }

    // Usuario excluido (soft delete) nao consegue mais entrar
    @Override
    public boolean isEnabled() {
        return getDeletedAt() == null;
    }
}
