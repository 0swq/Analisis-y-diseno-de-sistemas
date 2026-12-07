package com.autopartes.controller;

import com.autopartes.config.SecurityConfig;
import com.autopartes.filter.JwtAuthFilter;
import com.autopartes.model.*;
import com.autopartes.repository.*;
import com.autopartes.service.*;
import com.autopartes.storage.SupabaseStorageService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(value={AuthController.class,AccesoCorreoController.class,PerfilController.class},properties={
    "app.jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
    "app.jwt.expiration-ms=3600000", "app.web.url=https://tienda.example"})
@Import({SecurityConfig.class,JwtAuthFilter.class,JwtService.class,UsuarioService.class,
    UsuarioSecurityService.class,AccesoCorreoService.class})
class CuentaFlowTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @MockBean UsuarioRepository usuarios;
    @MockBean TokenCuentaRepository tokens;
    @MockBean CorreoService correo;
    @MockBean OrdenService ordenes;
    @MockBean ItemOrdenService items;
    @MockBean SupabaseStorageService storage;
    Usuario cuenta;
    String ultimoEnlace;
    Map<String,TokenCuenta> enlaces=new HashMap<>();

    @BeforeEach void preparar() {
        when(usuarios.guardar(any())).thenAnswer(i->{cuenta=i.getArgument(0); return cuenta;});
        when(usuarios.save(any())).thenAnswer(i->{cuenta=i.getArgument(0); return cuenta;});
        when(usuarios.existePorCorreo(anyString())).thenAnswer(i->cuenta!=null&&cuenta.getCorreo().equalsIgnoreCase(i.getArgument(0)));
        when(usuarios.buscarPorCorreo(anyString())).thenAnswer(i->porCorreo(i.getArgument(0)));
        when(usuarios.findByCorreoIgnoreCase(anyString())).thenAnswer(i->porCorreo(i.getArgument(0)));
        when(usuarios.buscarPorId(any())).thenAnswer(i->Optional.ofNullable(cuenta));
        when(usuarios.bloquearPorId(any())).thenAnswer(i->Optional.ofNullable(cuenta));
        when(tokens.findByUsuarioIdAndTipoAndUsadoFalse(any(),any())).thenReturn(List.of());
        when(tokens.save(any())).thenAnswer(i->{TokenCuenta t=i.getArgument(0); enlaces.put(t.getHash(),t); return t;});
        when(tokens.bloquear(anyString())).thenAnswer(i->Optional.ofNullable(enlaces.get(i.getArgument(0))));
        doAnswer(i->{String mensaje=i.getArgument(2); ultimoEnlace=mensaje.split("token=")[1].split("\\s")[0]; return null;}).when(correo).enviar(anyString(),anyString(),anyString());
    }

    private Optional<Usuario> porCorreo(String email) {
        return Optional.ofNullable(cuenta).filter(u->u.getCorreo().equalsIgnoreCase(email));
    }

    private String login(String email,String password,int estado) throws Exception {
        var result=mvc.perform(post("/api/auth/login").contentType("application/json")
            .content(json.writeValueAsString(Map.of("correo",email,"contrasena",password))))
            .andExpect(status().is(estado)).andReturn();
        return estado==200?json.readTree(result.getResponse().getContentAsString()).path("data").path("token").asText():null;
    }

    private void confirmar(String ruta,String enlace) throws Exception {
        mvc.perform(post("/api/auth/"+ruta).contentType("application/json")
            .content(json.writeValueAsString(Map.of("token",enlace)))).andExpect(status().isOk());
    }

    @Test void registroVerificacionLoginPasswordRecuperacionYCambioDeCorreo() throws Exception {
        mvc.perform(post("/api/auth/register").contentType("application/json").content("""
            {"nombre":"Ana","apellido":"Perez","correo":"ana@example.com","contrasena":"Anterior123"}
            """)).andExpect(status().isCreated());
        assertFalse(cuenta.getCorreoVerificado());
        login("ana@example.com","Anterior123",403);
        confirmar("verificar-correo",ultimoEnlace);
        String sesion=login("ana@example.com","Anterior123",200);
        mvc.perform(get("/api/perfil").header("Authorization","Bearer "+sesion)).andExpect(status().isOk());

        mvc.perform(patch("/api/perfil/password").header("Authorization","Bearer "+sesion)
            .contentType("application/json").content("""
            {"contrasenaActual":"Anterior123","contrasenaNueva":"Nueva123456","confirmacionContrasena":"Nueva123456"}
            """)).andExpect(status().isOk());
        mvc.perform(get("/api/perfil").header("Authorization","Bearer "+sesion)).andExpect(status().isUnauthorized());
        login("ana@example.com","Anterior123",401);
        String nuevaSesion=login("ana@example.com","Nueva123456",200);
        mvc.perform(get("/api/perfil").header("Authorization","Bearer "+nuevaSesion)).andExpect(status().isOk());

        mvc.perform(post("/api/auth/recuperar").contentType("application/json").content("{\"correo\":\"ana@example.com\"}")).andExpect(status().isOk());
        String recuperacion=ultimoEnlace;
        mvc.perform(post("/api/auth/restablecer").contentType("application/json")
            .content(json.writeValueAsString(Map.of("token",recuperacion,"contrasena","Recuperada123")))).andExpect(status().isOk());
        mvc.perform(get("/api/perfil").header("Authorization","Bearer "+nuevaSesion)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/restablecer").contentType("application/json")
            .content(json.writeValueAsString(Map.of("token",recuperacion,"contrasena","Otra123456")))).andExpect(status().isBadRequest());
        login("ana@example.com","Nueva123456",401);
        String recuperada=login("ana@example.com","Recuperada123",200);

        mvc.perform(patch("/api/perfil/correo").header("Authorization","Bearer "+recuperada)
            .contentType("application/json").content("""
            {"correoNuevo":"nuevo@example.com","confirmacionCorreo":"nuevo@example.com","contrasenaActual":"Recuperada123"}
            """)).andExpect(status().isOk());
        assertEquals("ana@example.com",cuenta.getCorreo());
        confirmar("confirmar-cambio-correo",ultimoEnlace);
        assertEquals("nuevo@example.com",cuenta.getCorreo());
        mvc.perform(get("/api/perfil").header("Authorization","Bearer "+recuperada)).andExpect(status().isUnauthorized());
        login("ana@example.com","Recuperada123",401);
        String finalSesion=login("nuevo@example.com","Recuperada123",200);
        mvc.perform(get("/api/perfil").header("Authorization","Bearer "+finalSesion)).andExpect(status().isOk());
    }
}
