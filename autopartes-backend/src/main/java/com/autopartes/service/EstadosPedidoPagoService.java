package com.autopartes.service;

import com.autopartes.exception.*;
import com.autopartes.model.*;
import com.autopartes.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class EstadosPedidoPagoService {
    private final OrdenRepository ordenes;
    private final PagoRepository pagos;
    private final ItemOrdenRepository items;
    private final StockService stock;
    public EstadosPedidoPagoService(OrdenRepository ordenes,PagoRepository pagos,ItemOrdenRepository items,StockService stock) {
        this.ordenes=ordenes;this.pagos=pagos;this.items=items;this.stock=stock;
    }

    @Transactional
    public Orden cambiarOrden(UUID id,EstadoOrden nuevo) {
        Orden orden=ordenes.bloquearPorId(id).orElseThrow(()->new ResourceNotFoundException("Pedido no encontrado"));
        if(!MaquinasEstados.PEDIDOS.validar(orden.getEstado(),nuevo))return orden;
        Pago pago=pagos.bloquearPorOrden(id).orElse(null);
        if(nuevo!=EstadoOrden.CANCELADO&&(pago==null||pago.getEstado()!=EstadoPago.APROBADO))
            throw new BusinessException("El pedido necesita un pago aprobado para avanzar.");
        return aplicarOrden(orden,nuevo);
    }

    @Transactional
    public Pago cambiarPago(UUID id,EstadoPago nuevo) {
        UUID ordenId=pagos.buscarOrdenId(id).orElseThrow(()->new ResourceNotFoundException("Pago no encontrado"));
        Orden orden=ordenes.bloquearPorId(ordenId).orElseThrow(()->new ResourceNotFoundException("Pedido no encontrado"));
        Pago pago=pagos.bloquearPorId(id).orElseThrow(()->new ResourceNotFoundException("Pago no encontrado"));
        if(!MaquinasEstados.PAGOS.validar(pago.getEstado(),nuevo))return pago;
        if(nuevo==EstadoPago.REEMBOLSADO) {
            if(orden.getEstado()!=EstadoOrden.CANCELADO)
                throw new BusinessException("Cancela el pedido antes de registrar el reembolso.");
        } else if(orden.getEstado()!=EstadoOrden.PENDIENTE) {
            throw new BusinessException("El pedido ya no admite intentos de pago.");
        }
        if(nuevo==EstadoPago.APROBADO) {
            if(pago.getMonto()==null||orden.getTotal()==null||pago.getMonto().compareTo(orden.getTotal())!=0
                    ||!Objects.toString(pago.getMoneda(),"PEN").equals(Objects.toString(orden.getMoneda(),"PEN")))
                throw new BusinessException("El importe y la moneda del pago deben coincidir con el pedido.");
            MaquinasEstados.PEDIDOS.validar(orden.getEstado(),EstadoOrden.PAGADO);
        }
        pago.setEstado(nuevo);
        pagos.guardar(pago);
        if(nuevo==EstadoPago.APROBADO)aplicarOrden(orden,EstadoOrden.PAGADO);
        return pago;
    }

    private Orden aplicarOrden(Orden orden,EstadoOrden nuevo) {
        if(nuevo==EstadoOrden.CANCELADO) {
            var lineas=new ArrayList<>(items.buscarPorOrden(orden.getId()));
            lineas.sort(Comparator.comparing(i->i.getProductoId().toString()));
            for(ItemOrden item:lineas)stock.registrarEntradaAutomatica(item.getProductoId(),item.getCantidad(),orden.getNumeroOrden());
        }
        orden.setEstado(nuevo);orden.setFechaActualizacion(LocalDateTime.now());
        return ordenes.guardar(orden);
    }
}
