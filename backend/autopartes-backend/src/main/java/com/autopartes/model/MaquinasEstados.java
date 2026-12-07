package com.autopartes.model;

import java.util.List;
import java.util.Map;

public final class MaquinasEstados {
    private MaquinasEstados() {}
    public static final MaquinaEstados<EstadoOrden> PEDIDOS=new MaquinaEstados<>(Map.of(
        EstadoOrden.PENDIENTE,List.of(EstadoOrden.PAGADO,EstadoOrden.CANCELADO),
        EstadoOrden.PAGADO,List.of(EstadoOrden.EN_PREPARACION,EstadoOrden.CANCELADO),
        EstadoOrden.EN_PREPARACION,List.of(EstadoOrden.ENVIADO,EstadoOrden.CANCELADO),
        EstadoOrden.ENVIADO,List.of(EstadoOrden.ENTREGADO),
        EstadoOrden.ENTREGADO,List.of(),
        EstadoOrden.CANCELADO,List.of()
    ));
    public static final MaquinaEstados<EstadoPago> PAGOS=new MaquinaEstados<>(Map.of(
        EstadoPago.PENDIENTE,List.of(EstadoPago.APROBADO,EstadoPago.RECHAZADO),
        EstadoPago.RECHAZADO,List.of(EstadoPago.PENDIENTE),
        EstadoPago.APROBADO,List.of(EstadoPago.REEMBOLSADO),
        EstadoPago.REEMBOLSADO,List.of()
    ));
    public static List<EstadoOrden> gestionPedido(EstadoOrden estado) {
        return PEDIDOS.destinos(estado).stream().filter(e->e!=EstadoOrden.PAGADO).toList();
    }
}
