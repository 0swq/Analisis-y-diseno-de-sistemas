package com.autopartes.model;

public enum Rol {
    ADMIN(Ambito.GESTION),
    EMPLEADO(Ambito.GESTION),
    CLIENTE(Ambito.TIENDA);

    private final Ambito ambito;

    Rol(Ambito ambito) {
        this.ambito = ambito;
    }

    public Ambito getAmbito() {
        return ambito;
    }

    public boolean esGestion() {
        return ambito == Ambito.GESTION;
    }

    /**
     * Solo los roles del ámbito TIENDA pueden comprar. La compra no se hereda
     * por jerarquía: un ADMIN o EMPLEADO nunca puede usar el carrito ni generar pedidos.
     */
    public boolean puedeComprar() {
        return ambito == Ambito.TIENDA;
    }
}
