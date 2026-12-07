# Modelo de roles propuesto — Sistema Autopartes

**Decisión de diseño:** tres roles **excluyentes**, separados en **dos ámbitos** (`TIENDA` y `GESTIÓN`), con permisos declarados por **capacidad** en un único mapa. Ningún rol puede operar en los dos ámbitos.

> Regla base: una cuenta es **de tienda** o **de gestión**, nunca ambas. Un ADMIN no compra, no tiene carrito y no genera pedidos. Si una persona del equipo quiere comprar, usa una cuenta CLIENTE aparte.

---

## 1. Por qué este modelo

| Alternativa | Problema |
|---|---|
| Jerarquía ADMIN ⊃ EMPLEADO ⊃ CLIENTE | El admin hereda el carrito y la compra: exactamente lo que el profesor objeta. |
| Un solo rol "USUARIO" con permisos sueltos | Se pierde la separación de responsabilidades y es difícil de auditar. |
| Admin = superusuario que hace todo | Confunde administración con operación y con consumo. |

**Modelo elegido:** separar por **ámbito de uso**, no por jerarquía. Dentro de gestión, ADMIN es superconjunto de EMPLEADO; fuera de gestión, no hay intersección.

---

## 2. Ámbitos y roles

| Ámbito | Rol | Para qué sirve |
|---|---|---|
| `TIENDA` | **CLIENTE** | Comprar: catálogo, carrito, checkout, pedidos propios, su cuenta. |
| `GESTIÓN` | **EMPLEADO** | Operar: productos, stock, catálogo, proveedores, pedidos y pagos. |
| `GESTIÓN` | **ADMIN** | Supervisar y administrar: todo lo del empleado + usuarios, roles, reportes y parámetros. |
| — | **Visitante** (sin sesión) | Solo lectura del catálogo y registro/login. |

**Reglas duras:**

1. Un usuario tiene **exactamente un rol**.
2. `ADMIN` y `EMPLEADO` **no pueden**: usar carrito, crear pedidos, pagar, ver "Mis pedidos" ni simular compras.
3. `CLIENTE` **no puede** entrar al panel de administración ni a ningún endpoint de gestión.
4. Las cuentas de gestión **sí pueden** ver el catálogo en modo lectura y administrar su propia cuenta (perfil, foto, contraseña, correo).
5. Para comprar con una cuenta de gestión, se crea una cuenta `CLIENTE` independiente.

---

## 3. Matriz de permisos

| Capacidad | Visitante | CLIENTE | EMPLEADO | ADMIN |
|---|:---:|:---:|:---:|:---:|
| Ver catálogo, fichas, precios y stock | ✅ | ✅ | ✅ | ✅ |
| Registrarse / login / recuperar contraseña | ✅ | ✅ | ✅ | ✅ |
| Carrito y checkout | ❌ | ✅ | ❌ | ❌ |
| Ver y gestionar **sus** pedidos | ❌ | ✅ | ❌ | ❌ |
| Mi perfil y seguridad de la cuenta | ❌ | ✅ | ✅ | ✅ |
| Panel `/administracion` | ❌ | ❌ | ✅ | ✅ |
| Productos, stock, categorías, marcas, modelos, compatibilidades, proveedores | ❌ | ❌ | ✅ | ✅ |
| Ver todos los pedidos y cambiar estado | ❌ | ❌ | ✅ | ✅ |
| Gestionar pagos | ❌ | ❌ | ✅ | ✅ |
| Subir/eliminar imágenes de productos | ❌ | ❌ | ✅ | ✅ |
| Reportes / dashboard | ❌ | ❌ | ❌ | ✅ |
| Usuarios y roles | ❌ | ❌ | ❌ | ✅ |
| Parámetros de la tienda | ❌ | ❌ | ❌ | ✅ |

---

## 4. Declaración en el backend

### 4.1 El rol conoce su ámbito

```java
public enum Ambito { TIENDA, GESTION }

public enum Rol {
    ADMIN(Ambito.GESTION),
    EMPLEADO(Ambito.GESTION),
    CLIENTE(Ambito.TIENDA);

    private final Ambito ambito;

    Rol(Ambito ambito) { this.ambito = ambito; }

    public Ambito getAmbito() { return ambito; }
    public boolean esGestion() { return ambito == Ambito.GESTION; }
    public boolean puedeComprar() { return ambito == Ambito.TIENDA; }
}
```

### 4.2 Permisos por capacidad (fuente única de verdad)

```java
public enum Permiso {
    TIENDA_VER,
    CARRITO_GESTIONAR,
    PEDIDO_CREAR,
    PEDIDO_PROPIO_VER,
    PERFIL_PROPIO,
    PRODUCTO_GESTIONAR,
    STOCK_GESTIONAR,
    PEDIDO_GESTIONAR,
    PAGO_GESTIONAR,
    IMAGEN_GESTIONAR,
    USUARIO_GESTIONAR,
    REPORTE_VER,
    PARAMETRO_EDITAR
}

public final class PermisosRol {
    private static final Map<Rol, Set<Permiso>> PERMISOS = Map.of(
        Rol.CLIENTE, EnumSet.of(
            Permiso.TIENDA_VER, Permiso.CARRITO_GESTIONAR,
            Permiso.PEDIDO_CREAR, Permiso.PEDIDO_PROPIO_VER,
            Permiso.PERFIL_PROPIO),
        Rol.EMPLEADO, EnumSet.of(
            Permiso.TIENDA_VER, Permiso.PERFIL_PROPIO,
            Permiso.PRODUCTO_GESTIONAR, Permiso.STOCK_GESTIONAR,
            Permiso.PEDIDO_GESTIONAR, Permiso.PAGO_GESTIONAR,
            Permiso.IMAGEN_GESTIONAR),
        Rol.ADMIN, EnumSet.of(
            Permiso.TIENDA_VER, Permiso.PERFIL_PROPIO,
            Permiso.PRODUCTO_GESTIONAR, Permiso.STOCK_GESTIONAR,
            Permiso.PEDIDO_GESTIONAR, Permiso.PAGO_GESTIONAR,
            Permiso.IMAGEN_GESTIONAR, Permiso.USUARIO_GESTIONAR,
            Permiso.REPORTE_VER, Permiso.PARAMETRO_EDITAR)
    );

    private PermisosRol() {}

    public static boolean puede(Rol rol, Permiso permiso) {
        return rol != null && PERMISOS.getOrDefault(rol, Set.of()).contains(permiso);
    }
}
```

### 4.3 Enforcement por URL (`SecurityConfig`)

```java
// TIENDA: solo CLIENTE
.requestMatchers("/api/carritos/**", "/api/checkout/**", "/api/ordenes/usuario/**")
    .hasRole("CLIENTE")

// GESTIÓN operativa: ADMIN y EMPLEADO
.requestMatchers(HttpMethod.POST, "/api/productos/**", "/api/stocks/**", ...)
    .hasAnyRole("ADMIN", "EMPLEADO")
// ... (mismo patrón para PUT/PATCH/DELETE y catálogo)

// GESTIÓN administrativa: solo ADMIN
.requestMatchers("/api/usuarios/**").hasRole("ADMIN")
.requestMatchers("/api/parametros/**").hasRole("ADMIN")
.requestMatchers("/api/dashboard/**").hasRole("ADMIN")

// Cuenta propia: cualquier usuario autenticado
.requestMatchers("/api/perfil/**").authenticated()
```

### 4.4 Defensa en profundidad (mensaje claro, no solo 403)

En `CarritoController` y `OrdenController.crear` se responde `403` con un `ApiResponse.error` explicativo; en `CheckoutController` se lanza `AccessDeniedException` y el `GlobalExceptionHandler` la traduce a `403`:

```java
if (usuario.getRol() == null || !usuario.getRol().puedeComprar()) {
    return ResponseEntity.status(403).body(ApiResponse.error(
        "Las cuentas de gestión no pueden comprar. Usa una cuenta de cliente."));
}
```

Así, aunque alguien llame la API directamente con un token de ADMIN/EMPLEADO, recibe un error explicativo además del bloqueo por URL.

### 4.5 Propiedad del recurso

El rol no basta: un CLIENTE solo puede operar sobre **su** carrito y **sus** pedidos. `CarritoController`, `OrdenController` e `ItemCarritoController` comparan el dueño del recurso con el usuario del token y responden `403` si no coincide. Además, `PATCH /api/usuarios/*/password` queda reservado a ADMIN; el cambio de contraseña propio se hace por `/api/perfil/password`.

---

## 5. Declaración en el frontend

`fronted/src/app/models/rol.ts`:

```ts
export const AMBITOS = { TIENDA: 'TIENDA', GESTION: 'GESTION' } as const;
export type Ambito = (typeof AMBITOS)[keyof typeof AMBITOS];

export const ROL_AMBITO: Record<Rol, Ambito> = {
  CLIENTE: AMBITOS.TIENDA,
  EMPLEADO: AMBITOS.GESTION,
  ADMIN: AMBITOS.GESTION,
};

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
  USUARIO_GESTIONAR: [ROLES.ADMIN],
  REPORTE_VER: [ROLES.ADMIN],
  PARAMETRO_EDITAR: [ROLES.ADMIN],
} as const;

export function puede(rol: Rol | null, permiso: keyof typeof PERMISOS): boolean {
  return rol !== null && (PERMISOS[permiso] as readonly Rol[]).includes(rol);
}
```

Rutas de tienda protegidas por rol, no solo por sesión:

```ts
{ path: 'carrito', component: CartViewComponent,
  canActivate: [authGuard, roleGuard], data: { roles: [ROLES.CLIENTE] } }

export const pagoRoutes: Routes = [{
  path: '', loadComponent: ...,
  canActivate: [authGuard, roleGuard],
  canActivateChild: [authGuard, roleGuard],
  data: { roles: [ROLES.CLIENTE] },
  children: [...]
}];
```

`/carrito` usa la misma combinación de guardas y `data.roles`.

`roleGuard` redirige según el ámbito: si es gestión → `/administracion`; si es cliente → `/catalogo`.

---

## 6. Cambios de experiencia (UX)

| Elemento | CLIENTE | EMPLEADO / ADMIN |
|---|---|---|
| Icono y contador del carrito en la navbar | Visible | **Oculto** |
| Botón "Añadir al carrito" en la ficha de producto | Visible | **Oculto** (aviso "Solo clientes") |
| Sección "Mis pedidos" en el modal Mi cuenta | Visible | **Oculta** |
| Acceso al panel | Oculto | Visible ("Panel de administración") |
| Destino después del login | Tienda | `/administracion` |
| `/carrito` y `/pago` escritos a mano | Accesible | Redirige a `/administracion` |

---

## 7. Cambios aplicados

### Backend

1. ✅ `Rol.java`: añadido `Ambito` y el campo, con `esGestion()` y `puedeComprar()`.
2. ✅ Creados `Permiso.java` y `PermisosRol.java`.
3. ✅ `SecurityConfig.java`:
   - `/api/carritos/**`, `/api/checkout/**`, `/api/ordenes/usuario/**` → `hasRole("CLIENTE")`.
   - `/api/dashboard/**` → `hasRole("ADMIN")` (antes permitía EMPLEADO).
   - `PATCH /api/usuarios/*/password` → `hasRole("ADMIN")`.
4. ✅ `CarritoController`, `CheckoutController`, `OrdenController.crear`: validan `puedeComprar()`.
5. ✅ `ItemCarritoController`: valida la propiedad del carrito en listar, agregar, actualizar y eliminar.
6. ✅ Tests: actualizados los de guards y añadido "ADMIN no puede crear pedido".

### Frontend

1. ✅ `rol.ts`: ámbitos, mapa de permisos y helpers `puede()`, `puedeComprar()`, `esGestion()`.
2. ✅ `app.routes.ts` y `pago.routes.ts`: `roleGuard` + `data.roles = [CLIENTE]`.
3. ✅ `roleGuard` y `adminGuard`: redirección por ámbito.
4. ✅ `navbar` y `footer`: ocultar carrito para gestión.
5. ✅ Modal Mi cuenta: ocultar "Mis pedidos" para gestión.
6. ✅ `login.ts`: redirigir a `/administracion` si el rol es de gestión.
7. ✅ `product-detail`: ocultar el formulario de compra para gestión.
8. ✅ Panel de pedidos: retirado el acceso "Nuevo pedido" hacia `/carrito`.

---

## 8. Casos límite y decisiones

| Caso | Decisión |
|---|---|
| Un empleado quiere comprar | Crea una cuenta `CLIENTE` con otro correo. Las cuentas no se fusionan. |
| Un cliente quiere ser empleado | Un ADMIN cambia su rol; al hacerlo deja de poder comprar. |
| El último ADMIN se degrada | El sistema ya impide cambiarse el rol a uno mismo; se recomienda además impedir degradar al último ADMIN activo. |
| Registro público | Siempre crea `CLIENTE`; los roles de gestión solo los asigna un ADMIN. |
| Ver el catálogo como gestión | Permitido en modo lectura; sin carrito ni compra. |

---

## 9. Resumen para sustentar

> El sistema separa **consumo** y **gestión** en dos ámbitos incompatibles. El rol `CLIENTE` es el único que puede comprar; `EMPLEADO` opera el catálogo y los pedidos; `ADMIN` supervisa, administra usuarios y configura el sistema. Ningún rol acumula permisos de compra y de administración, lo que evita conflictos de interés y cumple el principio de separación de responsabilidades.
