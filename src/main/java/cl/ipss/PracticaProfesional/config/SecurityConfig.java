package cl.ipss.PracticaProfesional.config;

import cl.ipss.PracticaProfesional.model.Usuario;
import cl.ipss.PracticaProfesional.repository.UsuarioRepository;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import tools.jackson.databind.ObjectMapper;

/**
 * Configuración central de Spring Security con autenticación HTTP Basic stateless,
 * cifrado BCrypt y control de acceso basado en roles (RBAC) para los perfiles Estudiante y Profesor.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final UsuarioRepository usuarioRepository;
    private final ObjectMapper objectMapper;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService() {
        return email -> {
            Usuario usuario = usuarioRepository.findByEmail(email)
                    .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado con email: " + email));

            return new User(
                    usuario.getEmail(),
                    usuario.getPassword(),
                    Collections.singletonList(new SimpleGrantedAuthority(usuario.getRol().name()))
            );
        };
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        AuthenticationEntryPoint jsonAuthEntryPoint = (request, response, authException) ->
                escribirErrorJson(response, HttpStatus.UNAUTHORIZED,
                        "No autenticado", "Debe proporcionar credenciales válidas mediante HTTP Basic.");

        http
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                // Operaciones compartidas según rol: Estudiantes (propias) y Profesores (todas)
                .requestMatchers(HttpMethod.GET, "/api/practicas/**").hasAnyRole("ESTUDIANTE", "PROFESOR")
                .requestMatchers(HttpMethod.POST, "/api/practicas/**").hasAnyRole("ESTUDIANTE", "PROFESOR")
                // Operaciones de modificación/eliminación y auditoría exclusivas de Profesores
                .requestMatchers(HttpMethod.PUT, "/api/practicas/**").hasRole("PROFESOR")
                .requestMatchers(HttpMethod.PATCH, "/api/practicas/**").hasRole("PROFESOR")
                .requestMatchers(HttpMethod.DELETE, "/api/practicas/**").hasRole("PROFESOR")
                .requestMatchers("/api/auditoria/**").hasRole("PROFESOR")
                // Catálogos auxiliares para consulta y registro
                .requestMatchers(HttpMethod.GET, "/api/catalogos/profesores/**", "/api/catalogos/empresas/**").hasAnyRole("ESTUDIANTE", "PROFESOR")
                .requestMatchers("/api/catalogos/estudiantes/**").hasRole("PROFESOR")
                .anyRequest().authenticated()
            )
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(jsonAuthEntryPoint)
                .accessDeniedHandler((request, response, accessDeniedException) ->
                        escribirErrorJson(response, HttpStatus.FORBIDDEN,
                                "Acceso denegado", "Su perfil de usuario no cuenta con permisos para esta operación."))
            )
            .httpBasic(basic -> basic.authenticationEntryPoint(jsonAuthEntryPoint));

        return http.build();
    }

    private void escribirErrorJson(
            HttpServletResponse response,
            HttpStatus status,
            String error,
            String mensaje) throws IOException {

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("timestamp", LocalDateTime.now());
        payload.put("estado", status.value());
        payload.put("error", error);
        payload.put("mensaje", mensaje);

        byte[] bytes = objectMapper.writeValueAsBytes(payload);
        response.setStatus(status.value());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/json;charset=UTF-8");
        response.setContentLength(bytes.length);
        response.getOutputStream().write(bytes);
        response.flushBuffer();
    }
}
