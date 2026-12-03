package com.jugueterialuquitas.proyectofinal.Config;

import org.springframework.context.annotation.*;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpHeaders;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import java.util.List;
import org.springframework.security.authentication.*;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.*;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import com.jugueterialuquitas.proyectofinal.Security.*;

@Configuration
@EnableWebSecurity
public class SecurityConfig {
    private final UsuarioDetailsService uds;
    private final JwtAuthFilter jwt;

    public SecurityConfig(UsuarioDetailsService u, JwtAuthFilter j) {
        uds = u;
        jwt = j;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration c) throws Exception {
        return c.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider p = new DaoAuthenticationProvider(uds);
        p.setPasswordEncoder(passwordEncoder());
        return p;
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of("http://localhost:4200", "http://localhost:3000"));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration
                .setAllowedHeaders(List.of(HttpHeaders.AUTHORIZATION, HttpHeaders.CONTENT_TYPE, HttpHeaders.ACCEPT));
        configuration.setExposedHeaders(List.of(HttpHeaders.LOCATION));
        configuration.setAllowCredentials(false);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", configuration);
        return source;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        LoginUrlAuthenticationEntryPoint webLoginEntryPoint = new LoginUrlAuthenticationEntryPoint("/login");
        AccessDeniedHandlerImpl webAccessDeniedHandler = new AccessDeniedHandlerImpl();

        http.authenticationProvider(authenticationProvider())
                .cors(c -> c.configurationSource(corsConfigurationSource()))
                .csrf(c -> c.disable())
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/", "/productos", "/contactos", "/login", "/registrar", "/css/**",
                                "/js/**", "/images/**", "/api/auth/login", "/api/auth/registro",
                                "/api/contactos", "/error")
                        .permitAll()
                        .requestMatchers(HttpMethod.GET, "/uploads/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/productos/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/categorias/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/categorias/**", "/api/productos/**")
                        .hasRole("ADMINISTRADOR")
                        .requestMatchers(HttpMethod.PUT, "/api/categorias/**", "/api/productos/**")
                        .hasRole("ADMINISTRADOR")
                        .requestMatchers(HttpMethod.DELETE, "/api/categorias/**", "/api/productos/**")
                        .hasRole("ADMINISTRADOR")
                        // Los datos personales de clientes son consultables solo por ADMINISTRADOR.
                        // Evita que un CLIENTE pruebe IDs ajenos (o incluso su propio ID) en este
                        // endpoint.
                        .requestMatchers(HttpMethod.GET, "/api/clientes", "/api/clientes/**").hasRole("ADMINISTRADOR")
                        // Inventario, entradas, ajustes e historial de Kardex son operaciones administrativas.
                        .requestMatchers("/api/inventario", "/api/inventario/**").hasRole("ADMINISTRADOR")
                        // Las consultas generales, ventas y cambios de estado son administrativos.
                        .requestMatchers(HttpMethod.GET, "/api/pedidos/admin", "/api/pedidos/ventas")
                        .hasRole("ADMINISTRADOR")
                        .requestMatchers(HttpMethod.PATCH, "/api/pedidos/*/estado", "/api/pedidos/*/confirmar-retiro")
                        .hasRole("ADMINISTRADOR")
                        // Los clientes pueden consultar y crear pedidos propios; PedidoService valida
                        // la propiedad de cada pedido.
                        .requestMatchers("/api/pedidos/**").authenticated()
                        // Confirmación de efectivo y consultas administrativas de pagos.
                        .requestMatchers(HttpMethod.GET, "/api/pagos/admin").hasRole("ADMINISTRADOR")
                        .requestMatchers(HttpMethod.PATCH, "/api/pagos/*/confirmar-efectivo").hasRole("ADMINISTRADOR")
                        .requestMatchers("/api/pagos/**").authenticated()
                        // Los clientes consultan solo sus comprobantes; el servicio valida la propiedad.
                        .requestMatchers(HttpMethod.GET, "/api/comprobantes/admin").hasRole("ADMINISTRADOR")
                        .requestMatchers("/api/comprobantes/**").authenticated()
                        .requestMatchers("/admin", "/admin/**").hasRole("ADMINISTRADOR")
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((request, response, exception) -> {
                            if (request.getRequestURI().startsWith("/api/")) {
                                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                                response.setContentType("application/json;charset=UTF-8");
                                response.getWriter().write("{\"error\":\"Se requiere un token Bearer válido.\"}");
                            } else {
                                webLoginEntryPoint.commence(request, response, exception);
                            }
                        })
                        .accessDeniedHandler((request, response, exception) -> {
                            if (request.getRequestURI().startsWith("/api/")) {
                                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                                response.setContentType("application/json;charset=UTF-8");
                                response.getWriter()
                                        .write("{\"error\":\"No tienes permisos para realizar esta operación.\"}");
                            } else {
                                webAccessDeniedHandler.handle(request, response, exception);
                            }
                        }))
                .addFilterBefore(jwt, UsernamePasswordAuthenticationFilter.class)
                .formLogin(f -> f.loginPage("/login").loginProcessingUrl("/login")
                        .successHandler((req, res, auth) -> {
                            boolean admin = auth.getAuthorities().stream()
                                    .anyMatch(x -> x.getAuthority().equals("ROLE_ADMINISTRADOR"));
                            res.sendRedirect(admin ? "/admin/dashboard" : "/");
                        })
                        .failureUrl("/login?error=true")
                        .usernameParameter("correo")
                        .passwordParameter("contrasena")
                        .permitAll())
                .logout(l -> l.logoutUrl("/logout").logoutSuccessUrl("/login?logout=true")
                        .invalidateHttpSession(true).deleteCookies("JSESSIONID").permitAll());
        return http.build();
    }
}