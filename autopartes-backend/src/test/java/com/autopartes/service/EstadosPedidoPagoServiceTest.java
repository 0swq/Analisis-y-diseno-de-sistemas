package com.autopartes.service;

import com.autopartes.exception.BusinessException;
import com.autopartes.model.*;
import com.autopartes.repository.*;
import org.junit.jupiter.api.*;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class EstadosPedidoPagoServiceTest {
    OrdenRepository ordenes; PagoRepository pagos; ItemOrdenRepository items; StockService stock;
    EstadosPedidoPagoService service; Orden orden; Pago pago; ItemOrden item;
    @BeforeEach void preparar() {
        ordenes=mock(OrdenRepository.class);pagos=mock(PagoRepository.class);items=mock(ItemOrdenRepository.class);stock=mock(StockService.class);
        service=new EstadosPedidoPagoService(ordenes,pagos,items,stock);
        orden=new Orden();orden.setId(UUID.randomUUID());orden.setNumeroOrden("ORD-PRUEBA");orden.setEstado(EstadoOrden.PENDIENTE);orden.setTotal(new BigDecimal("100.00"));orden.setMoneda("PEN");
        pago=new Pago();pago.setId(UUID.randomUUID());pago.setOrden(orden);pago.setEstado(EstadoPago.PENDIENTE);pago.setMonto(orden.getTotal());pago.setMoneda("PEN");
        var producto=new Producto();producto.setId(UUID.randomUUID());item=new ItemOrden();item.setProducto(producto);item.setCantidad(2);
        when(ordenes.bloquearPorId(orden.getId())).thenReturn(Optional.of(orden));
        when(pagos.buscarOrdenId(pago.getId())).thenReturn(Optional.of(orden.getId()));
        when(pagos.bloquearPorId(pago.getId())).thenReturn(Optional.of(pago));when(pagos.bloquearPorOrden(orden.getId())).thenReturn(Optional.of(pago));
        when(items.buscarPorOrden(orden.getId())).thenReturn(List.of(item));
        when(ordenes.guardar(any())).thenAnswer(i->i.getArgument(0));when(pagos.guardar(any())).thenAnswer(i->i.getArgument(0));
    }
    @Test void pagoAprobadoPermitePrepararEnviarYEntregarSinVolverADescontarStock() {
        service.cambiarPago(pago.getId(),EstadoPago.APROBADO);assertEquals(EstadoOrden.PAGADO,orden.getEstado());
        service.cambiarOrden(orden.getId(),EstadoOrden.EN_PREPARACION);
        service.cambiarOrden(orden.getId(),EstadoOrden.ENVIADO);
        service.cambiarOrden(orden.getId(),EstadoOrden.ENTREGADO);
        assertEquals(EstadoOrden.ENTREGADO,orden.getEstado());assertEquals(EstadoPago.APROBADO,pago.getEstado());verifyNoInteractions(stock);
        assertThrows(BusinessException.class,()->service.cambiarOrden(orden.getId(),EstadoOrden.PENDIENTE));
        assertThrows(BusinessException.class,()->service.cambiarOrden(orden.getId(),EstadoOrden.CANCELADO));
    }
    @Test void noSaltaPasosNiMarcaPagadoSinAprobacion() {
        assertThrows(BusinessException.class,()->service.cambiarOrden(orden.getId(),EstadoOrden.ENVIADO));
        assertThrows(BusinessException.class,()->service.cambiarOrden(orden.getId(),EstadoOrden.PAGADO));
        verify(ordenes,never()).guardar(any());verifyNoInteractions(stock);
    }
    @Test void cancelarRepetidamenteDevuelveStockUnaSolaVezYNoReabrePedido() {
        service.cambiarOrden(orden.getId(),EstadoOrden.CANCELADO);
        service.cambiarOrden(orden.getId(),EstadoOrden.CANCELADO);
        assertThrows(BusinessException.class,()->service.cambiarOrden(orden.getId(),EstadoOrden.PENDIENTE));
        verify(stock,times(1)).registrarEntradaAutomatica(item.getProductoId(),2,orden.getNumeroOrden());
        verify(ordenes,times(1)).guardar(orden);
    }
    @Test void noApruebaPagoDePedidoCancelado() {
        service.cambiarOrden(orden.getId(),EstadoOrden.CANCELADO);
        assertThrows(BusinessException.class,()->service.cambiarPago(pago.getId(),EstadoPago.APROBADO));
        assertEquals(EstadoPago.PENDIENTE,pago.getEstado());verify(pagos,never()).guardar(any());
    }
    @Test void rechazoPermiteReintentarSinCambiarElPedido() {
        service.cambiarPago(pago.getId(),EstadoPago.RECHAZADO);assertEquals(EstadoOrden.PENDIENTE,orden.getEstado());
        assertThrows(BusinessException.class,()->service.cambiarPago(pago.getId(),EstadoPago.APROBADO));
        service.cambiarPago(pago.getId(),EstadoPago.PENDIENTE);service.cambiarPago(pago.getId(),EstadoPago.APROBADO);
        assertEquals(EstadoOrden.PAGADO,orden.getEstado());verifyNoInteractions(stock);
    }
    @Test void cancelarUnPedidoPagadoNoAfirmaQueElDineroYaFueReembolsado() {
        service.cambiarPago(pago.getId(),EstadoPago.APROBADO);
        assertThrows(BusinessException.class,()->service.cambiarPago(pago.getId(),EstadoPago.REEMBOLSADO));
        service.cambiarOrden(orden.getId(),EstadoOrden.CANCELADO);assertEquals(EstadoPago.APROBADO,pago.getEstado());
        service.cambiarPago(pago.getId(),EstadoPago.REEMBOLSADO);service.cambiarPago(pago.getId(),EstadoPago.REEMBOLSADO);
        assertEquals(EstadoPago.REEMBOLSADO,pago.getEstado());
        assertThrows(BusinessException.class,()->service.cambiarPago(pago.getId(),EstadoPago.APROBADO));
        verify(stock,times(1)).registrarEntradaAutomatica(item.getProductoId(),2,orden.getNumeroOrden());
    }
    @Test void repetirAprobacionNoRetrocedeUnPedidoYaEnviado() {
        pago.setEstado(EstadoPago.APROBADO);orden.setEstado(EstadoOrden.ENVIADO);
        service.cambiarPago(pago.getId(),EstadoPago.APROBADO);
        assertEquals(EstadoOrden.ENVIADO,orden.getEstado());verify(pagos,never()).guardar(any());verify(ordenes,never()).guardar(any());
    }
    @Test void rechazaImporteOMonedaDiferentesSinAprobarNada() {
        pago.setMonto(BigDecimal.ONE);
        assertThrows(BusinessException.class,()->service.cambiarPago(pago.getId(),EstadoPago.APROBADO));
        pago.setMonto(orden.getTotal());pago.setMoneda("USD");
        assertThrows(BusinessException.class,()->service.cambiarPago(pago.getId(),EstadoPago.APROBADO));
        assertEquals(EstadoPago.PENDIENTE,pago.getEstado());assertEquals(EstadoOrden.PENDIENTE,orden.getEstado());
    }
    @Test void falloDeInventarioNoGuardaUnPedidoComoCancelado() {
        doThrow(new BusinessException("Stock no disponible")).when(stock).registrarEntradaAutomatica(any(),anyInt(),anyString());
        assertThrows(BusinessException.class,()->service.cambiarOrden(orden.getId(),EstadoOrden.CANCELADO));
        assertEquals(EstadoOrden.PENDIENTE,orden.getEstado());verify(ordenes,never()).guardar(any());
    }
    @Test void bloqueaPrimeroPedidoYLuegoPagoParaSerializarOperaciones() {
        service.cambiarPago(pago.getId(),EstadoPago.APROBADO);
        var secuencia=inOrder(ordenes,pagos);
        secuencia.verify(pagos).buscarOrdenId(pago.getId());secuencia.verify(ordenes).bloquearPorId(orden.getId());secuencia.verify(pagos).bloquearPorId(pago.getId());
    }
    @Test void matrizDePedidosBloqueaTodasLasTransicionesFueraDelFlujo() {
        Set<String> permitidas=Set.of("PENDIENTE>PAGADO","PENDIENTE>CANCELADO","PAGADO>EN_PREPARACION","PAGADO>CANCELADO","EN_PREPARACION>ENVIADO","EN_PREPARACION>CANCELADO","ENVIADO>ENTREGADO");
        for(var origen:EstadoOrden.values())for(var destino:EstadoOrden.values()) {
            if(origen==destino)assertFalse(MaquinasEstados.PEDIDOS.validar(origen,destino));
            else if(permitidas.contains(origen+">"+destino))assertTrue(MaquinasEstados.PEDIDOS.validar(origen,destino));
            else assertThrows(BusinessException.class,()->MaquinasEstados.PEDIDOS.validar(origen,destino),origen+">"+destino);
        }
    }
    @Test void matrizDePagosNoReviveReembolsosNiRevierteAprobaciones() {
        Set<String> permitidas=Set.of("PENDIENTE>APROBADO","PENDIENTE>RECHAZADO","RECHAZADO>PENDIENTE","APROBADO>REEMBOLSADO");
        for(var origen:EstadoPago.values())for(var destino:EstadoPago.values()) {
            if(origen==destino)assertFalse(MaquinasEstados.PAGOS.validar(origen,destino));
            else if(permitidas.contains(origen+">"+destino))assertTrue(MaquinasEstados.PAGOS.validar(origen,destino));
            else assertThrows(BusinessException.class,()->MaquinasEstados.PAGOS.validar(origen,destino));
        }
        assertThrows(BusinessException.class,()->MaquinasEstados.PAGOS.validar(EstadoPago.PENDIENTE,null));
    }
}
