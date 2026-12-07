package com.autopartes.controller;

import com.autopartes.dto.ApiResponse;
import com.autopartes.service.InicioService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/inicio")
@io.swagger.v3.oas.annotations.tags.Tag(name="Inicio de la tienda")
public class InicioController {
    private final InicioService service;
    public InicioController(InicioService service) { this.service=service; }
    @GetMapping
    public ApiResponse<InicioService.Contenido> obtener() { return ApiResponse.ok(service.obtener()); }
}
