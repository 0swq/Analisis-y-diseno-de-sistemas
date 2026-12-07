# Informe de roles y permisos — Sistema Autopartes

**Fecha:** 05/12/2026
**Alcance:** frontend Angular (`fronted/`) y backend Spring Boot (`backend/autopartes-backend/`).
**Estado:** modelo de dos ámbitos implementado y verificado.

---

## 1. Roles del sistema

El sistema define tres roles en `fronted/src/app/models/rol.ts` y en el backend (`com.autopartes.model.Rol`):

| Rol | Ámbito | Descripción |
|---|---|---|
| **ADMIN** | `GESTION` | Administrador general. Controla el backoffice y los usuarios, pero **no compra**. |
| **EMPLEADO** | `GESTION` | Personal de tienda/almacén. Opera catálogo, inventario y pedidos, pero **no compra** ni gestiona usuarios/configuración. |
| **CLIENTE** | `TIENDA` | Comprador. Usa la tienda, su carrito, sus pedidos y su cuenta. |

Además existe el **visitante** (sin sesión), que no es un rol almacenado pero determina qué se puede hacer sin autenticarse.

### Regla base

Una cuenta pertenece a **un solo ámbito**: es de tienda **o** de gestión, nunca ambas. Un ADMIN/EMPLEADO no hereda el carrito ni el checkout. Si una persona del equipo quiere comprar, usa una cuenta `CLIENTE` independiente.

### Cómo se aplican las restricciones

- **Backend (fuente de verdad):** `SecurityConfig.java` define por URL y método HTTP qué rol puede acceder. Si no se cumple, responde **401** (sin sesión) o **403** (sin permiso).
- **Defensa en profundidad:** `CarritoController`, `CheckoutController` y `OrdenController` vuelven a comprobar `Rol.puedeComprar()` y devuelven un mensaje claro.
- **Frontend (experiencia de usuario):** `authGuard`, `roleGuard` y `adminGuard` ocultan o redirigen rutas, y la interfaz esconde carrito y "Mis pedidos" para gestión. Esto **no es seguridad real**: la validación efectiva está en el backend.
- **Propiedad del recurso:** además del rol, varios endpoints validan que el recurso pertenezca al usuario autenticado (carrito y pedidos propios).

---

## 2. Matriz general de permisos

| Acción | Visitante | CLIENTE | EMPLEADO | ADMIN |
|---|:---:|:---:|:---:|:---:|
| Ver inicio, catálogo, fichas de producto, precios y stock | ✅ | ✅ | ✅ | ✅ |
| Buscar / filtrar productos y ver compatibilidades | ✅ | ✅ | ✅ | ✅ |
| Ver datos públicos de la tienda (nombre, contacto) | ✅ | ✅ | ✅ | ✅ |
| Registrarse, iniciar sesión, recuperar contraseña | ✅ | ✅ | ✅ | ✅ |
| Verificar correo / confirmar cambio de correo | ✅ | ✅ | ✅ | ✅ |
| Usar carrito (agregar, editar, quitar, vaciar) | ❌ | ✅ | ❌ | ❌ |
| Crear pedido (checkout) y pagar (simulado) | ❌ | ✅ | ❌ | ❌ |
| Ver **sus propios** pedidos y su detalle | ❌ | ✅ | ❌ | ❌ |
| Editar su perfil, foto, contraseña y correo | ❌ | ✅ | ✅ | ✅ |
| Entrar al panel `/administracion` | ❌ | ❌ | ✅ | ✅ |
| Gestionar productos (crear/editar/activar/eliminar) | ❌ | ❌ | ✅ | ✅ |
| Gestionar stock y movimientos de inventario | ❌ | ❌ | ✅ | ✅ |
| Gestionar categorías, marcas, modelos y compatibilidades | ❌ | ❌ | ✅ | ✅ |
| Gestionar proveedores | ❌ | ❌ | ✅ | ✅ |
| Ver **todos** los pedidos y cambiar su estado | ❌ | ❌ | ✅ | ✅ |
| Gestionar pagos (listar, crear, cambiar estado) | ❌ | ❌ | ✅ | ✅ |
| Subir/eliminar imágenes de productos | ❌ | ❌ | ✅ | ✅ |
| Ver reportes / dashboard en el panel | ❌ | ❌ | ❌ | ✅ |
| Gestionar usuarios (crear, editar, eliminar, activar) | ❌ | ❌ | ❌ | ✅ |
| Cambiar el rol de un usuario | ❌ | ❌ | ❌ | ✅ |
| Editar parámetros de la tienda | ❌ | ❌ | ❌ | ✅ |

---

## 3. Detalle por rol

### 3.1 Visitante (sin sesión)

**Puede:**
- Navegar inicio, catálogo, detalle de producto y páginas informativas.
- Consultar productos, categorías, marcas, modelos, compatibilidades y stock (endpoints `GET` públicos).
- Ver imágenes públicas del catálogo.
- Registrarse, iniciar sesión, recuperar contraseña, reenviar verificación y confirmar correo mediante token.

**No puede:**
- Acceder al carrito, checkout, perfil, pedidos ni administración.
- Ver datos privados de usuarios, pedidos o pagos.

---

### 3.2 CLIENTE

**Puede:**
- Todo lo del visitante, más:
- **Carrito propio:** agregar productos, cambiar cantidades, eliminar ítems y vaciarlo.
- **Checkout:** crear un pedido desde su carrito, consultar su pedido y simular el pago (aprobado/rechazado).
- **Mis pedidos:** listar y ver el detalle de **sus** pedidos.
- **Mi cuenta:**
  - Editar nombre, apellido, teléfono, dirección y foto de perfil.
  - Cambiar su contraseña validando la actual.
  - Cambiar su correo: se envía un enlace al correo nuevo y el cambio se aplica solo al confirmarlo.
  - Reenviar la verificación del correo actual o del correo pendiente.

**No puede:**
- Entrar a `/administracion` (el guard lo redirige al catálogo).
- Crear, editar o eliminar productos, stock, categorías, marcas, modelos, compatibilidades o proveedores.
- Ver pedidos de otros usuarios ni cambiar el estado de un pedido.
- Gestionar pagos, usuarios, reportes o parámetros.
- Subir imágenes al almacenamiento del catálogo.

---

### 3.3 EMPLEADO

**Puede:**
- Ver el catálogo en modo lectura y administrar su propia cuenta (perfil, foto, contraseña, correo).
- Entrar al panel de administración.
- **Productos:** crear, editar, activar/desactivar y eliminar.
- **Stock:** actualizar existencias, consultar bajo stock y registrar movimientos de inventario.
- **Catálogo:** gestionar categorías, marcas, modelos, compatibilidades y proveedores.
- **Pedidos:** ver todos los pedidos y cambiar su estado.
- **Pagos:** listar, crear y actualizar el estado de pagos.
- **Imágenes:** subir y eliminar imágenes de productos.

**No puede:**
- Comprar: no tiene carrito, checkout ni "Mis pedidos". La API responde 403 a `/api/carritos/**`, `/api/checkout/**` y `/api/ordenes/usuario/**`.
- Gestionar usuarios: listar, crear, editar, eliminar, activar/desactivar o cambiar roles.
- Editar los parámetros de la tienda.
- Ver la pantalla de **Reportes** ni consultar `/api/dashboard/**` (ahora solo ADMIN).
- Cambiar roles ni nombrar administradores.

---

### 3.4 ADMIN

**Puede:**
- Todo el backoffice: productos, stock, catálogo, proveedores, pedidos, pagos e imágenes.
- **Usuarios:** listar, crear, editar, eliminar, activar/desactivar y cambiar roles.
- **Reportes / dashboard:** indicadores del negocio por rango de fechas.
- **Parámetros:** editar la configuración de la tienda.
- Ver el catálogo y administrar su propia cuenta.

**No puede:**
- Comprar ni usar carrito/checkout/pedidos propios. Para comprar debe iniciar sesión con una cuenta `CLIENTE` distinta.
- Cambiar su propio rol desde el panel (protección en `UsuarioService.cambiarRol`).
- Dejar el sistema sin administradores: solo un ADMIN activo puede cambiar roles; conviene evitar degradar al último ADMIN.

---

## 4. Reglas transversales

1. **Sesión:** se usa JWT en el header `Authorization: Bearer <token>`. Sin token, los endpoints protegidos responden 401.
2. **Ámbito exclusivo:** cada rol declara su ámbito (`TIENDA` o `GESTION`) y `Rol.puedeComprar()` solo es verdadero para `CLIENTE`.
3. **Permisos declarativos:** `Permiso` y `PermisosRol` (backend) y `PERMISOS` (frontend) concentran las capacidades por rol. La autorización efectiva sigue en `SecurityConfig`.
4. **Correo no verificado:** el registro exige verificar el correo antes de poder iniciar sesión.
5. **Cambio de correo:** no se aplica de inmediato. Se guarda como `correoPendiente`, se envía un enlace y, al confirmarlo, se actualiza el correo, se marca verificado y se invalida la sesión para volver a entrar.
6. **Recuperación de contraseña:** por enlace con token de un solo uso y vencimiento.
7. **Propiedad:** un usuario solo puede operar sobre su carrito y sus pedidos; el backend compara el `usuarioId` (o el dueño del carrito) con el usuario del token, incluidos los endpoints de ítems del carrito.
8. **Bajas lógicas:** productos, categorías, marcas, modelos y proveedores tienen activar/desactivar además de eliminar.

---

## 5. Implementación realizada

### Backend

- `model/Ambito.java`: `TIENDA` y `GESTION`.
- `model/Rol.java`: cada rol conoce su ámbito; `esGestion()` y `puedeComprar()`.
- `model/Permiso.java` y `model/PermisosRol.java`: mapa único de capacidades por rol.
- `config/SecurityConfig.java`:
  - `/api/carritos/**`, `/api/checkout/**`, `/api/ordenes/usuario/**` → `hasRole("CLIENTE")`.
  - `/api/dashboard/**` → `hasRole("ADMIN")`.
- `CarritoController`, `CheckoutController` y `OrdenController.crear`: validan `puedeComprar()` y responden con un mensaje claro.
- `ItemCarritoController`: valida que el carrito pertenezca al usuario autenticado antes de listar, agregar, actualizar o eliminar ítems (responde 403 si es ajeno).
- `SecurityConfig`: `PATCH /api/usuarios/*/password` queda solo para ADMIN; el cambio de contraseña propio usa `/api/perfil/password`.
- Test añadido: una cuenta ADMIN no puede crear un pedido aunque llame la API con un token válido.

### Frontend

- `models/rol.ts`: `AMBITOS`, `ROL_AMBITO`, `PERMISOS`, `puede()`, `puedeComprar()` y `esGestion()`.
- `_helpers/role.guard.ts`: redirige a `/administracion` si el rol es de gestión y a `/catalogo` si es de tienda.
- `app.routes.ts` y `pago.routes.ts`: `/carrito` y `/pago/**` exigen `roleGuard` con `data.roles = [CLIENTE]`.
- `navbar`: oculta el icono y el contador del carrito para gestión y no consulta la API de carrito.
- `footer` y modal `Mi cuenta`: ocultan "Mis pedidos" y "Mi carrito" para gestión.
- `product-detail`: oculta el formulario de compra y muestra un aviso para gestión.
- `login.ts`: tras iniciar sesión, gestión va a `/administracion` y tienda a `/`.
- Panel de pedidos: se retiró el acceso "Nuevo pedido" hacia `/carrito` porque gestión no compra.

---

## 6. Observaciones y estado

| # | Observación | Estado |
|---|---|---|
| 1 | Los endpoints `POST/PUT/DELETE /api/carritos/{carritoId}/items` no validaban que el carrito perteneciera al usuario autenticado. | ✅ **Resuelto:** `ItemCarritoController` compara el dueño del carrito con el usuario del token y responde 403 si no coincide. |
| 2 | `PATCH /api/usuarios/{id}/password` estaba como `authenticated()` en lugar de solo ADMIN. | ✅ **Resuelto:** ahora exige `hasRole("ADMIN")`; el cambio de contraseña propio usa `/api/perfil/password`. |
| 3 | `GET /api/proveedores/**` es público. | ⚠️ Pendiente de confirmar si es intencional; si no, restringir a ADMIN/EMPLEADO. |
| 4 | Los guards del frontend solo mejoran la navegación. | ℹ️ Nota: no sustituyen la seguridad del backend. |
| 5 | Una persona del equipo que quiera comprar necesita otra cuenta. | ℹ️ Nota: no se pueden fusionar ámbitos en una misma cuenta. |

---

## 7. Resumen en una frase por rol

- **Visitante:** puede ver la tienda y registrarse; no puede comprar ni entrar a su cuenta.
- **CLIENTE:** puede comprar, ver sus pedidos y administrar su propia cuenta; no puede tocar el catálogo ni el panel.
- **EMPLEADO:** puede operar el catálogo, inventario, pedidos y pagos; no compra, no gestiona usuarios, reportes ni parámetros.
- **ADMIN:** puede administrar todo el backoffice, usuarios, reportes y configuración; no compra ni usa carrito.
