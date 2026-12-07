import { ListadoAdmin } from '../../../_helpers/listado-admin';
import { AdminPaginacion } from '../../../_shared/componentes/admin-paginacion/admin-paginacion';
import { CommonModule } from '@angular/common';
import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Pago } from '../../../models/pago.interface';
@Component({selector:'app-pagos-page',standalone:true,imports:[AdminPaginacion,CommonModule,FormsModule],templateUrl:'./pagos.html',styleUrl:'./pagos.css'})
export class PagosAdminPage implements OnInit {
 readonly listado=new ListadoAdmin<Pago & {numeroOrden?:string}>('pagos',filas=>this.pagos=filas);
 get cargando(){return this.listado.cargando();} get error(){return this.listado.error();}
 filtrar(demora=0){if(!this.errorFechas)this.listado.filtrar({q:this.busqueda,estado:this.estado,desde:this.desde,hasta:this.hasta},demora);}

 pagos:Pago[]=[];busqueda='';estado='';desde='';hasta='';
 ngOnInit(){this.cargar();}
 cargar(){this.filtrar();}
 orden(p:Pago){return (p as Pago & {numeroOrden?:string}).numeroOrden||p.orden?.numeroOrden||p.ordenId||'Sin pedido';}
 get errorFechas(){return this.desde&&this.hasta&&this.desde>this.hasta?'La fecha final debe ser igual o posterior a la inicial.':'';}
 get filtrados(){return this.pagos;}
 get paginas(){return this.listado.paginas();}
 get visibles(){return this.pagos;}
 get aprobados(){return this.listado.resumen()['aprobados']||0;}
 get pendientes(){return this.listado.resumen()['pendientes']||0;}
 get totales(){return this.listado.resumen()['montos']||[];}
 limpiar(){this.busqueda='';this.estado='';this.desde='';this.hasta='';this.filtrar();}
 etiqueta(estado:string){return ({APROBADO:'Aprobado',PENDIENTE:'Pendiente',RECHAZADO:'Rechazado',ANULADO:'Anulado',REEMBOLSADO:'Reembolsado'} as Record<string,string>)[estado]||estado;}
 dinero(p:Pago){return new Intl.NumberFormat('es-PE',{style:'currency',currency:/^[A-Z]{3}$/.test(p.moneda||'')?p.moneda!:'PEN'}).format(Number(p.monto));}
}