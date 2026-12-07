import { ListadoAdmin } from '../../../_helpers/listado-admin';
import { AdminPaginacion } from '../../../_shared/componentes/admin-paginacion/admin-paginacion';
import { CommonModule } from '@angular/common';
import { Component, ElementRef, inject, OnInit, ViewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import { toast } from 'ngx-sonner';
import { AdminCatalogoService } from '../../../_services/admin-catalogo.service';
import { Categoria } from '../../../models/categoria.interface';

@Component({ selector: 'app-categorias-page', standalone: true, imports: [AdminPaginacion, CommonModule, FormsModule], templateUrl: './categorias.html', styleUrl: './categorias.css' })
export class CategoriasPage implements OnInit {
  readonly listado = new ListadoAdmin<Categoria>('categorias', filas => this.categorias = filas);
  get cargando() { return this.listado.cargando(); }
  get error() { return this.listado.error(); }
  filtrar(demora=0) { this.listado.filtrar({q:this.busqueda},demora); }
  readonly catalogo = inject(AdminCatalogoService);
  categorias: Categoria[] = []; busqueda = '';
  @ViewChild('editor') private dialog?: ElementRef<HTMLDialogElement>;
  editando: Categoria | null = null; nombre = ''; descripcion = ''; activo = true;
  guardando = false; errorFormulario = '';
  ngOnInit() { this.cargar(); }
  get visibles() { return this.categorias; }
  get activas() { return this.listado.resumen()['activos'] || 0; }
  nuevo() { this.editando = null; this.nombre = ''; this.descripcion = ''; this.activo = true; this.errorFormulario = ''; this.dialog?.nativeElement.showModal(); }
  editar(c: Categoria) { this.editando = c; this.nombre = c.nombre; this.descripcion = c.descripcion || ''; this.activo = c.activo; this.errorFormulario = ''; this.dialog?.nativeElement.showModal(); }
  guardar() {
    if (!this.nombre.trim()) { this.errorFormulario = 'El nombre de la categoría es obligatorio.'; return; }
    const datos = { nombre: this.nombre.trim(), descripcion: this.descripcion.trim(), activo: this.activo };
    this.guardando = true; this.errorFormulario = '';
    this.catalogo.guardar<Categoria>('categorias', datos, this.editando?.id).pipe(finalize(() => this.guardando = false)).subscribe({ next: categoria => { this.categorias = this.editando ? this.categorias.map(item => item.id === categoria.id ? categoria : item) : [categoria, ...this.categorias]; this.dialog?.nativeElement.close(); this.listado.cargar(); toast.success(this.editando ? 'Categoría actualizada.' : 'Categoría creada.'); }, error: e => { this.errorFormulario = e.error?.message || e.message || 'No se pudo guardar la categoría.'; toast.error(this.errorFormulario); } });
  }
  cambiarEstado(c: Categoria) { this.catalogo.cambiarEstado<Categoria>('categorias', c.id).subscribe({ next: actualizada => { this.categorias = this.categorias.map(item => item.id === c.id ? actualizada : item); this.listado.cargar(); toast.success(actualizada.activo ? 'Categoría activada.' : 'Categoría desactivada.'); }, error: e => toast.error(e.error?.message || e.message || 'No se pudo cambiar el estado.') }); }
  cargar() { this.filtrar();
  }
}
