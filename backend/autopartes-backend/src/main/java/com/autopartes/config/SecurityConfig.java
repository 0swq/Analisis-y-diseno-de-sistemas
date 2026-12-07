package com.autopartes.config;

import com.autopartes.filter.JwtAuthFilter;
import com.autopartes.model.Permiso;
import com.autopartes.model.PermisosRol;
import com.autopartes.model.Rol;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.http.HttpMethod;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;
    private final UserDetailsService userDetailsService;

    public SecurityConfig(JwtAuthFilter jwtAuthFilter,
                          UserDetailsService userDetailsService) {
        this.jwtAuthFilter = jwtAuthFilter;
        this.userDetailsService = userDetailsService;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .cors(cors -> {})
                .csrf(csrf -> csrf.disable())
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                        .accessDeniedHandler((request, response, denied) ->
                                response.setStatus(HttpStatus.FORBIDDEN.value())))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/v3/api-docs/**", "/v3/api-docs.yaml",
                                "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/register", "/api/auth/recuperar", "/api/auth/reenviar-verificacion", "/api/auth/verificar-correo", "/api/auth/confirmar-cambio-correo", "/api/auth/restablecer").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/parametros", "/api/inicio").permitAll()
                        .requestMatchers("/api/parametros/**", "/api/parametros").hasAnyRole(roles(Permiso.PARAMETRO_EDITAR))
                        .requestMatchers(HttpMethod.GET, "/api/storage/imagenes/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/storage/imagenes").hasAnyRole(roles(Permiso.IMAGEN_GESTIONAR))
                        .requestMatchers(HttpMethod.PUT, "/api/storage/imagenes/**").hasAnyRole(roles(Permiso.IMAGEN_GESTIONAR))
                        .requestMatchers(HttpMethod.DELETE, "/api/storage/imagenes/**").hasAnyRole(roles(Permiso.IMAGEN_GESTIONAR))

                        .requestMatchers("/api/stocks/producto/*/movimientos").hasAnyRole(roles(Permiso.STOCK_GESTIONAR))
                        .requestMatchers(HttpMethod.GET, "/api/stocks/bajo-stock")
                            .hasAnyRole(roles(Permiso.STOCK_GESTIONAR))

                        .requestMatchers(HttpMethod.GET,
                                "/api/productos/**",
                                "/api/categorias/**",
                                "/api/proveedores/**",
                                "/api/marcas-vehiculos/**",
                                "/api/modelos-vehiculos/**",
                                "/api/compatibilidades-vehiculos/**",
                                "/api/producto-categorias/producto/**",
                                "/api/producto-categorias/categoria/**",
                                "/api/stocks",
                                "/api/stocks/*").permitAll()

                        .requestMatchers("/api/stocks/**").hasAnyRole(roles(Permiso.STOCK_GESTIONAR))
                        .requestMatchers(HttpMethod.POST,
                                "/api/productos/**", "/api/categorias/**", "/api/proveedores/**",
                                "/api/marcas-vehiculos/**", "/api/modelos-vehiculos/**",
                                "/api/compatibilidades-vehiculos/**",
                                "/api/producto-categorias/**",
                                "/api/stocks/**").hasAnyRole(roles(Permiso.PRODUCTO_GESTIONAR))
                        .requestMatchers(HttpMethod.PUT,
                                "/api/productos/**", "/api/categorias/**", "/api/proveedores/**",
                                "/api/marcas-vehiculos/**", "/api/modelos-vehiculos/**",
                                "/api/compatibilidades-vehiculos/**",
                                "/api/stocks/**").hasAnyRole(roles(Permiso.PRODUCTO_GESTIONAR))
                        .requestMatchers(HttpMethod.PATCH,
                                "/api/productos/**", "/api/categorias/**", "/api/proveedores/**",
                                "/api/marcas-vehiculos/**", "/api/modelos-vehiculos/**",
                                "/api/compatibilidades-vehiculos/**").hasAnyRole(roles(Permiso.PRODUCTO_GESTIONAR))
                        .requestMatchers(HttpMethod.DELETE,
                                "/api/productos/**", "/api/categorias/**", "/api/proveedores/**",
                                "/api/marcas-vehiculos/**", "/api/modelos-vehiculos/**",
                                "/api/compatibilidades-vehiculos/**",
                                "/api/producto-categorias/**").hasAnyRole(roles(Permiso.PRODUCTO_GESTIONAR))

                        .requestMatchers(HttpMethod.PATCH, "/api/usuarios/*/password").hasAnyRole(roles(Permiso.USUARIO_GESTIONAR))
                        .requestMatchers("/api/usuarios/**").hasAnyRole(roles(Permiso.USUARIO_GESTIONAR))
                        .requestMatchers("/api/dashboard", "/api/dashboard/**").hasAnyRole(roles(Permiso.REPORTE_VER))
                        .requestMatchers("/api/pagos/**").hasAnyRole(roles(Permiso.PAGO_GESTIONAR))
                        .requestMatchers("/api/administracion/**").hasAnyRole(roles(Permiso.PRODUCTO_GESTIONAR))

                        .requestMatchers(HttpMethod.GET,
                                "/api/ordenes", "/api/ordenes/*",
                                "/api/ordenes/numero/*", "/api/ordenes/estado/*")
                            .hasAnyRole(roles(Permiso.PEDIDO_GESTIONAR))
                        .requestMatchers(HttpMethod.PATCH, "/api/ordenes/*/estado")
                            .hasAnyRole(roles(Permiso.PEDIDO_GESTIONAR))

                        // TIENDA: solo el rol CLIENTE puede comprar. Las cuentas de
                        // gestión (ADMIN/EMPLEADO) quedan fuera del carrito, checkout
                        // y pedidos propios.
                        .requestMatchers("/api/carritos/**").hasAnyRole(roles(Permiso.CARRITO_GESTIONAR))
                        .requestMatchers("/api/checkout/**").hasAnyRole(roles(Permiso.PEDIDO_CREAR))
                        .requestMatchers("/api/ordenes/usuario/**", "/api/perfil/pedidos/**").hasAnyRole(roles(Permiso.PEDIDO_PROPIO_VER))

                        .anyRequest().authenticated())
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authenticationProvider(authenticationProvider())
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of(
                "http://localhost:4200",
                "https://autopartes-web-integrado.vercel.app",
                "https://autopartes-web-integrado-r8yj8kvvx-0swqs-projects.vercel.app",
                "http://127.0.0.1:4200",
                "http://192.168.1.10",
                "http://192.168.1.10:4200"
        ));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    private static String[] roles(Permiso permiso) {
        return java.util.Arrays.stream(Rol.values()).filter(rol -> PermisosRol.puede(rol, permiso)).map(Enum::name).toArray(String[]::new);
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}
