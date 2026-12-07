import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { map, timeout } from 'rxjs';
import { environment } from '../../environments/environment';
import { ApiResponse } from '../models/auth.interface';

export interface CategoriaInicio { id: string; nombre: string; descripcion?: string; cantidadProductos: number; }
export interface ProductoInicio { id: string; sku: string; nombre: string; precio: number; precioPromocional?: number; moneda?: string; imagenUrl?: string; cantidad: number; categoria?: string; }
export interface MarcaInicio { id: string; nombre: string; imagenUrl?: string; }
export interface ContenidoInicio { categorias: CategoriaInicio[]; productos: ProductoInicio[]; marcas: MarcaInicio[]; }

@Injectable({providedIn:'root'})
export class InicioService {
  private http=inject(HttpClient);
  obtener() {
    return this.http.get<ApiResponse<ContenidoInicio>>(`${environment.apiUrl}/inicio`).pipe(timeout(10000),map(r=>{
      if(!r.success||!r.data||!Array.isArray(r.data.categorias)||!Array.isArray(r.data.productos)||!Array.isArray(r.data.marcas))throw new Error('No se pudo consultar el catálogo.');
      return r.data;
    }));
  }
}
