import { InicioProductos } from './inicio-productos/inicio-productos';
import { InicioAyuda } from './inicio-ayuda/inicio-ayuda';
import { Component, DestroyRef, OnInit, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { finalize } from 'rxjs';
import { InicioService, ContenidoInicio } from '../../_services/inicio.service';
import { InicioHero } from './inicio-hero/inicio-hero';
import { InicioCategorias } from './inicio-categorias/inicio-categorias';
import { resolverUrlMedia } from '../../_helpers/url-media';

@Component({selector:'app-inicio',standalone:true,imports:[RouterLink,InicioHero,InicioCategorias,InicioAyuda,InicioProductos],templateUrl:'./inicio.html',styleUrl:'./inicio.css'})
export class InicioComponent implements OnInit {
  private service=inject(InicioService);
  private destroy=inject(DestroyRef);
  contenido:ContenidoInicio={categorias:[],productos:[],marcas:[]};
  cargando=false;error=false;
  readonly imagenesFallidas=new Set<string>();
  ngOnInit():void { this.cargar(); }
  cargar():void {
    if(this.cargando)return;
    this.cargando=true;this.error=false;
    this.service.obtener().pipe(takeUntilDestroyed(this.destroy),finalize(()=>this.cargando=false)).subscribe({
      next:datos=>this.contenido=datos,error:()=>this.error=true,
    });
  }
  imagen(url?:string):string { return resolverUrlMedia(url)||''; }
}
