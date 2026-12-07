import { CurrencyPipe } from '@angular/common';
import { Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ProductoInicio } from '../../../_services/inicio.service';
import { resolverUrlMedia } from '../../../_helpers/url-media';
@Component({selector:'app-inicio-productos',standalone:true,imports:[RouterLink,CurrencyPipe],templateUrl:'./inicio-productos.html',styleUrl:'./inicio-productos.css'})
export class InicioProductos {
  productos=input<ProductoInicio[]>([]); cargando=input(false);
  readonly filtrosCatalogo={orden:'nombre',cantidad:12,pagina:1};
  readonly imagenesFallidas=new Set<string>();
  imagen(url?:string):string { return resolverUrlMedia(url)||''; }
  enOferta(p:ProductoInicio):boolean { return p.precioPromocional!=null&&p.precioPromocional>0&&p.precioPromocional<p.precio; }
  precio(p:ProductoInicio):number { return this.enOferta(p)?p.precioPromocional!:p.precio; }
}
