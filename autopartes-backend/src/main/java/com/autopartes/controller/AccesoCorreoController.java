package com.autopartes.controller;
import com.autopartes.dto.ApiResponse;
import com.autopartes.service.AccesoCorreoService;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
@RestController @RequestMapping("/api/auth")
@io.swagger.v3.oas.annotations.tags.Tag(name="Verificación y recuperación")
public class AccesoCorreoController {
 private final AccesoCorreoService service;public AccesoCorreoController(AccesoCorreoService s){service=s;}
 public record Correo(@NotBlank @Email @Size(max=254) String correo){}
 public record Token(@NotBlank @Size(max=100) String token){}
 public record Restablecer(@NotBlank @Size(max=100) String token,@NotBlank @Size(min=8,max=72) String contrasena){}
 @PostMapping("/recuperar") public ApiResponse<?> recuperar(@Valid @RequestBody Correo r){service.solicitar(r.correo(),"RECUPERAR");return ApiResponse.ok("Si la cuenta está disponible, recibirás un enlace en tu correo.",null);}
 @PostMapping("/reenviar-verificacion") public ApiResponse<?> reenviar(@Valid @RequestBody Correo r){service.solicitar(r.correo(),"VERIFICAR");return ApiResponse.ok("Si la cuenta requiere verificación, recibirás un enlace en tu correo.",null);}
 @PostMapping("/verificar-correo") public ApiResponse<?> verificar(@Valid @RequestBody Token r){service.completar(r.token(),"VERIFICAR",null);return ApiResponse.ok("Correo verificado. Ya puedes iniciar sesión.",null);}
 @PostMapping("/confirmar-cambio-correo") public ApiResponse<?> confirmarCambio(@Valid @RequestBody Token r){service.completar(r.token(),"CAMBIAR_CORREO",null);return ApiResponse.ok("Correo actualizado. Inicia sesión con tu nuevo correo.",null);}
 @PostMapping("/restablecer") public ApiResponse<?> restablecer(@Valid @RequestBody Restablecer r){service.completar(r.token(),"RECUPERAR",r.contrasena());return ApiResponse.ok("Contraseña actualizada. Inicia sesión con tu nueva contraseña.",null);}
}
