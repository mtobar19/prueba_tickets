package com.soporte.tickets.config;

import com.soporte.tickets.entity.Rol;
import com.soporte.tickets.entity.Usuario;
import com.soporte.tickets.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    // Inyección del repositorio y del codificador de contraseñas
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    // Método que se ejecuta al iniciar la aplicación para poblar datos iniciales
    @Override
    public void run(String... args) {
        if (usuarioRepository.count() == 0) {
            log.info("Usuarios iniciales de prueba...");
            
            // Creación de usuarios con diferentes roles (contraseñas encriptadas)
            Usuario admin = Usuario.builder()
                    .nombre("Administrador Principal")
                    .email("admin@empresa.com")
                    .password(passwordEncoder.encode("password123"))
                    .rol(Rol.ADMIN)
                    .build();

            // Creación de un usuario de soporte
            Usuario soporte = Usuario.builder()
                    .nombre("Técnico Nivel 1")
                    .email("soporte@empresa.com")
                    .password(passwordEncoder.encode("password123"))
                    .rol(Rol.SOPORTE)
                    .build();
                    
            // Creación de un usuario regular
            Usuario usuario = Usuario.builder()
                    .nombre("Juan Empleado")
                    .email("juan@empresa.com")
                    .password(passwordEncoder.encode("password123"))
                    .rol(Rol.USUARIO)
                    .build();

            List<Usuario> usuarios = new ArrayList<>();
            usuarios.add(admin);
            usuarios.add(soporte);
            usuarios.add(usuario);

            usuarioRepository.saveAll(usuarios);

            log.info("Usuarios creados exitosamente: ID 1 (ADMIN), ID 2 (SOPORTE), ID 3 (USUARIO)");
        }
    }
}