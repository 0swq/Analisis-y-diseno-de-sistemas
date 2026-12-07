package com.autopartes.service;

import com.autopartes.exception.BusinessException;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.namedparam.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ListadoAdminServiceTest {
    NamedParameterJdbcTemplate jdbc; ListadoAdminService service;
    @BeforeEach void preparar(){
        jdbc=mock(NamedParameterJdbcTemplate.class);service=new ListadoAdminService(jdbc);
        when(jdbc.queryForObject(anyString(),any(SqlParameterSource.class),eq(Long.class))).thenReturn(25L);
        when(jdbc.queryForList(anyString(),any(SqlParameterSource.class))).thenReturn(List.of());
        when(jdbc.queryForMap(anyString(),anyMap())).thenReturn(Map.of("total",25L));
    }
    @ParameterizedTest @ValueSource(strings={"categorias","marcas-vehiculos","modelos-vehiculos","proveedores","productos","usuarios","stocks","ordenes","pagos","compatibilidades","movimientos"})
    void todosLosListadosLimitanFilasEnBaseDeDatos(String recurso){
        var pagina=service.listar(recurso,2,10,Map.of("productoId",UUID.randomUUID().toString()));
        assertEquals(25,pagina.total());assertEquals(3,pagina.paginas());assertEquals(2,pagina.pagina());
        var sql=ArgumentCaptor.forClass(String.class);var params=ArgumentCaptor.forClass(SqlParameterSource.class);
        verify(jdbc).queryForList(sql.capture(),params.capture());
        assertTrue(sql.getValue().contains("limit :limite offset :offset"));
        assertTrue(sql.getValue().contains(",t.id"));
        assertEquals(10,params.getValue().getValue("limite"));assertEquals(20,params.getValue().getValue("offset"));
        if(recurso.equals("usuarios"))assertFalse(sql.getValue().contains("contrasena"));
    }
    @Test void ultimaPaginaSeAjustaAlEliminarFilas(){
        when(jdbc.queryForObject(anyString(),any(SqlParameterSource.class),eq(Long.class))).thenReturn(10L);
        var pagina=service.listar("categorias",1,10,Map.of());assertEquals(0,pagina.pagina());assertEquals(1,pagina.paginas());
    }
    @Test void listadoVacioTieneConteoCero(){
        when(jdbc.queryForObject(anyString(),any(SqlParameterSource.class),eq(Long.class))).thenReturn(0L);
        var p=service.listar("categorias",4,10,Map.of());assertEquals(0,p.total());assertEquals(0,p.pagina());assertEquals(0,p.paginas());
    }
    @Test void busquedaEscapaComodinesYUsaParametros(){
        service.listar("proveedores",0,10,Map.of("q","Áceite_%' OR true --"));
        var sql=ArgumentCaptor.forClass(String.class);var params=ArgumentCaptor.forClass(SqlParameterSource.class);
        verify(jdbc).queryForList(sql.capture(),params.capture());
        assertFalse(sql.getValue().contains("OR true"));assertEquals("%aceite!_!%' or true --%",params.getValue().getValue("q"));
    }
    @Test void filtrosDeUsuariosSeAplicanAntesDeContarYPaginar(){
        service.listar("usuarios",0,10,Map.of("rol","EMPLEADO","estado","activo","orden","nombre"));
        var sql=ArgumentCaptor.forClass(String.class);
        verify(jdbc).queryForObject(sql.capture(),any(SqlParameterSource.class),eq(Long.class));
        assertTrue(sql.getValue().contains("t.rol=:rol"));assertTrue(sql.getValue().contains("t.activo=:activo"));
    }
    @Test void fechaFinalIncluyeElDiaCompleto(){
        service.listar("pagos",0,10,Map.of("desde","2026-12-01","hasta","2026-12-06"));
        var params=ArgumentCaptor.forClass(SqlParameterSource.class);
        verify(jdbc).queryForList(anyString(),params.capture());
        assertEquals(java.time.LocalDateTime.parse("2026-12-07T00:00:00"),params.getValue().getValue("hasta"));
    }
    @Test void rechazaParametrosInvalidosSinConsultar(){
        assertThrows(BusinessException.class,()->service.listar("categorias",-1,10,Map.of()));
        assertThrows(BusinessException.class,()->service.listar("categorias",0,101,Map.of()));
        assertThrows(BusinessException.class,()->service.listar("movimientos",0,10,Map.of("productoId","")));
        assertThrows(BusinessException.class,()->service.listar("pagos",0,10,Map.of("desde","2026-12-06","hasta","2026-12-01")));
        assertThrows(BusinessException.class,()->service.listar("usuarios",0,10,Map.of("rol","DESCONOCIDO")));
        verifyNoInteractions(jdbc);
    }
}
