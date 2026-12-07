package com.autopartes.model;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Fuente única de verdad de los permisos por rol.
 *
 * <p>CLIENTE solo consume. EMPLEADO opera el backoffice. ADMIN supervisa y
 * administra, además de poder cubrir la operación. Ningún rol de gestión
 * recibe permisos de compra.</p>
 */
public final class PermisosRol {

    private static final Map<Rol, Set<Permiso>> PERMISOS;

    static {
        Map<Rol, Set<Permiso>> mapa = new EnumMap<>(Rol.class);

        mapa.put(Rol.CLIENTE, Collections.unmodifiableSet(EnumSet.of(
                Permiso.TIENDA_VER,
                Permiso.CARRITO_GESTIONAR,
                Permiso.PEDIDO_CREAR,
                Permiso.PEDIDO_PROPIO_VER,
                Permiso.PERFIL_PROPIO)));

        mapa.put(Rol.EMPLEADO, Collections.unmodifiableSet(EnumSet.of(
                Permiso.TIENDA_VER,
                Permiso.PERFIL_PROPIO,
                Permiso.PRODUCTO_GESTIONAR,
                Permiso.STOCK_GESTIONAR,
                Permiso.PEDIDO_GESTIONAR,
                Permiso.PAGO_GESTIONAR,
                Permiso.IMAGEN_GESTIONAR)));

        mapa.put(Rol.ADMIN, Collections.unmodifiableSet(EnumSet.of(
                Permiso.TIENDA_VER,
                Permiso.PERFIL_PROPIO,
                Permiso.PRODUCTO_GESTIONAR,
                Permiso.STOCK_GESTIONAR,
                Permiso.PEDIDO_GESTIONAR,
                Permiso.PAGO_GESTIONAR,
                Permiso.IMAGEN_GESTIONAR,
                Permiso.USUARIO_GESTIONAR,
                Permiso.REPORTE_VER,
                Permiso.PARAMETRO_EDITAR)));

        PERMISOS = Collections.unmodifiableMap(mapa);
    }

    private PermisosRol() {
    }

    public static boolean puede(Rol rol, Permiso permiso) {
        return rol != null && PERMISOS.getOrDefault(rol, Set.of()).contains(permiso);
    }

    public static Set<Permiso> de(Rol rol) {
        return PERMISOS.getOrDefault(rol, Set.of());
    }
}
