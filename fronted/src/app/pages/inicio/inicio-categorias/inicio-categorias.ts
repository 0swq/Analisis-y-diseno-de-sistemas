import { Component, EventEmitter, Input, Output } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CategoriaInicio } from '../../../_services/inicio.service';

@Component({
  selector: 'app-inicio-categorias',
  standalone: true,
  imports: [RouterLink],
  templateUrl: './inicio-categorias.html',
  styleUrl: './inicio-categorias.css',
})
export class InicioCategorias {
  @Input() categorias: CategoriaInicio[] = [];
  @Input() cargando = false;
  @Input() error = false;
  @Output() reintentar = new EventEmitter<void>();
  readonly filtrosCatalogo = { orden: 'nombre', cantidad: 12, pagina: 1 };
  readonly iconos = ['bi-gear-wide-connected', 'bi-disc', 'bi-lightning-charge'];
}
