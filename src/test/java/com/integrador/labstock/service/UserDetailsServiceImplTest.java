package com.integrador.labstock.service;

import com.integrador.labstock.entity.User;
import com.integrador.labstock.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

// Testes unitarios do UserDetailsServiceImpl (repository mockado)
@ExtendWith(MockitoExtension.class)
class UserDetailsServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserDetailsServiceImpl userDetailsService;

    @Test
    void cenario1_carregaUsuarioPeloEmail() {
        User user = new User();
        when(userRepository.findByEmailAndDeletedAtIsNull("joao@email.com")).thenReturn(Optional.of(user));

        assertSame(user, userDetailsService.loadUserByUsername("joao@email.com"));
    }

    @Test
    void cenario2_emailInexistenteLancaUsernameNotFound() {
        when(userRepository.findByEmailAndDeletedAtIsNull("x@email.com")).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class,
                () -> userDetailsService.loadUserByUsername("x@email.com"));
    }
}
