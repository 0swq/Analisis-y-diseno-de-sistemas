package com.autopartes.controller;

import com.autopartes.config.SecurityConfig;
import com.autopartes.filter.JwtAuthFilter;
import com.autopartes.model.*;
import com.autopartes.repository.*;
import com.autopartes.service.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.web.servlet.MockMvc;
import java.math.BigDecimal;
import java.util.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({OrdenController.class,PagoController.class,CheckoutController.class})
@Import({SecurityConfig.class,JwtAuthFilter.class,EstadosPedidoPagoService.class,OrdenService.class,PagoService.class})
class EstadosHttpFlowTest {
 @Autowired MockMvc mvc;
 @MockBean OrdenRepository ordenes; @MockBean PagoRepository pagos; @MockBean ItemOrdenRepository items;
 @MockBean CarritoRepository carritos; @MockBean ItemCarritoRepository itemsCarrito; @MockBean ProductoRepository productos;
 @MockBean UsuarioRepository usuariosRepo; @MockBean StockService stock; @MockBean UsuarioService usuarios; @MockBean ItemOrdenService itemsService;
 @MockBean UserDetailsService users; @MockBean JwtService jwt;
 Orden orden; Pago pago; ItemOrden item;
 @BeforeEach void preparar(){
  var cliente=new Usuario();cliente.setId(UUID.randomUUID());cliente.setCorreo("cliente@example.com");cliente.setRol(Rol.CLIENTE);
  orden=new Orden();orden.setId(UUID.randomUUID());orden.setUsuario(cliente);orden.setNumeroOrden("ORD-PRUEBA");orden.setEstado(EstadoOrden.PENDIENTE);orden.setTotal(new BigDecimal("100.00"));orden.setMoneda("PEN");
  pago=new Pago();pago.setId(UUID.randomUUID());pago.setOrden(orden);pago.setEstado(EstadoPago.PENDIENTE);pago.setMonto(orden.getTotal());pago.setMoneda("PEN");pago.setMetodoPago("SIMULADO");
  var producto=new Producto();producto.setId(UUID.randomUUID());item=new ItemOrden();item.setProducto(producto);item.setCantidad(1);
  when(ordenes.buscarPorId(orden.getId())).thenReturn(Optional.of(orden));when(ordenes.bloquearPorId(orden.getId())).thenReturn(Optional.of(orden));
  when(pagos.buscarPorOrden(orden.getId())).thenReturn(Optional.of(pago));when(pagos.bloquearPorOrden(orden.getId())).thenReturn(Optional.of(pago));
  when(pagos.buscarOrdenId(pago.getId())).thenReturn(Optional.of(orden.getId()));when(pagos.bloquearPorId(pago.getId())).thenReturn(Optional.of(pago));
  when(ordenes.guardar(any())).thenAnswer(i->i.getArgument(0));when(pagos.guardar(any())).thenAnswer(i->i.getArgument(0));
  when(items.buscarPorOrden(orden.getId())).thenReturn(List.of(item));when(itemsService.buscarPorOrden(orden.getId())).thenReturn(List.of());
  when(usuarios.buscarPorCorreo(cliente.getCorreo())).thenReturn(Optional.of(cliente));
 }
 private void pedido(String estado,int esperado)throws Exception{mvc.perform(patch("/api/ordenes/"+orden.getId()+"/estado").with(user("admin@example.com").roles("ADMIN")).contentType("application/json").content("{\"estado\":\""+estado+"\"}")).andExpect(status().is(esperado));}
 private void pago(String estado,int esperado)throws Exception{mvc.perform(patch("/api/pagos/"+pago.getId()+"/estado").with(user("admin@example.com").roles("ADMIN")).contentType("application/json").content("{\"estado\":\""+estado+"\"}")).andExpect(status().is(esperado));}
 private void intento(String resultado,int esperado)throws Exception{mvc.perform(post("/api/checkout/ordenes/"+orden.getId()+"/simular").with(user("cliente@example.com").roles("CLIENTE")).contentType("application/json").content("{\"resultado\":\""+resultado+"\"}")).andExpect(status().is(esperado));}
 @Test void checkoutConReintentoYEntregaUsaLasMismasReglasQueLaAdministracion()throws Exception{
  pedido("PAGADO",400);pedido("ENVIADO",400);intento("RECHAZADO",200);intento("APROBADO",200);
  pedido("PENDIENTE",400);pedido("EN_PREPARACION",200);pedido("ENVIADO",200);pedido("CANCELADO",400);pedido("ENTREGADO",200);pedido("ENTREGADO",200);pedido("PENDIENTE",400);
  mvc.perform(get("/api/ordenes/"+orden.getId()).with(user("admin@example.com").roles("ADMIN"))).andExpect(status().isOk()).andExpect(jsonPath("$.data.estadosPermitidos").isEmpty());
  verifyNoInteractions(stock);
 }
 @Test void cancelacionYReembolsoNoReponenInventarioDosVeces()throws Exception{
  intento("APROBADO",200);pago("REEMBOLSADO",400);pedido("CANCELADO",200);pedido("CANCELADO",200);
  intento("APROBADO",400);pago("REEMBOLSADO",200);pago("REEMBOLSADO",200);pago("APROBADO",400);
  verify(stock,times(1)).registrarEntradaAutomatica(item.getProductoId(),1,orden.getNumeroOrden());
 }
 @Test void estadosDesconocidosONulosSonErroresDeCliente()throws Exception{
  pedido("INEXISTENTE",400);pago("INEXISTENTE",400);
  mvc.perform(patch("/api/ordenes/"+orden.getId()+"/estado").with(user("admin").roles("ADMIN")).contentType("application/json").content("{}")).andExpect(status().isBadRequest());
  verifyNoInteractions(stock);
 }
}
