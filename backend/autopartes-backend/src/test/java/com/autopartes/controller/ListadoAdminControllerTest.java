package com.autopartes.controller;
import com.autopartes.config.SecurityConfig;
import com.autopartes.filter.JwtAuthFilter;
import com.autopartes.model.Permiso;
import com.autopartes.service.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import java.util.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ListadoAdminController.class) @Import({SecurityConfig.class,JwtAuthFilter.class})
class ListadoAdminControllerTest {
 @Autowired MockMvc mvc;
 @MockBean ListadoAdminService service; @MockBean JwtService jwt; @MockBean UserDetailsService users;
 @BeforeEach void preparar(){when(service.permiso("usuarios")).thenReturn(Permiso.USUARIO_GESTIONAR);when(service.permiso("stocks")).thenReturn(Permiso.STOCK_GESTIONAR);}
 @Test void anonimoNoConsultaListados()throws Exception{mvc.perform(get("/api/administracion/listados/usuarios")).andExpect(status().isUnauthorized());verifyNoInteractions(service);}
 @Test @WithMockUser(roles="CLIENTE") void clienteNoConsultaListados()throws Exception{mvc.perform(get("/api/administracion/listados/stocks")).andExpect(status().isForbidden());verifyNoInteractions(service);}
 @Test @WithMockUser(roles="EMPLEADO") void empleadoNoConsultaUsuarios()throws Exception{mvc.perform(get("/api/administracion/listados/usuarios")).andExpect(status().isForbidden());verify(service,never()).listar(any(),anyInt(),anyInt(),any());}
 @Test @WithMockUser(roles="EMPLEADO") void empleadoConsultaPaginaDeStock()throws Exception{
  when(service.listar(eq("stocks"),eq(1),eq(20),any())).thenReturn(new ListadoAdminService.Pagina(List.of(),25,2,1,20,Map.of("total",25)));
  mvc.perform(get("/api/administracion/listados/stocks").param("pagina","1").param("tamano","20").param("estado","bajo"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(25)).andExpect(jsonPath("$.data.pagina").value(1));
 }
 @Test @WithMockUser(roles="ADMIN") void administradorConsultaUsuarios()throws Exception{
  when(service.listar(eq("usuarios"),eq(0),eq(10),any())).thenReturn(new ListadoAdminService.Pagina(List.of(),0,0,0,10,Map.of()));
  mvc.perform(get("/api/administracion/listados/usuarios")).andExpect(status().isOk());
 }
}
