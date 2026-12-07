package com.autopartes.service;

import com.autopartes.exception.BusinessException;
import com.autopartes.model.*;
import com.autopartes.repository.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;

class ItemCarritoServiceTest {
    @Test void cantidadAusenteEsErrorDeValidacionYNoModificaCarrito() {
        var items=mock(ItemCarritoRepository.class);
        var carritos=mock(CarritoRepository.class);
        var productos=mock(ProductoRepository.class);
        var stocks=mock(StockRepository.class);
        var service=new ItemCarritoService(items,carritos,productos,stocks);
        var carrito=new Carrito(); carrito.setId(UUID.randomUUID());
        var item=new ItemCarrito(); item.setId(UUID.randomUUID()); item.setCarrito(carrito);
        when(items.buscarPorId(item.getId())).thenReturn(Optional.of(item));
        assertThrows(BusinessException.class,()->service.actualizarCantidad(carrito.getId(),item.getId(),null));
        verify(items,never()).guardar(any()); verifyNoInteractions(stocks,carritos);
    }
}
