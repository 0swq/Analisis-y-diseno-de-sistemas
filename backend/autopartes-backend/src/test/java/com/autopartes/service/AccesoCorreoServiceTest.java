package com.autopartes.service;

import com.autopartes.exception.BusinessException;
import com.autopartes.model.*;
import com.autopartes.repository.*;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.time.LocalDateTime;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AccesoCorreoServiceTest {
    TokenCuentaRepository tokens;
    UsuarioRepository usuarios;
    CorreoService correo;
    PasswordEncoder encoder;
    AccesoCorreoService service;
    Usuario usuario;
    TokenCuenta token;

    @BeforeEach void preparar() {
        tokens=mock(TokenCuentaRepository.class); usuarios=mock(UsuarioRepository.class);
        correo=mock(CorreoService.class); encoder=mock(PasswordEncoder.class);
        service=new AccesoCorreoService(tokens,usuarios,correo,encoder,"https://tienda.example");
        usuario=new Usuario(); usuario.setId(UUID.randomUUID()); usuario.setCorreo("ana@example.com");
        usuario.setNombre("Ana"); usuario.setCorreoVerificado(false);
        usuario.setCorreoPendiente("nuevo@example.com");
        when(usuarios.bloquearPorId(usuario.getId())).thenReturn(Optional.of(usuario));
        when(usuarios.buscarPorCorreo(usuario.getCorreo())).thenReturn(Optional.of(usuario));
        when(tokens.findByUsuarioIdAndTipoAndUsadoFalse(any(),any())).thenReturn(List.of());
    }

    private String enviar(String tipo) {
        if(tipo.equals("CAMBIAR_CORREO")) service.solicitarCambioCorreo(usuario);
        else if(tipo.equals("VERIFICAR")) service.registro(usuario);
        else service.solicitar(usuario.getCorreo(),tipo);
        var captor=ArgumentCaptor.forClass(TokenCuenta.class);
        verify(tokens).save(captor.capture()); token=captor.getValue();
        var mensaje=ArgumentCaptor.forClass(String.class);
        verify(correo).enviar(eq(token.getCorreoDestino()),anyString(),mensaje.capture());
        String raw=mensaje.getValue().split("token=")[1].split("\\s")[0];
        assertNotEquals(raw,token.getHash());
        assertEquals(64,token.getHash().length());
        when(tokens.bloquear(token.getHash())).thenReturn(Optional.of(token));
        return raw;
    }

    @Test void registroVerificaCorreoYNoPermiteReutilizarEnlace() {
        String raw=enviar("VERIFICAR");
        assertFalse(usuario.getCorreoVerificado());
        service.completar(raw,"VERIFICAR",null);
        assertTrue(usuario.getCorreoVerificado()); assertTrue(token.isUsado());
        assertThrows(BusinessException.class,()->service.completar(raw,"VERIFICAR",null));
    }

    @Test void cambioConfirmaSoloDestinoValidadoYRevocaSesiones() {
        String raw=enviar("CAMBIAR_CORREO");
        assertEquals("ana@example.com",usuario.getCorreo());
        service.completar(raw,"CAMBIAR_CORREO",null);
        assertEquals("nuevo@example.com",usuario.getCorreo());
        assertNull(usuario.getCorreoPendiente()); assertTrue(usuario.getCorreoVerificado());
        assertNotNull(usuario.getCredencialesActualizadas());
        assertThrows(BusinessException.class,()->service.completar(raw,"CAMBIAR_CORREO",null));
    }

    @Test void enlaceAntiguoNoConfirmaOtroCorreoPendiente() {
        String raw=enviar("CAMBIAR_CORREO"); usuario.setCorreoPendiente("otro@example.com");
        assertThrows(BusinessException.class,()->service.completar(raw,"CAMBIAR_CORREO",null));
        assertEquals("ana@example.com",usuario.getCorreo()); assertFalse(token.isUsado());
    }

    @Test void enlaceDeVerificacionNoVerificaOtraDireccion() {
        String raw=enviar("VERIFICAR"); usuario.setCorreo("otro@example.com");
        assertThrows(BusinessException.class,()->service.completar(raw,"VERIFICAR",null));
        assertFalse(usuario.getCorreoVerificado());
    }

    @Test void recuperacionGuardaHashRevocaSesionesYConsumeEnlace() {
        String raw=enviar("RECUPERAR"); when(encoder.encode("Nueva123456")).thenReturn("hash-nuevo");
        service.completar(raw,"RECUPERAR","Nueva123456");
        assertEquals("hash-nuevo",usuario.getContrasena()); assertTrue(token.isUsado());
        assertNotNull(usuario.getCredencialesActualizadas());
        assertThrows(BusinessException.class,()->service.completar(raw,"RECUPERAR","Otra123456"));
    }

    @Test void rechazaEnlacesVencidosYDeOtroTipo() {
        String raw=enviar("VERIFICAR");
        assertThrows(BusinessException.class,()->service.completar(raw,"RECUPERAR","Nueva123456"));
        token.setVence(LocalDateTime.now().minusMinutes(1));
        assertThrows(BusinessException.class,()->service.completar(raw,"VERIFICAR",null));
        assertFalse(usuario.getCorreoVerificado()); assertFalse(token.isUsado());
    }

    @Test void passwordInvalidaNoConsumeEnlaceDeRecuperacion() {
        String raw=enviar("RECUPERAR");
        assertThrows(BusinessException.class,()->service.completar(raw,"RECUPERAR","corta"));
        assertFalse(token.isUsado()); verifyNoInteractions(encoder);
    }

    @Test void noAseguraEnvioDeCambioCuandoEstaLimitado() {
        when(tokens.countByUsuarioIdAndCreadoAfter(eq(usuario.getId()),any())).thenReturn(5L);
        assertThrows(BusinessException.class,()->service.solicitarCambioCorreo(usuario));
        verifyNoInteractions(correo); verify(tokens,never()).save(any());
    }

    @Test void cuentaInexistenteNoEnviaNiRevelaSuExistencia() {
        service.solicitar("ausente@example.com","RECUPERAR");
        verifyNoInteractions(tokens,correo);
    }

    @Test void recuperacionAnteriorAlCambioDeCorreoNoModificaPassword() {
        String raw=enviar("RECUPERAR"); usuario.setCorreo("otro@example.com");
        assertThrows(BusinessException.class,()->service.completar(raw,"RECUPERAR","Nueva123456"));
        assertFalse(token.isUsado()); verifyNoInteractions(encoder);
    }

    @Test void recuperacionAnteriorAlCambioDePasswordNoModificaPassword() {
        String raw=enviar("RECUPERAR"); usuario.setCredencialesActualizadas(token.getCreado().plusSeconds(1));
        assertThrows(BusinessException.class,()->service.completar(raw,"RECUPERAR","Nueva123456"));
        assertFalse(token.isUsado()); verifyNoInteractions(encoder);
    }

    @Test void esperaMinimaNoAseguraEnvioNiConsumeEnlaceAnterior() {
        var previo=new TokenCuenta(); previo.setCreado(LocalDateTime.now());
        when(tokens.findByUsuarioIdAndTipoAndUsadoFalse(usuario.getId(),"CAMBIAR_CORREO")).thenReturn(List.of(previo));
        assertThrows(BusinessException.class,()->service.solicitarCambioCorreo(usuario));
        assertFalse(previo.isUsado()); verifyNoInteractions(correo);
    }
}
