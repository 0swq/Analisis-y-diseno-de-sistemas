package com.autopartes.service;

import com.autopartes.model.*;
import org.junit.jupiter.api.*;
import org.springframework.test.util.ReflectionTestUtils;
import java.time.LocalDateTime;
import java.util.Base64;
import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {
    JwtService jwt; Usuario usuario;
    @BeforeEach void preparar() {
        jwt=new JwtService();
        ReflectionTestUtils.setField(jwt,"secret",Base64.getEncoder().encodeToString(new byte[32]));
        ReflectionTestUtils.setField(jwt,"expirationMs",3600000L);
        usuario=new Usuario(); usuario.setCorreo("ana@example.com"); usuario.setRol(Rol.CLIENTE);
    }
    @Test void tokenAnteriorAlCambioDePasswordEsRechazado() {
        String token=jwt.generateToken(usuario.getCorreo());
        usuario.setCredencialesActualizadas(LocalDateTime.now().plusSeconds(1));
        assertFalse(jwt.validateToken(token,new UsuarioSecurityDetails(usuario)));
    }
    @Test void loginInmediatoTrasCambioDePasswordEsValido() {
        usuario.setCredencialesActualizadas(LocalDateTime.now());
        String token=jwt.generateToken(usuario.getCorreo());
        assertTrue(jwt.validateToken(token,new UsuarioSecurityDetails(usuario)));
    }
    @Test void cuentaDesactivadaOConCorreoDistintoNoAceptaToken() {
        String token=jwt.generateToken(usuario.getCorreo()); usuario.setActivo(false);
        assertFalse(jwt.validateToken(token,new UsuarioSecurityDetails(usuario)));
        usuario.setActivo(true); usuario.setCorreo("otro@example.com");
        assertFalse(jwt.validateToken(token,new UsuarioSecurityDetails(usuario)));
    }
}
