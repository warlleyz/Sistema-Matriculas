package br.edu.matriculas;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;

@Configuration
class Seguranca {
    @Bean
    PasswordEncoder senhas() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService usuarios(MongoTemplate banco) {
        return login -> {
            Usuario usuario = banco.findById(login, Usuario.class);
            if (usuario == null) {
                throw new UsernameNotFoundException(login);
            }
            return User.withUsername(login).password(usuario.senhaHash())
                    .roles(usuario.perfil().name()).build();
        };
    }

    @Bean
    SecurityFilterChain filtros(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.csrfTokenRepository(new CookieCsrfTokenRepository()))
                .authorizeHttpRequests(rotas -> rotas
                        .requestMatchers("/api/csrf", "/api/login").permitAll()
                        .requestMatchers("/api/secretaria/**").hasRole("SECRETARIA")
                        .requestMatchers("/api/aluno/**").hasRole("ALUNO")
                        .requestMatchers("/api/professor/**").hasRole("PROFESSOR")
                        .anyRequest().authenticated())
                .exceptionHandling(erros -> erros
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .formLogin(login -> login.loginProcessingUrl("/api/login")
                        .successHandler((req, res, auth) -> res.setStatus(204))
                        .failureHandler((req, res, ex) -> res.setStatus(401)))
                .logout(logout -> logout.logoutUrl("/api/sair")
                        .logoutSuccessHandler((req, res, auth) -> res.setStatus(204)))
                .build();
    }

    @Bean
    ApplicationRunner criarSecretaria(MongoTemplate banco, PasswordEncoder senhas,
            @Value("${app.secretaria.usuario}") String login,
            @Value("${app.secretaria.senha}") String senha) {
        return args -> {
            Usuario existente = banco.findById(login, Usuario.class);
            if (existente != null && existente.perfil() == Usuario.Perfil.SECRETARIA) {
                return;
            }
            if (existente != null || login.isBlank() || senha.length() < 8
                    || senha.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
                throw new IllegalStateException("Configure um login livre e senha inicial válida para a secretaria.");
            }
            try {
                banco.insert(new Usuario(login, "Secretaria", senhas.encode(senha), Usuario.Perfil.SECRETARIA));
            } catch (DuplicateKeyException e) {
                Usuario criado = banco.findById(login, Usuario.class);
                if (criado == null || criado.perfil() != Usuario.Perfil.SECRETARIA) {
                    throw e;
                }
            }
        };
    }
}
