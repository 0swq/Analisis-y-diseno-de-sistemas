import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { environment } from '../../environments/environment';
import { StorageService } from '../_services/storage.service';
import { ROLES, ROLES_GESTION } from '../models/rol';

export const adminGuard: CanActivateFn = () => {
  if (!environment.authEnabled) return true;
  const storage = inject(StorageService);
  const router = inject(Router);
  if (!storage.obtenerToken()) return router.createUrlTree(['/iniciar-sesion']);
  const rol = storage.obtenerRol();
  if (rol === ROLES.ADMIN) return true;
  // La gestión vuelve a su panel; la tienda al catálogo.
  return router.createUrlTree(rol !== null && ROLES_GESTION.includes(rol)
    ? ['/administracion']
    : ['/catalogo']);
};
