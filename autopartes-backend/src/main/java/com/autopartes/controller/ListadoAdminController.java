package com.autopartes.controller;

import com.autopartes.dto.ApiResponse;
import com.autopartes.model.*;
import com.autopartes.service.ListadoAdminService;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/administracion/listados")
@io.swagger.v3.oas.annotations.tags.Tag(name="Listados paginados de administración")
public class ListadoAdminController {
    private final ListadoAdminService service;
    public ListadoAdminController(ListadoAdminService service){this.service=service;}

    @GetMapping("/{recurso}")
    public ApiResponse<ListadoAdminService.Pagina> listar(@PathVariable String recurso,
            @RequestParam(defaultValue="0") int pagina,@RequestParam(defaultValue="10") int tamano,
            @RequestParam Map<String,String> filtros,Authentication usuario) {
        var permiso=service.permiso(recurso);
        boolean autorizado=usuario!=null&&usuario.getAuthorities().stream().anyMatch(a->{
            try{return PermisosRol.puede(Rol.valueOf(a.getAuthority().replaceFirst("^ROLE_","")),permiso);}
            catch(IllegalArgumentException ex){return false;}
        });
        if(!autorizado)throw new AccessDeniedException("No tienes permiso para consultar este listado.");
        return ApiResponse.ok(service.listar(recurso,pagina,tamano,filtros));
    }
}
