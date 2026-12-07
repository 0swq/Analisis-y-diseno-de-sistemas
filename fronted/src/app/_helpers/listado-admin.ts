import { DestroyRef, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Subscription, finalize } from 'rxjs';
import { environment } from '../../environments/environment';
import { ApiResponse } from '../models/auth.interface';

export interface PaginaAdmin<T> {
  contenido: T[]; total: number; paginas: number; pagina: number; tamano: number;
  resumen: Record<string, any>;
}

export class ListadoAdmin<T> {
  private readonly http = inject(HttpClient);
  private readonly destroy = inject(DestroyRef);
  private solicitud?: Subscription;
  private temporizador?: ReturnType<typeof setTimeout>;
  private filtros: Record<string, string> = {};
  readonly pagina = signal(1);
  readonly tamano = signal(10);
  readonly total = signal(0);
  readonly paginas = signal(1);
  readonly resumen = signal<Record<string, any>>({});
  readonly cargando = signal(false);
  readonly error = signal('');
  constructor(readonly recurso: string, private recibir: (filas: T[]) => void) {
    this.destroy.onDestroy(() => { clearTimeout(this.temporizador); this.solicitud?.unsubscribe(); });
  }
  filtrar(filtros: Record<string, string>, demora = 0): void {
    this.filtros = filtros; this.pagina.set(1);
    clearTimeout(this.temporizador);
    this.solicitud?.unsubscribe();
    if (demora) this.temporizador = setTimeout(() => this.cargar(), demora);
    else this.cargar();
  }
  cargar(): void {
    clearTimeout(this.temporizador);
    this.solicitud?.unsubscribe(); this.cargando.set(true); this.error.set('');
    this.solicitud = this.http.get<ApiResponse<PaginaAdmin<T>>>(`${environment.apiUrl}/administracion/listados/${this.recurso}`, {
      params: { ...this.filtros, pagina: this.pagina() - 1, tamano: this.tamano() },
    }).pipe(finalize(() => this.cargando.set(false))).subscribe({
      next: r => {
        if (!r.success || !r.data || !Array.isArray(r.data.contenido)) { this.error.set(r.message || 'No se pudo leer el listado.'); return; }
        this.total.set(r.data.total); this.paginas.set(Math.max(1, r.data.paginas));
        this.pagina.set(r.data.pagina + 1); this.resumen.set(r.data.resumen || {}); this.recibir(r.data.contenido);
      },
      error: e => this.error.set(e.status === 403 ? 'No tienes permiso para consultar este listado.' : e.error?.message || 'No pudimos cargar los registros. Vuelve a intentarlo.'),
    });
  }
  irPagina(pagina: number): void {
    if (this.cargando() || pagina < 1 || pagina > this.paginas()) return;
    this.pagina.set(pagina); this.cargar();
  }
  cambiarTamano(tamano: number): void {
    if (![10,20,50].includes(tamano)) return;
    this.tamano.set(tamano); this.pagina.set(1); this.cargar();
  }
}
