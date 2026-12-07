package com.autopartes.model;

import com.autopartes.exception.BusinessException;
import java.util.List;
import java.util.Map;

public final class MaquinaEstados<E extends Enum<E>> {
    private final Map<E,List<E>> transiciones;
    public MaquinaEstados(Map<E,List<E>> transiciones) {
        this.transiciones=transiciones.entrySet().stream().collect(java.util.stream.Collectors.toUnmodifiableMap(Map.Entry::getKey,e->List.copyOf(e.getValue())));
    }
    public List<E> destinos(E estado) { return estado==null?List.of():transiciones.getOrDefault(estado,List.of()); }
    public boolean validar(E actual,E destino) {
        if(actual==null||destino==null)throw new BusinessException("Selecciona un estado válido.");
        if(actual==destino)return false;
        if(!destinos(actual).contains(destino))throw new BusinessException("No se puede pasar de "+actual+" a "+destino+".");
        return true;
    }
}
