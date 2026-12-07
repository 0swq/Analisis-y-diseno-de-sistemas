import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { environment } from '../../environments/environment';
import { StorageService } from '../_services/storage.service';
import { Rol, ROLES_GESTION } from '../models/rol';

export const roleGuard: CanActivateFn = (route) => {
  if (!environment.authEnabled) return true;
  const storage = inject(StorageService);
  const router = inject(Router);
  if (!storage.obtenerToken()) return router.createUrlTree(['/iniciar-sesion']);
  const roles = route.data['roles'] as readonly Rol[] | undefined;
  const role = storage.obtenerRol();
  if (!roles?.length || (role !== null && roles.includes(role))) return true;
  // Cada ámbito vuelve a su superficie natural: gestión al panel, tienda al catálogo.
  return router.createUrlTree(role !== null && ROLES_GESTION.includes(role)
    ? ['/administracion']
    : ['/catalogo']);
};
