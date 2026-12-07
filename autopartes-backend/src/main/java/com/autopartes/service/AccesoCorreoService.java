package com.autopartes.service;
import com.autopartes.model.*;
import com.autopartes.repository.*;
import com.autopartes.exception.BusinessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.time.LocalDateTime;
import java.security.*;
import java.util.*;
@Service
public class AccesoCorreoService {
 private final TokenCuentaRepository tokens;private final UsuarioRepository usuarios;private final CorreoService correo;private final PasswordEncoder encoder;private final String web;
 public AccesoCorreoService(TokenCuentaRepository t,UsuarioRepository u,CorreoService c,PasswordEncoder e,@Value("${app.web.url:https://autopartes-web-integrado.vercel.app}") String w){tokens=t;usuarios=u;correo=c;encoder=e;web=w;}
 private String hash(String valor){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(valor.getBytes(java.nio.charset.StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException(e);}}
 @Transactional public void solicitar(String email,String tipo){var usuario=usuarios.buscarPorCorreo(email.trim().toLowerCase()).orElse(null);if(usuario==null||!Boolean.TRUE.equals(usuario.getActivo())||tipo.equals("VERIFICAR")&&Boolean.TRUE.equals(usuario.getCorreoVerificado()))return;enviar(usuario,tipo);}
 @Transactional public void solicitarCambioCorreo(Usuario usuario){if(usuario.getCorreoPendiente()!=null&&!usuario.getCorreoPendiente().isBlank())enviar(usuario,"CAMBIAR_CORREO");}
 @Transactional public void registro(Usuario usuario){usuario.setCorreoVerificado(false);usuarios.save(usuario);enviar(usuario,"VERIFICAR");}
 private void enviar(Usuario u,String tipo){
  if(tokens.countByUsuarioIdAndCreadoAfter(u.getId(),LocalDateTime.now().minusHours(1))>=5){limiteEnvios(tipo,"Alcanzaste el límite de envíos. Vuelve a intentarlo en una hora.");return;}
  var anteriores=tokens.findByUsuarioIdAndTipoAndUsadoFalse(u.getId(),tipo);
  if(anteriores.stream().anyMatch(t->t.getCreado().isAfter(LocalDateTime.now().minusMinutes(1)))){limiteEnvios(tipo,"Espera un minuto antes de solicitar otro enlace.");return;}
  anteriores.forEach(t->t.setUsado(true));tokens.saveAll(anteriores);
  byte[] random=new byte[32];new SecureRandom().nextBytes(random);
  String raw=Base64.getUrlEncoder().withoutPadding().encodeToString(random);
  TokenCuenta t=new TokenCuenta();t.setCorreoDestino(tipo.equals("CAMBIAR_CORREO")?u.getCorreoPendiente():u.getCorreo());t.setHash(hash(raw));t.setUsuarioId(u.getId());t.setTipo(tipo);t.setCreado(LocalDateTime.now());
  t.setVence(LocalDateTime.now().plusMinutes(tipo.equals("RECUPERAR")?30:1440));tokens.save(t);
  boolean cambio=tipo.equals("CAMBIAR_CORREO");
  String destino=cambio?u.getCorreoPendiente():u.getCorreo();
  if(destino==null||destino.isBlank())return;
  String ruta=cambio?"confirmar-correo":tipo.equals("VERIFICAR")?"verificar-correo":"restablecer-contrasena";
  String asunto=cambio?"Confirma tu nuevo correo · Autopartes":tipo.equals("VERIFICAR")?"Verifica tu correo · Autopartes":"Restablece tu contraseña · Autopartes";
  correo.enviar(destino,asunto,"Hola "+u.getNombre()+",\n\nAbre este enlace para continuar:\n"+web+"/"+ruta+"?token="+raw+"\n\nEl enlace es de un solo uso. Si no solicitaste esta acción, ignora este correo.");
 }
 private void limiteEnvios(String tipo,String mensaje){if("CAMBIAR_CORREO".equals(tipo))throw new BusinessException(mensaje);}
 @Transactional public void completar(String raw,String tipo,String password){
  if(!Set.of("VERIFICAR","CAMBIAR_CORREO","RECUPERAR").contains(tipo))throw new BusinessException("Acción inválida");
  if(raw==null||raw.length()>100)throw new BusinessException("Enlace inválido o vencido");
  var t=tokens.bloquear(hash(raw)).orElseThrow(()->new BusinessException("Enlace inválido o vencido"));
  if(t.isUsado()||!t.getTipo().equals(tipo)||t.getVence().isBefore(LocalDateTime.now()))throw new BusinessException("Enlace inválido o vencido. Solicita uno nuevo.");
  var u=usuarios.bloquearPorId(t.getUsuarioId()).orElseThrow(()->new BusinessException("Cuenta no disponible"));
  if(!Boolean.TRUE.equals(u.getActivo()))throw new BusinessException("Cuenta no disponible");
  if(tipo.equals("VERIFICAR")){
   if(!u.getCorreo().equalsIgnoreCase(Objects.toString(t.getCorreoDestino(),"")))throw new BusinessException("El enlace no corresponde al correo actual. Solicita uno nuevo.");
   u.setCorreoVerificado(true);
  }else if(tipo.equals("CAMBIAR_CORREO")){
   String nuevo=u.getCorreoPendiente();
   if(nuevo==null||nuevo.isBlank()||!nuevo.equalsIgnoreCase(java.util.Objects.toString(t.getCorreoDestino(),"")))throw new BusinessException("El cambio de correo ya no está disponible. Solicita uno nuevo.");
   if(usuarios.existePorCorreo(nuevo))throw new BusinessException("El correo ya se encuentra registrado");
   u.setCorreo(nuevo);u.setCorreoPendiente(null);u.setCorreoVerificado(true);u.setCredencialesActualizadas(LocalDateTime.now());
  }else{
   if(!u.getCorreo().equalsIgnoreCase(Objects.toString(t.getCorreoDestino(),""))||u.getCredencialesActualizadas()!=null&&t.getCreado().isBefore(u.getCredencialesActualizadas()))throw new BusinessException("El enlace ya no corresponde a las credenciales actuales. Solicita uno nuevo.");
   if(password==null||password.isBlank()||password.length()<8||password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72)throw new BusinessException("La contraseña debe tener al menos 8 caracteres y máximo 72 bytes");
   u.setContrasena(encoder.encode(password));u.setCredencialesActualizadas(LocalDateTime.now());
  }
  t.setUsado(true);tokens.save(t);usuarios.save(u);
 }
}
