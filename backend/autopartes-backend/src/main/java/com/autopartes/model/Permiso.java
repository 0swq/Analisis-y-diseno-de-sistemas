package com.autopartes.model;

/**
 * Capacidades declarativas del sistema. Cada rol recibe un conjunto explícito
 * en {@link PermisosRol}; no se usan herencias implícitas entre roles.
 */
public enum Permiso {
    TIENDA_VER,
    CARRITO_GESTIONAR,
    PEDIDO_CREAR,
    PEDIDO_PROPIO_VER,
    PERFIL_PROPIO,
    PRODUCTO_GESTIONAR,
    STOCK_GESTIONAR,
    PEDIDO_GESTIONAR,
    PAGO_GESTIONAR,
    IMAGEN_GESTIONAR,
    USUARIO_GESTIONAR,
    REPORTE_VER,
    PARAMETRO_EDITAR
}
