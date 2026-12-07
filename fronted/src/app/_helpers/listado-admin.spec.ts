import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { ListadoAdmin } from './listado-admin';
import { environment } from '../../environments/environment';

describe('Listado paginado del servidor', () => {
  let http: HttpTestingController; let listado: ListadoAdmin<{id:string}>; let recibir = vi.fn<(filas: {id:string}[]) => void>();
  const url=`${environment.apiUrl}/administracion/listados/categorias`;
  beforeEach(()=>{TestBed.configureTestingModule({providers:[provideHttpClient(),provideHttpClientTesting()]});http=TestBed.inject(HttpTestingController);recibir=vi.fn<(filas: {id:string}[]) => void>();listado=TestBed.runInInjectionContext(()=>new ListadoAdmin('categorias',recibir));});
  afterEach(()=>{http.verify();vi.useRealTimers();});
  function responder(pagina=0,total=25){const req=http.expectOne(r=>r.url===url);req.flush({success:true,data:{contenido:[{id:'fila-'+pagina}],pagina,total,paginas:Math.ceil(total/listado.tamano()),tamano:listado.tamano(),resumen:{total:80}}});return req;}
  it('solicita solo la primera página y muestra conteos globales separados',()=>{listado.cargar();const req=responder();expect(req.request.params.get('pagina')).toBe('0');expect(req.request.params.get('tamano')).toBe('10');expect(recibir).toHaveBeenCalledWith([{id:'fila-0'}]);expect(listado.total()).toBe(25);expect(listado.resumen()['total']).toBe(80);});
  it('mantiene los filtros al navegar y reinicia al cambiar tamaño',()=>{listado.filtrar({q:'frenos',estado:'activo'});responder();listado.irPagina(2);let req=responder(1);expect(req.request.params.get('q')).toBe('frenos');expect(req.request.params.get('estado')).toBe('activo');expect(req.request.params.get('pagina')).toBe('1');listado.cambiarTamano(20);req=responder();expect(req.request.params.get('tamano')).toBe('20');expect(req.request.params.get('pagina')).toBe('0');});
  it('espera al escribir y cancela respuestas de búsquedas anteriores',()=>{vi.useFakeTimers();listado.filtrar({q:'ace'},300);vi.advanceTimersByTime(299);http.expectNone(url);vi.advanceTimersByTime(1);const anterior=http.expectOne(r=>r.url===url);listado.filtrar({q:'aceite'},300);expect(anterior.cancelled).toBe(true);vi.advanceTimersByTime(300);const req=responder();expect(req.request.params.get('q')).toBe('aceite');expect(recibir).toHaveBeenCalledOnce();});
  it('acepta la última página válida devuelta tras una eliminación',()=>{listado.pagina.set(3);listado.cargar();responder(1,11);expect(listado.pagina()).toBe(2);expect(listado.paginas()).toBe(2);});
  it('permite reintentar después de un fallo',()=>{listado.cargar();http.expectOne(r=>r.url===url).flush({}, {status:503,statusText:'Unavailable'});expect(listado.error()).not.toBe('');expect(listado.cargando()).toBe(false);listado.cargar();responder();expect(listado.error()).toBe('');});
  it('un resultado vacío conserva una página visual y no navega fuera del rango',()=>{listado.cargar();responder(0,0);expect(listado.paginas()).toBe(1);listado.irPagina(2);listado.irPagina(0);http.expectNone(url);});
});
