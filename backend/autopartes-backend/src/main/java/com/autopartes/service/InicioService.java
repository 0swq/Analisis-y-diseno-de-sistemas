package com.autopartes.service;

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Map;

@Service
public class InicioService {
    private final NamedParameterJdbcTemplate jdbc;
    public InicioService(NamedParameterJdbcTemplate jdbc) { this.jdbc=jdbc; }
    public record Contenido(List<Map<String,Object>> categorias,List<Map<String,Object>> productos,List<Map<String,Object>> marcas) {}

    @Transactional(readOnly=true)
    public Contenido obtener() {
        var categorias=jdbc.queryForList("""
            select c.id,c.nombre,c.descripcion,count(distinct p.id) as "cantidadProductos"
            from categoria c
            left join producto_categoria pc on pc.categoria_id=c.id
            left join producto p on p.id=pc.producto_id and p.activo=true
            where c.activo=true
            group by c.id,c.nombre,c.descripcion
            order by count(distinct p.id) desc,c.nombre,c.id limit 3
            """,Map.of());
        var productos=jdbc.queryForList("""
            select p.id,p.sku,p.nombre,p.precio,p.precio_promocional as "precioPromocional",
                p.moneda,p.imagen_url as "imagenUrl",coalesce(s.cantidad,0) as cantidad,
                (select c.nombre from producto_categoria pc join categoria c on c.id=pc.categoria_id
                 where pc.producto_id=p.id and c.activo=true order by c.nombre,c.id limit 1) as categoria
            from producto p left join stock s on s.producto_id=p.id
            where p.activo=true
            order by case when coalesce(s.cantidad,0)>0 then 0 else 1 end,p.fecha_creacion desc,p.id limit 4
            """,Map.of());
        var marcas=jdbc.queryForList("""
            select m.id,m.nombre,m.imagen_url as "imagenUrl"
            from marca_vehiculo m where m.activo=true
            order by case when exists (
                select 1 from modelo_vehiculo v join compatibilidad_vehiculo c on c.modelo_vehiculo_id=v.id
                join producto p on p.id=c.producto_id
                where v.marca_id=m.id and v.activo=true and p.activo=true
            ) then 0 else 1 end,m.nombre,m.id limit 8
            """,Map.of());
        return new Contenido(categorias,productos,marcas);
    }
}
