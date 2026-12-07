export const ROLES = {
  ADMIN: 'ADMIN',
  EMPLEADO: 'EMPLEADO',
  CLIENTE: 'CLIENTE',
} as const;

export type Rol = (typeof ROLES)[keyof typeof ROLES];

export const ROLES_GESTION: readonly Rol[] = [ROLES.ADMIN, ROLES.EMPLEADO];
export const ROLES_USUARIOS: readonly Rol[] = [ROLES.ADMIN];

export const AMBITOS = {
  TIENDA: 'TIENDA',
  GESTION: 'GESTION',
} as const;

export type Ambito = (typeof AMBITOS)[keyof typeof AMBITOS];

/**
 * Cada rol pertenece a un único ámbito. La compra es exclusiva de TIENDA:
 * ADMIN y EMPLEADO no heredan el carrito ni el checkout.
 */
export const ROL_AMBITO: Record<Rol, Ambito> = {
  ADMIN: AMBITOS.GESTION,
  EMPLEADO: AMBITOS.GESTION,
  CLIENTE: AMBITOS.TIENDA,
};

/**
 * Fuente única de verdad de permisos en el frontend. Debe reflejar
 * `PermisosRol.java` del backend; la autorización real siempre la valida la API.
 */
export const PERMISOS = {
  TIENDA_VER: [ROLES.CLIENTE, ROLES.EMPLEADO, ROLES.ADMIN],
  CARRITO_GESTIONAR: [ROLES.CLIENTE],
  PEDIDO_CREAR: [ROLES.CLIENTE],
  PEDIDO_PROPIO_VER: [ROLES.CLIENTE],
  PERFIL_PROPIO: [ROLES.CLIENTE, ROLES.EMPLEADO, ROLES.ADMIN],
  PRODUCTO_GESTIONAR: [ROLES.EMPLEADO, ROLES.ADMIN],
  STOCK_GESTIONAR: [ROLES.EMPLEADO, ROLES.ADMIN],
  PEDIDO_GESTIONAR: [ROLES.EMPLEADO, ROLES.ADMIN],
  PAGO_GESTIONAR: [ROLES.EMPLEADO, ROLES.ADMIN],
  IMAGEN_GESTIONAR: [ROLES.EMPLEADO, ROLES.ADMIN],
  USUARIO_GESTIONAR: [ROLES.ADMIN],
  REPORTE_VER: [ROLES.ADMIN],
  PARAMETRO_EDITAR: [ROLES.ADMIN],
} as const;

export type Permiso = keyof typeof PERMISOS;

export function esRol(value: string | null): value is Rol {
  return Object.values(ROLES).some(role => role === value);
}

export function puede(rol: Rol | null, permiso: Permiso): boolean {
  return rol !== null && (PERMISOS[permiso] as readonly Rol[]).includes(rol);
}

export function puedeComprar(rol: Rol | null): boolean {
  return rol !== null && ROL_AMBITO[rol] === AMBITOS.TIENDA;
}

export function esGestion(rol: Rol | null): boolean {
  return rol !== null && ROL_AMBITO[rol] === AMBITOS.GESTION;
}
