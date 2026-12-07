import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ParametrosService } from '../../../_services/parametros.service';

@Component({
  selector: 'app-inicio-hero',
  standalone: true,
  imports: [FormsModule, RouterLink],
  templateUrl: './inicio-hero.html',
  styleUrl: './inicio-hero.css',
})
export class InicioHero {
  readonly parametros = inject(ParametrosService);
  private readonly router = inject(Router);
  busqueda = '';
  readonly filtrosCatalogo = { orden: 'nombre', cantidad: 12, pagina: 1 };

  buscar(): void {
    const q = this.busqueda.trim();
    void this.router.navigate(['/catalogo'], { queryParams: { ...this.filtrosCatalogo, ...(q ? { q } : {}) } });
  }

  get consultaUrl(): string | null {
    return this.parametros.whatsapp('Hola, necesito ayuda para encontrar un repuesto para mi vehículo.');
  }
}
