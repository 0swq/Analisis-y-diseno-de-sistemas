import { ListadoAdmin } from '../../../_helpers/listado-admin';
import { AdminPaginacion } from '../../../_shared/componentes/admin-paginacion/admin-paginacion';
import { environment } from '../../../../environments/environment';
import { ApiResponse } from '../../../models/auth.interface';
import { DatePipe } from '@angular/common';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, computed, DestroyRef, ElementRef, inject, OnInit, signal, viewChild } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, FormControl, FormsModule, ReactiveFormsModule } from '@angular/forms';
import { toast } from 'ngx-sonner';
import { finalize, Subscription } from 'rxjs';
import { ConfiguracionStock, StockService } from '../../../_services/stock';
import { Producto } from '../../../models/producto.interface';
import { Stock } from '../../../models/stock.interface';

type FiltroStock = 'todos' | 'bajo' | 'agotado' | 'disponible' | 'sin-minimo';
type EstadoStock = Exclude<FiltroStock, 'todos'>;
type AccionStock = 'detalle' | 'editar';

const NOMBRES_ESTADO: Record<EstadoStock, string> = {
  bajo: 'En el mínimo o por debajo',
  agotado: 'Agotado',
  disponible: 'Disponible',
  'sin-minimo': 'Sin mínimo',
};

@Component({
  selector: 'app-manage-stock',
  imports: [AdminPaginacion, DatePipe, FormsModule, ReactiveFormsModule],
  templateUrl: './manage-stock.html',
  styleUrl: './manage-stock.css',
})
export class ManageStock implements OnInit {
  readonly listado=new ListadoAdmin<Stock>('stocks',filas=>this.stocks.set(filas));
  protected filtrar(demora=0){this.listado.filtrar({q:this.busqueda(),estado:this.filtro()},demora);}

  private readonly api = inject(StockService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly dialogo = viewChild.required<ElementRef<HTMLDialogElement>>('dialogo');
  private consultaDetalle?: Subscription;

  private readonly stocks = signal<Stock[]>([]);
  protected readonly busqueda = signal('');
  protected readonly filtro = signal<FiltroStock>('todos');
  protected readonly cargando = this.listado.cargando;
  protected readonly error = this.listado.error;
  protected readonly nombresEstado = NOMBRES_ESTADO;
  protected readonly total = computed(() => this.listado.resumen()['total'] || 0);
  protected readonly agotados = computed(() => this.listado.resumen()['agotados'] || 0);

  protected readonly visibles = computed(() => this.stocks().map(stock=>({stock,producto:this.productoDe(stock),estado:estadoDe(stock)})));

  protected readonly accion = signal<AccionStock>('detalle');
  protected readonly seleccionado = signal<Stock | null>(null);
  protected readonly detalle = signal<Stock | null>(null);
  protected readonly errorDetalle = signal('');
  protected readonly errorAccion = signal('');
  protected readonly guardando = signal(false);

  protected readonly formulario = inject(FormBuilder).nonNullable.group({
    stockMinimo: new FormControl<number | null>(null),
    ubicacionAlmacen: '',
  });

  private http=inject(HttpClient);
  protected movimientoStock=signal<Stock|null>(null);protected historial=signal<{id:string;tipo:string;cantidad:number;stockAnterior:number;stockNuevo:number;motivo:string;referencia:string;fecha:string}[]>([]);
  readonly movimientos=new ListadoAdmin<{id:string;tipo:string;cantidad:number;stockAnterior:number;stockNuevo:number;motivo:string;referencia:string;fecha:string}>('movimientos',filas=>this.historial.set(filas));
  protected cargandoHistorial=this.movimientos.cargando;protected errorMovimiento=signal('');protected enviando=signal(false);
  protected tipoMovimiento='ENTRADA';protected cantidadMovimiento:number|null=null;protected motivoMovimiento='';protected referenciaMovimiento='';protected frase='';protected intentoMovimiento=false;
  private movimientoDialog=viewChild.required<ElementRef<HTMLDialogElement>>('movimientoDialog');
  protected abrirMovimiento(stock:Stock){this.movimientoStock.set(stock);this.historial.set([]);this.errorMovimiento.set('');this.tipoMovimiento='ENTRADA';this.cantidadMovimiento=null;this.motivoMovimiento='';this.referenciaMovimiento='';this.frase='';this.intentoMovimiento=false;this.movimientoDialog().nativeElement.showModal();this.cargarHistorial();}
  protected cargarHistorial(){const stock=this.movimientoStock();if(stock)this.movimientos.filtrar({productoId:stock.productoId||''});}
  protected errorCantidad(){const c=this.cantidadMovimiento;const stock=this.movimientoStock();if(c===null||!Number.isInteger(c)||c<0||c>2147483647||this.tipoMovimiento!=='AJUSTE'&&c===0)return 'Ingresa una cantidad entera válida (mayor que cero en entradas y salidas).';if(this.tipoMovimiento==='SALIDA'&&c>(stock?.cantidad||0))return 'La salida supera las existencias actuales.';if(this.tipoMovimiento==='ENTRADA'&&c+(stock?.cantidad||0)>2147483647)return 'El stock resultante excede el límite permitido.';if(this.tipoMovimiento==='AJUSTE'&&c===stock?.cantidad)return 'El ajuste debe cambiar la cantidad actual.';return '';}
  protected get resultadoMovimiento(){const actual=this.movimientoStock()?.cantidad||0,c=this.cantidadMovimiento||0;return this.tipoMovimiento==='AJUSTE'?c:this.tipoMovimiento==='SALIDA'?actual-c:actual+c;}
  protected guardarMovimiento(){if(this.enviando())return;this.intentoMovimiento=true;const stock=this.movimientoStock();if(!stock||this.errorCantidad()||this.motivoMovimiento.trim().length<5||this.frase!=='confirmo hacer este movimiento'){this.errorMovimiento.set('Revisa la cantidad, escribe un motivo y completa la frase exacta.');return;}this.enviando.set(true);this.errorMovimiento.set('');this.http.post<ApiResponse<{stockNuevo:number}>>(`${environment.apiUrl}/stocks/producto/${stock.productoId}/movimientos`,{tipo:this.tipoMovimiento,cantidad:this.cantidadMovimiento,motivo:this.motivoMovimiento.trim(),referencia:this.referenciaMovimiento.trim(),confirmacion:this.frase,stockEsperado:stock.cantidad}).pipe(takeUntilDestroyed(this.destroyRef),finalize(()=>this.enviando.set(false))).subscribe({next:r=>{if(!r.success||!r.data){this.errorMovimiento.set(r.message||'No se pudo registrar.');return;}this.actualizarFila({...stock,cantidad:r.data.stockNuevo});this.movimientoDialog().nativeElement.close();this.listado.cargar();toast.success('Movimiento registrado.');},error:e=>this.errorMovimiento.set(mensajeError(e,'No se pudo registrar el movimiento. Actualiza el stock e inténtalo de nuevo.'))});}
  protected cerrarMovimiento(event?:Event){event?.preventDefault();if(!this.enviando())this.movimientoDialog().nativeElement.close();}
  ngOnInit(): void {
    this.cargar();
  }

  protected cargar(): void { this.filtrar(); }

  protected productoDe(stock: Stock): Producto | undefined {
    return stock.producto;
  }

  protected abrir(accion: AccionStock, stock: Stock): void {
    if (accion === 'editar' && !stock.productoId) return;

    this.accion.set(accion);
    this.seleccionado.set(stock);
    this.cargarDetalle();
    this.dialogo().nativeElement.showModal();
  }

  protected cargarDetalle(): void {
    const stock = this.seleccionado();
    if (!stock) return;

    this.consultaDetalle?.unsubscribe();
    this.detalle.set(null);
    this.errorDetalle.set('');
    this.errorAccion.set('');
    const solicitud = this.accion() === 'editar' && stock.productoId
      ? this.api.porProducto(stock.productoId)
      : this.api.obtener(stock.id);
    this.consultaDetalle = solicitud.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: detalle => {
        this.detalle.set(detalle);
        this.formulario.reset({
          stockMinimo: detalle.stockMinimo ?? null,
          ubicacionAlmacen: detalle.ubicacionAlmacen ?? '',
        });
        this.actualizarFila(detalle);
      },
      error: error => this.errorDetalle.set(mensajeError(error, 'No se pudo obtener el detalle de stock.')),
    });
  }

  protected cerrar(evento?: Event): void {
    evento?.preventDefault();
    if (this.guardando()) return;

    this.consultaDetalle?.unsubscribe();
    this.dialogo().nativeElement.close();
  }

  protected guardar(): void {
    const detalle = this.detalle();
    if (this.accion() !== 'editar' || this.guardando() || !detalle?.productoId) return;

    const { stockMinimo, ubicacionAlmacen } = this.formulario.getRawValue();
    const ubicacion = ubicacionAlmacen.trim();
    if (stockMinimo != null && (!Number.isInteger(stockMinimo) || stockMinimo < 0 || stockMinimo > 2147483647)) {
      this.errorAccion.set('Ingresa un stock mínimo entero entre 0 y 2 147 483 647.');
      return;
    }
    if (ubicacion.length > 100) {
      this.errorAccion.set('La ubicación puede tener hasta 100 caracteres.');
      return;
    }

    const cambios: ConfiguracionStock = {};
    if (stockMinimo != null && stockMinimo !== detalle.stockMinimo) cambios.stockMinimo = stockMinimo;
    if (ubicacion !== (detalle.ubicacionAlmacen ?? '').trim()) cambios.ubicacionAlmacen = ubicacion;
    if (Object.keys(cambios).length === 0) {
      this.errorAccion.set('Ingresa un cambio antes de guardar.');
      return;
    }

    this.guardando.set(true);
    this.errorAccion.set('');
    this.api.actualizarConfiguracion(detalle.productoId, cambios).pipe(
      takeUntilDestroyed(this.destroyRef),
      finalize(() => this.guardando.set(false)),
    ).subscribe({
      next: actualizado => {
        this.actualizarFila(actualizado);
        this.dialogo().nativeElement.close();
        this.listado.cargar();toast.success('Configuración de stock actualizada.');
      },
      error: error => this.errorAccion.set(mensajeError(error, 'No se pudo guardar la configuración de stock.')),
    });
  }

  private actualizarFila(stock: Stock): void {
    this.stocks.update(stocks => stocks.map(fila => fila.id === stock.id ? {...fila,...stock,producto:stock.producto??fila.producto} : fila));

  }
}

function esBajoStock(stock: Stock): boolean {
  return stock.stockMinimo != null && stock.cantidad <= stock.stockMinimo;
}

function estadoDe(stock: Stock): EstadoStock {
  if (stock.cantidad === 0) return 'agotado';
  if (stock.stockMinimo == null) return 'sin-minimo';
  return esBajoStock(stock) ? 'bajo' : 'disponible';
}

function normalizar(texto: string): string {
  return texto.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLocaleLowerCase();
}

function mensajeError(error: unknown, mensaje: string): string {
  if (error instanceof HttpErrorResponse) {
    if (typeof error.error?.message === 'string') return error.error.message;
    if (error.status === 403) return 'Tu cuenta no tiene permiso para realizar esta acción.';
    return mensaje;
  }
  return error instanceof Error ? error.message : mensaje;
}
