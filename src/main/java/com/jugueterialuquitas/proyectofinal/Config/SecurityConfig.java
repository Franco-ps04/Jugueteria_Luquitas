package com.jugueterialuquitas.proyectofinal.Config;

import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.*;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.*;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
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
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.authenticationProvider(authenticationProvider()).csrf(c -> c.disable()).authorizeHttpRequests(a -> a
                .requestMatchers("/", "/productos", "/contactos", "/login", "/registrar", "/css/**", "/js/**",
                        "/images/**", "/api/auth/login", "/error")
                .permitAll().requestMatchers(HttpMethod.GET, "/api/productos/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/categorias/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/categorias/**", "/api/productos/**").hasRole("ADMINISTRADOR")
                .requestMatchers(HttpMethod.PUT, "/api/categorias/**", "/api/productos/**").hasRole("ADMINISTRADOR")
                .requestMatchers(HttpMethod.DELETE, "/api/categorias/**", "/api/productos/**").hasRole("ADMINISTRADOR")
                .requestMatchers(HttpMethod.GET, "/api/clientes/**", "/api/pedidos/**",
                        "/api/movimientos-inventario/**")
                .authenticated().requestMatchers(HttpMethod.POST, "/api/pedidos/**").authenticated()
                .requestMatchers("/api/comprobantes/**").hasRole("ADMINISTRADOR").requestMatchers("/admin/**")
                .hasRole("ADMINISTRADOR").anyRequest().authenticated())
                .addFilterBefore(jwt, UsernamePasswordAuthenticationFilter.class)
                .formLogin(f -> f.loginPage("/login").loginProcessingUrl("/login").successHandler((req, res, auth) -> {
                    boolean admin = auth.getAuthorities().stream()
                            .anyMatch(x -> x.getAuthority().equals("ROLE_ADMINISTRADOR"));
                    res.sendRedirect(admin ? "/admin/dashboard" : "/");
                }).failureUrl("/login?error=true").usernameParameter("correo").passwordParameter("contrasena")
                        .permitAll())
                .logout(l -> l.logoutUrl("/logout").logoutSuccessUrl("/login?logout=true").invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID").permitAll());
        return http.build();
    }
}
