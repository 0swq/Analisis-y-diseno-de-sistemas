import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ParametrosService } from '../../../_services/parametros.service';
@Component({selector:'app-inicio-ayuda',standalone:true,imports:[RouterLink],templateUrl:'./inicio-ayuda.html',styleUrl:'./inicio-ayuda.css'})
export class InicioAyuda {
  readonly parametros=inject(ParametrosService);
  readonly pasos=[
    {numero:'01',icono:'bi-search',titulo:'Encuentra tu repuesto',texto:'Busca por nombre o SKU. También puedes explorar por categoría o marca de vehículo.'},
    {numero:'02',icono:'bi-car-front',titulo:'Revisa la compatibilidad',texto:'Comprueba marca, modelo, año y motor en la ficha. Si tienes dudas, consúltanos antes de elegir.'},
    {numero:'03',icono:'bi-box-seam',titulo:'Confirma y coordina',texto:'Completa tus datos, consulta el estado de tu pedido desde tu cuenta y coordina la entrega con la tienda.'},
  ];
  get consultaUrl():string|null { return this.parametros.whatsapp('Hola, necesito ayuda para encontrar un repuesto para mi vehículo.'); }
  get telefonoUrl():string { return 'tel:'+this.parametros.contacto().telefono.replace(/[^+0-9]/g,''); }
}
