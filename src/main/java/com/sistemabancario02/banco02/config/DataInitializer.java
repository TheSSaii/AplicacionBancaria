package com.sistemabancario02.banco02.config;

import com.sistemabancario02.banco02.entity.Administrador;
import com.sistemabancario02.banco02.repository.AdministradorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class DataInitializer {

    private final AdministradorRepository administradorRepository;

    @Bean
    public CommandLineRunner initDatabase() {
        return args -> {
            if (administradorRepository.count() == 0) {
                Administrador defaultAdmin = Administrador.builder()
                        .username("admin")
                        .password("admin123")
                        .nombre("Administrador Principal")
                        .build();
                administradorRepository.save(defaultAdmin);
            }
        };
    }
}
