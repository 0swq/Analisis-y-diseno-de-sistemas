import { Component, input, output } from '@angular/core';

@Component({
  selector: 'app-admin-paginacion', standalone: true,
  template: `
    <div class="pager">
      <span role="status">Mostrando <b>{{total() ? (pagina()-1)*tamano()+1 : 0}}–{{fin}}</b> de <b>{{total()}}</b> registros</span>
      <label>Filas por página <select [value]="tamano()" [disabled]="cargando()" (change)="cambiarTamano.emit(+$any($event.target).value)"><option value="10">10</option><option value="20">20</option><option value="50">50</option></select></label>
      <nav [attr.aria-label]="etiqueta()">
        <button type="button" [disabled]="cargando() || pagina()<=1" (click)="cambiarPagina.emit(pagina()-1)" aria-label="Página anterior"><i class="bi bi-chevron-left" aria-hidden="true"></i> Anterior</button>
        <span>{{pagina()}} / {{paginas()}}</span>
        <button type="button" [disabled]="cargando() || pagina()>=paginas()" (click)="cambiarPagina.emit(pagina()+1)" aria-label="Página siguiente">Siguiente <i class="bi bi-chevron-right" aria-hidden="true"></i></button>
      </nav>
    </div>`,
  styles: [`:host{display:block}.pager{display:flex;align-items:center;justify-content:space-between;gap:16px;flex-wrap:wrap;padding:20px 24px;border-top:1px solid #e5eaf2;color:#8391a8;font-size:12px}b{color:#34455e}label,nav{display:flex;align-items:center;gap:10px;margin:0}select,button{border:1px solid #dce4ef;background:white;color:#34455e;border-radius:7px;padding:8px 11px;font:inherit}button:hover:enabled{border-color:#dc2136;color:#dc2136}button:disabled{opacity:.45;cursor:default}button:focus-visible,select:focus-visible{outline:2px solid #dc2136;outline-offset:3px}nav>span{white-space:nowrap}@media(max-width:650px){.pager{padding:16px;justify-content:center}nav{width:100%;justify-content:center}}`],
})
export class AdminPaginacion {
  pagina=input(1); tamano=input(10); total=input(0); paginas=input(1); cargando=input(false);
  etiqueta=input('Paginación de la tabla');
  cambiarPagina=output<number>(); cambiarTamano=output<number>();
  get fin() { return Math.min(this.pagina()*this.tamano(),this.total()); }
}
