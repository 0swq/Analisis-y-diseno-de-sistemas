import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { afterEach, describe, expect, it } from 'vitest';
import { environment } from '../../../environments/environment';
import { CategoriasPage } from './categorias/categorias';
import { MarcasPage } from './marcas/marcas';
import { ModelosPage } from './modelos/modelos';
import { PagosAdminPage } from './pagos/pagos';
import { CompatibilidadesPage } from './compatibilidades/compatibilidades';

describe('Paginadores del panel',()=>{
 let http:HttpTestingController;
 afterEach(()=>http.verify());
 it.each([
  [CategoriasPage,'categorias'],[MarcasPage,'marcas-vehiculos'],[ModelosPage,'modelos-vehiculos'],[PagosAdminPage,'pagos'],
 ] as const)('navega por la API desde %s', (component,recurso)=>{
  TestBed.configureTestingModule({imports:[component],providers:[provideHttpClient(),provideHttpClientTesting()]});
  http=TestBed.inject(HttpTestingController);const fixture=TestBed.createComponent(component as any);fixture.detectChanges();
  if(recurso==='modelos-vehiculos')http.expectOne(`${environment.apiUrl}/marcas-vehiculos`).flush({success:true,data:[]});
  const url=`${environment.apiUrl}/administracion/listados/${recurso}`;
  const fila={id:'fila-1',nombre:'Filtro',razonSocial:'Proveedor',activo:true,estado:'APROBADO',monto:10,moneda:'PEN',ordenId:'orden',marcaId:'marca'};
  http.expectOne(r=>r.url===url).flush({success:true,data:{contenido:[fila],total:25,paginas:3,pagina:0,tamano:10,resumen:{total:25,activos:20}}});fixture.detectChanges();
  const siguiente=fixture.nativeElement.querySelector('app-admin-paginacion button[aria-label="Página siguiente"]');expect(siguiente).toBeTruthy();siguiente.click();
  const req=http.expectOne(r=>r.url===url);expect(req.request.params.get('pagina')).toBe('1');req.flush({success:true,data:{contenido:[{...fila,id:'fila-2'}],total:25,paginas:3,pagina:1,tamano:10,resumen:{total:25,activos:20}}});fixture.detectChanges();
  expect(fixture.nativeElement.querySelector('app-admin-paginacion').textContent).toContain('2 / 3');
 });
 it('pagina productos y compatibilidades con estados independientes',()=>{
  TestBed.configureTestingModule({imports:[CompatibilidadesPage],providers:[provideHttpClient(),provideHttpClientTesting()]});http=TestBed.inject(HttpTestingController);
  const fixture=TestBed.createComponent(CompatibilidadesPage);fixture.detectChanges();
  for(const recurso of ['modelos-vehiculos','marcas-vehiculos'])http.expectOne(`${environment.apiUrl}/${recurso}`).flush({success:true,data:[]});fixture.detectChanges();
  const page=fixture.componentInstance;const dialog=fixture.nativeElement.querySelector('#selector')||fixture.nativeElement.querySelector('dialog');dialog.showModal=()=>{};dialog.close=()=>{};
  page.abrirSelector();const producto={id:'producto-1',nombre:'Filtro',sku:'F-1',activo:true};
  http.expectOne(r=>r.url.endsWith('/listados/productos')).flush({success:true,data:{contenido:[producto],total:25,paginas:3,pagina:0,tamano:10,resumen:{}}});
  page.seleccionar(producto as any);const req=http.expectOne(r=>r.url.endsWith('/listados/compatibilidades'));expect(req.request.params.get('productoId')).toBe(producto.id);
  req.flush({success:true,data:{contenido:[],total:0,paginas:0,pagina:0,tamano:10,resumen:{}}});
  expect(page.selectorProductos.total()).toBe(25);expect(page.listado.total()).toBe(0);
 });
});
