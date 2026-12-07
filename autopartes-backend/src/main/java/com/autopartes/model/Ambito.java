package com.autopartes.model;

/**
 * Ámbito de uso de un rol. Separa el consumo (tienda) de la gestión (backoffice).
 * Un rol pertenece a un único ámbito y no puede operar en ambos.
 */
public enum Ambito {
    TIENDA,
    GESTION
}
