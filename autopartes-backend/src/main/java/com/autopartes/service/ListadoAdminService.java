package com.autopartes.service;

import com.autopartes.exception.BusinessException;
import com.autopartes.exception.ResourceNotFoundException;
import com.autopartes.model.Permiso;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.sql.Timestamp;
import java.text.Normalizer;
import java.time.LocalDate;
import java.util.*;

@Service
public class ListadoAdminService {
    private final NamedParameterJdbcTemplate jdbc;
    public ListadoAdminService(NamedParameterJdbcTemplate jdbc) { this.jdbc=jdbc; }

    public record Pagina(List<Map<String,Object>> contenido,long total,int paginas,int pagina,int tamano,Map<String,Object> resumen) {}
    private record Consulta(String tabla,String columnas,String busqueda,String orden,String resumen,Permiso permiso) {}

    private static String columnas(String nombres) {
        var columnas=new ArrayList<String>();
        for(String campo:nombres.split(",")) {
            StringBuilder alias=new StringBuilder(); boolean mayuscula=false;
            for(char c:campo.toCharArray()) { if(c=='_')mayuscula=true; else {alias.append(mayuscula?Character.toUpperCase(c):c);mayuscula=false;} }
            columnas.add("t."+campo+" as \""+alias+"\"");
        }
        return String.join(",",columnas);
    }

    private Consulta consulta(String recurso) {
        String activos="count(*) as total,count(*) filter(where t.activo) as activos";
        return switch(recurso) {
            case "categorias" -> new Consulta("categoria t",columnas("id,nombre,descripcion,activo"),"t.nombre,t.descripcion","t.nombre",activos,Permiso.PRODUCTO_GESTIONAR);
            case "marcas-vehiculos" -> new Consulta("marca_vehiculo t",columnas("id,nombre,pais_origen,imagen_url,activo")+",(select count(*) from modelo_vehiculo m where m.marca_id=t.id) as \"cantidadModelos\"","t.nombre,t.pais_origen","t.nombre",activos+",(select count(*) from modelo_vehiculo) as modelos",Permiso.PRODUCTO_GESTIONAR);
            case "modelos-vehiculos" -> new Consulta("modelo_vehiculo t join marca_vehiculo m on m.id=t.marca_id",columnas("id,nombre,marca_id,tipo_vehiculo,imagen_url,activo")+",m.nombre as \"marcaNombre\"","t.nombre,m.nombre,t.tipo_vehiculo","t.nombre",activos+",(select count(*) from marca_vehiculo) as marcas",Permiso.PRODUCTO_GESTIONAR);
            case "proveedores" -> new Consulta("proveedor t",columnas("id,ruc,razon_social,contacto_nombre,telefono,correo,direccion,activo"),"t.razon_social,t.ruc,t.contacto_nombre,t.telefono,t.correo","t.razon_social",activos,Permiso.PRODUCTO_GESTIONAR);
            case "productos" -> new Consulta("producto t",columnas("id,sku,nombre,descripcion,precio,precio_promocional,imagen_url,activo,proveedor_id"),"t.nombre,t.sku,t.descripcion","t.nombre",activos,Permiso.PRODUCTO_GESTIONAR);
            case "usuarios" -> new Consulta("usuario t",columnas("id,correo,nombre,apellido,telefono,direccion,foto_perfil_url,rol,activo,correo_verificado,correo_pendiente,fecha_creacion,fecha_actualizacion"),"t.nombre,t.apellido,concat_ws(' ',t.nombre,t.apellido),t.correo,t.telefono","t.fecha_creacion desc",activos+",count(*) filter(where t.rol in ('ADMIN','EMPLEADO')) as equipo,count(*) filter(where t.rol='CLIENTE') as clientes",Permiso.USUARIO_GESTIONAR);
            case "stocks" -> new Consulta("stock t join producto p on p.id=t.producto_id",columnas("id,producto_id,cantidad,stock_minimo,ubicacion_almacen,fecha_actualizacion")+",p.nombre as \"productoNombre\",p.sku as \"productoSku\",p.imagen_url as \"productoImagen\"","p.nombre,p.sku,t.ubicacion_almacen","p.nombre","count(*) as total,count(*) filter(where t.cantidad=0) as agotados,count(*) filter(where t.stock_minimo is not null and t.cantidad<=t.stock_minimo) as bajos",Permiso.STOCK_GESTIONAR);
            case "ordenes" -> new Consulta("orden t",columnas("id,numero_orden,usuario_id,estado,subtotal,igv,total,moneda,direccion_entrega,telefono_contacto,notas,fecha_creacion,fecha_actualizacion"),"t.numero_orden,t.direccion_entrega,t.telefono_contacto","t.fecha_creacion desc","count(*) as total,count(*) filter(where t.estado='PENDIENTE') as pendientes",Permiso.PEDIDO_GESTIONAR);
            case "pagos" -> new Consulta("pago t join orden o on o.id=t.orden_id",columnas("id,orden_id,monto,moneda,estado,metodo_pago,fecha_creacion")+",o.numero_orden as \"numeroOrden\"","cast(t.id as text),o.numero_orden,t.metodo_pago","t.fecha_creacion desc","count(*) as total,count(*) filter(where t.estado='APROBADO') as aprobados,count(*) filter(where t.estado='PENDIENTE') as pendientes",Permiso.PAGO_GESTIONAR);
            case "compatibilidades" -> new Consulta("compatibilidad_vehiculo t join modelo_vehiculo m on m.id=t.modelo_vehiculo_id",columnas("id,producto_id,modelo_vehiculo_id,anio_inicio,anio_fin,motor,notas"),"m.nombre,t.motor,t.notas","m.nombre,t.anio_inicio","count(*) as total",Permiso.PRODUCTO_GESTIONAR);
            case "movimientos" -> new Consulta("movimiento_stock t",columnas("id,producto_id,tipo,cantidad,stock_anterior,stock_nuevo,motivo,referencia,fecha"),"t.motivo,t.referencia","t.fecha desc","count(*) as total",Permiso.STOCK_GESTIONAR);
            default -> throw new ResourceNotFoundException("Listado no encontrado");
        };
    }

    public Permiso permiso(String recurso) { return consulta(recurso).permiso(); }

    @Transactional(readOnly=true, isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public Pagina listar(String recurso,int pagina,int tamano,Map<String,String> filtros) {
        Consulta c=consulta(recurso);
        if(pagina<0||pagina>1000000||tamano<1||tamano>100)throw new BusinessException("La página debe ser positiva y el tamaño debe estar entre 1 y 100.");
        String q=filtros.getOrDefault("q","").trim();
        if(q.length()>200)throw new BusinessException("La búsqueda admite hasta 200 caracteres.");
        var params=new MapSqlParameterSource(); var condiciones=new ArrayList<String>();
        if(!q.isEmpty()) {
            q=Normalizer.normalize(q,Normalizer.Form.NFD).replaceAll("\\p{M}","").toLowerCase(Locale.ROOT);
            condiciones.add("translate(lower(concat_ws(' ',"+c.busqueda()+")),'áéíóúüñ','aeiouun') like :q escape '!'");
            params.addValue("q","%"+q.replace("!","!!").replace("%","!%").replace("_","!_")+"%");
        }
        String estado=filtros.getOrDefault("estado","");
        if(!estado.isBlank()) {
            if(recurso.equals("stocks")) condiciones.add(switch(estado) {
                case "todos" -> "true";
                case "agotado" -> "t.cantidad=0";
                case "bajo" -> "t.stock_minimo is not null and t.cantidad<=t.stock_minimo";
                case "sin-minimo" -> "t.stock_minimo is null";
                case "disponible" -> "t.cantidad>0 and t.stock_minimo is not null and t.cantidad>t.stock_minimo";
                default -> throw new BusinessException("Estado de stock inválido");
            });
            else if(recurso.equals("pagos")||recurso.equals("ordenes")) {
                try { if(recurso.equals("pagos"))com.autopartes.model.EstadoPago.valueOf(estado);else com.autopartes.model.EstadoOrden.valueOf(estado); }
                catch(IllegalArgumentException ex){throw new BusinessException("Estado inválido");}
                condiciones.add("t.estado=:estado"); params.addValue("estado",estado);
            } else {
                if(!Set.of("activo","inactivo").contains(estado))throw new BusinessException("Estado inválido");
                condiciones.add("t.activo=:activo");params.addValue("activo",estado.equals("activo"));
            }
        }
        String rol=filtros.getOrDefault("rol","");
        if(recurso.equals("usuarios")&&!rol.isBlank()) {
            try{com.autopartes.model.Rol.valueOf(rol);}catch(IllegalArgumentException ex){throw new BusinessException("Rol inválido");}
            condiciones.add("t.rol=:rol");params.addValue("rol",rol);
        }
        agregarUuid(filtros,params,condiciones,"marcaId","t.marca_id",recurso.equals("modelos-vehiculos"));
        agregarUuid(filtros,params,condiciones,"productoId","t.producto_id",Set.of("movimientos","compatibilidades").contains(recurso));
        if(Set.of("compatibilidades","movimientos").contains(recurso)&&filtros.getOrDefault("productoId","").isBlank())throw new BusinessException("Selecciona un producto");
        LocalDate desde=fecha(filtros.get("desde")),hasta=fecha(filtros.get("hasta"));
        if(desde!=null&&hasta!=null&&desde.isAfter(hasta))throw new BusinessException("La fecha final debe ser posterior o igual a la inicial.");
        if(recurso.equals("pagos")) {
            if(desde!=null){condiciones.add("t.fecha_creacion>=:desde");params.addValue("desde",desde.atStartOfDay());}
            if(hasta!=null){condiciones.add("t.fecha_creacion<:hasta");params.addValue("hasta",hasta.plusDays(1).atStartOfDay());}
        }
        String where=condiciones.isEmpty()?"":" where "+String.join(" and ",condiciones);
        long total=Objects.requireNonNullElse(jdbc.queryForObject("select count(*) from "+c.tabla()+where,params,Long.class),0L);
        int paginas=(int)((total+tamano-1)/tamano),actual=Math.min(pagina,Math.max(0,paginas-1));
        String orden=c.orden(); String solicitado=filtros.getOrDefault("orden","");
        if(recurso.equals("usuarios")) orden=switch(solicitado){case "nombre"->"t.nombre,t.apellido";case "antiguos"->"t.fecha_creacion";case "","recientes"->c.orden();default->throw new BusinessException("Orden inválido");};
        params.addValue("limite",tamano).addValue("offset",actual*tamano);
        var filas=jdbc.queryForList("select "+c.columnas()+" from "+c.tabla()+where+" order by "+orden+",t.id limit :limite offset :offset",params);
        for(var fila:filas) {
            fila.replaceAll((k,v)->v instanceof Timestamp t?t.toLocalDateTime():v);
            if(recurso.equals("ordenes"))fila.put("estadosPermitidos",com.autopartes.model.MaquinasEstados.gestionPedido(com.autopartes.model.EstadoOrden.valueOf(fila.get("estado").toString())));
            if(recurso.equals("stocks")) {
                var producto=new LinkedHashMap<String,Object>();producto.put("id",fila.get("productoId"));producto.put("nombre",fila.remove("productoNombre"));producto.put("sku",fila.remove("productoSku"));producto.put("imagenUrl",fila.remove("productoImagen"));fila.put("producto",producto);
            }
            if(recurso.equals("modelos-vehiculos"))fila.put("marca",Map.of("id",fila.get("marcaId"),"nombre",fila.remove("marcaNombre")));
        }
        var resumen=new LinkedHashMap<>(jdbc.queryForMap("select "+c.resumen()+" from "+c.tabla(),Map.of()));
        if(recurso.equals("pagos"))resumen.put("montos",jdbc.queryForList("select coalesce(moneda,'PEN') as moneda,sum(monto) as monto from pago where estado='APROBADO' group by coalesce(moneda,'PEN')",Map.of()));
        return new Pagina(filas,total,paginas,actual,tamano,resumen);
    }

    private static LocalDate fecha(String valor) {
        if(valor==null||valor.isBlank())return null;
        try{return LocalDate.parse(valor);}catch(java.time.DateTimeException ex){throw new BusinessException("Fecha inválida");}
    }
    private static void agregarUuid(Map<String,String> filtros,MapSqlParameterSource params,List<String> condiciones,String key,String columna,boolean permitido) {
        if(!permitido||!filtros.containsKey(key)||filtros.get(key).isBlank())return;
        try{params.addValue(key,UUID.fromString(filtros.get(key)));}catch(IllegalArgumentException ex){throw new BusinessException("Identificador inválido");}
        condiciones.add(columna+"=:"+key);
    }
}
