import { ListadoAdmin } from '../../../_helpers/listado-admin';
import { AdminPaginacion } from '../../../_shared/componentes/admin-paginacion/admin-paginacion';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, DestroyRef, ElementRef, inject, OnInit, signal, viewChild } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { toast } from 'ngx-sonner';
import { finalize, Subscription } from 'rxjs';
import { OrdenService } from '../../../_services/orden';
import { EstadoOrden } from '../../../models/estado-orden';
import { Orden } from '../../../models/orden.interface';

type AccionPedido = 'detalle' | 'editar' | 'cancelar';

const NOMBRES_ESTADO: Record<EstadoOrden, string> = {
  PENDIENTE: 'Pendiente',
  PAGADO: 'Pagado',
  EN_PREPARACION: 'En preparación',
  ENVIADO: 'Enviado',
  ENTREGADO: 'Entregado',
  CANCELADO: 'Cancelado',
};

@Component({
  selector: 'app-pedidos-page',
  standalone: true,
  imports: [AdminPaginacion, CurrencyPipe, DatePipe, FormsModule],
  templateUrl: './pedidos.html',
  styleUrl: './pedidos.css',
})
export class PedidosAdminPage implements OnInit {
  readonly listado = new ListadoAdmin<Orden>('ordenes',filas=>this.pedidos.set(filas));
  protected filtrar(demora=0) { this.listado.filtrar({q:this.busqueda(),estado:this.filtroEstado()},demora); }
  private readonly ordenes = inject(OrdenService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly dialogo = viewChild.required<ElementRef<HTMLDialogElement>>('dialogo');
  private solicitudDetalle?: Subscription;

  protected readonly nombresEstado = NOMBRES_ESTADO;
  protected readonly estados = Object.keys(NOMBRES_ESTADO) as EstadoOrden[];
  protected readonly estadosEditables = computed<readonly EstadoOrden[]>(() => (this.detalle()?.estadosPermitidos || []).filter(estado => estado !== 'CANCELADO'));
  protected puedeEditar(pedido: Orden): boolean { return (pedido.estadosPermitidos || []).some(estado => estado !== 'CANCELADO'); }
  protected puedeCancelar(pedido: Orden): boolean { return pedido.estadosPermitidos?.includes('CANCELADO') || false; }
  protected readonly pedidos = signal<Orden[]>([]);
  protected readonly busqueda = signal('');
  protected readonly filtroEstado = signal<EstadoOrden | ''>('');
  protected readonly cargando = this.listado.cargando;
  protected readonly error = this.listado.error;

  protected readonly accion = signal<AccionPedido>('detalle');
  private readonly pedidoId = signal('');
  protected readonly detalle = signal<Orden | null>(null);
  protected readonly estadoNuevo = signal<EstadoOrden | ''>('');
  protected readonly errorDetalle = signal('');
  protected readonly errorAccion = signal('');
  protected readonly procesando = signal(false);

  protected readonly pendientes = computed(() => this.listado.resumen()['pendientes'] || 0);
  protected readonly visibles = computed(() => this.pedidos());

  ngOnInit(): void {
    this.cargar();
  }

  protected cargar(): void { this.listado.cargar(); }

  protected abrir(accion: AccionPedido, pedido: Orden): void {
    if (accion === 'editar' && !this.puedeEditar(pedido) || accion === 'cancelar' && !this.puedeCancelar(pedido)) return;
    this.accion.set(accion);
    this.pedidoId.set(pedido.id);
    this.cargarDetalle();
    this.dialogo().nativeElement.showModal();
  }

  protected cargarDetalle(): void {
    this.solicitudDetalle?.unsubscribe();
    this.detalle.set(null);
    this.errorDetalle.set('');
    this.errorAccion.set('');
    this.solicitudDetalle = this.ordenes.obtener(this.pedidoId()).pipe(
      takeUntilDestroyed(this.destroyRef),
    ).subscribe({
      next: pedido => {
        this.detalle.set(pedido);
        this.estadoNuevo.set('');
        this.actualizarFila(pedido);
      },
      error: error => this.errorDetalle.set(mensajeError(error, 'No se pudo consultar el pedido.')),
    });
  }

  protected cerrar(evento?: Event): void {
    evento?.preventDefault();
    if (this.procesando()) return;

    this.solicitudDetalle?.unsubscribe();
    this.dialogo().nativeElement.close();
  }

  protected guardar(): void {
    const pedido = this.detalle();
    const accion = this.accion();
    if (this.procesando() || !pedido || pedido.estado === 'CANCELADO' || accion === 'detalle') return;

    const estado = accion === 'cancelar' ? 'CANCELADO' : this.estadoNuevo();
    if (!estado || !pedido.estadosPermitidos?.includes(estado) || (accion === 'editar' && !this.estadosEditables().includes(estado))) return;

    this.procesando.set(true);
    this.errorAccion.set('');
    this.ordenes.actualizarEstado(pedido.id, estado).pipe(
      takeUntilDestroyed(this.destroyRef),
      finalize(() => this.procesando.set(false)),
    ).subscribe({
      next: actualizado => {
        this.actualizarFila(actualizado);
        this.dialogo().nativeElement.close();
        this.listado.cargar(); toast.success(accion === 'cancelar' ? 'Pedido cancelado.' : 'Estado del pedido actualizado.');
      },
      error: error => this.errorAccion.set(mensajeError(error, 'No se pudo guardar el estado del pedido.')),
    });
  }

  private actualizarFila(pedido: Orden): void {
    this.pedidos.update(pedidos => pedidos.map(item => item.id === pedido.id ? pedido : item));
  }
}

function mensajeError(error: unknown, alternativa: string): string {
  if (error instanceof HttpErrorResponse) {
    if (typeof error.error?.message === 'string') return error.error.message;
    if (error.status === 403) return 'Tu cuenta no tiene permiso para realizar esta acción.';
    return alternativa;
  }
  return error instanceof Error ? error.message : alternativa;
}
