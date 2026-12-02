# VORTEX · Especificación v1.1 — Sprint 2: Compra y Biblioteca

**Fechas:** 23 al 27 de noviembre de 2026 · **Puntos:** 13 · **Revisión:** Puerta 1 (aprueba el Product Owner)

**Meta del sprint:** al terminar, un Cliente puede llenar su carrito, confirmar una compra con pago simulado,
recibir el correo de confirmación y ver el juego en su biblioteca, sin poder comprar dos veces el mismo juego.

## Historias de usuario
| HU | Rol | Necesidad | Hace | Valida |
| --- | --- | --- | --- | --- |
| HU-08 | Cliente | Agregar juegos al carrito y ver el total | Dylan | Juan Camilo |
| HU-09 | Cliente | Confirmar la compra con pago simulado | Dylan | Juan Camilo |
| HU-10 | Cliente | Recibir el correo con el resumen de compra | Dylan | Julián S. |
| HU-11 | Cliente | Ver mi biblioteca e historial de compras | Juan Camilo | Dylan |

## Reglas de negocio nuevas
- **RN-10** Solo el rol Cliente compra. Administrador y Soporte consultan las ventas; Publicador y Moderador no ven compras.
- **RN-11** Un cliente no puede comprar dos veces el mismo juego (ni agregarlo al carrito si ya lo tiene).
- **RN-12** El pago es simulado. Medios: Tarjeta de crédito, Tarjeta débito, PSE y Nequi. No se piden ni guardan datos de tarjetas.
- **RN-13** La compra guarda el precio de cada juego en el momento de comprar; si después cambia el precio, el historial no cambia.
- **RN-14** Si el correo falla, la compra sigue registrada (el correo se envía después de guardar).
- **RN-15** No se puede eliminar un juego que ya fue comprado.
- **RN-16** Un Cliente solo ve sus propias compras.

## Requisitos (EARS)
| ID | HU | Requisito |
| --- | --- | --- |
| REQ-19 | HU-08 | Cuando el Cliente pulse «Agregar al carrito», el sistema agregará el juego al carrito de su sesión. |
| REQ-20 | HU-08 | Si el Cliente intenta agregar un juego que ya está en su biblioteca, entonces el sistema lo rechazará con un mensaje. |
| REQ-21 | HU-08 | El sistema mostrará en el carrito cada juego, su precio y el total, y permitirá quitar juegos o vaciarlo. |
| REQ-22 | HU-09 | Cuando el Cliente confirme el pago con un medio válido y acepte los términos, el sistema registrará la compra con su referencia, fecha, total y detalles. |
| REQ-23 | HU-09 | Cuando se registre la compra, el sistema agregará cada juego a la biblioteca del Cliente y vaciará el carrito, todo en una sola transacción. |
| REQ-24 | HU-09 | Si algún juego del carrito ya está en la biblioteca o ya no existe, entonces el sistema no registrará nada y mostrará el motivo. |
| REQ-25 | HU-10 | Cuando se registre una compra, el sistema enviará al correo del Cliente un resumen con los juegos, el total y la referencia. |
| REQ-26 | HU-11 | El sistema mostrará al Cliente su biblioteca con la fecha de compra de cada juego. |
| REQ-27 | HU-11 | El sistema mostrará el historial de compras con búsqueda y un comprobante por compra. |
| REQ-28 | Todas | Compras tendrá dashboard (`/compras`), formulario (`/compras/nuevo`) y listado (`/compras/lista`) con el menú lateral. |

## Criterios de aceptación
- **CA-16 (REQ-19)** Dado `cliente@vortex.com`, cuando agrega «Reino de Ceniza», entonces el contador del carrito sube a 1.
- **CA-17 (REQ-20, RN-11)** Dado que Carlos ya tiene «Ecos del Páramo», cuando abre su ficha, entonces ve «En tu biblioteca» en lugar del botón de compra.
- **CA-18 (REQ-22, REQ-23)** Dado un carrito con 2 juegos, cuando confirma con Nequi y acepta los términos, entonces ve el comprobante `VX-XXXXXXXX`, los 2 juegos aparecen en su biblioteca y el carrito queda vacío.
- **CA-19 (REQ-22)** Dado el formulario de pago, cuando confirma sin aceptar los términos, entonces ve «Debes aceptar los términos para continuar» y no se registra nada.
- **CA-20 (REQ-24)** Dado un juego en el carrito que se compra en otra pestaña, cuando confirma en la primera, entonces ve «Ya tienes … en tu biblioteca» y no se registra nada.
- **CA-21 (REQ-25)** Dada una compra confirmada, cuando se revisa la consola (o Gmail si está activado), entonces aparece el correo con la referencia y el total.
- **CA-22 (REQ-26)** Dado Diego, cuando abre «Mi biblioteca», entonces ve sus 4 juegos con la fecha de compra.
- **CA-23 (RN-16)** Dado Carlos, cuando abre `/compras/{id}` de una compra de Ana, entonces ve «Esa compra no existe».
- **CA-24 (RN-10)** Dado el Moderador, cuando abre `/carrito`, entonces ve la página 403.
- **CA-25 (RN-15)** Dado el Administrador, cuando intenta eliminar «Ecos del Páramo», entonces ve que el juego ya fue comprado.

## Modelo de datos agregado
| Entidad (tabla) | Relación |
| --- | --- |
| Compra (`compras`) | `@ManyToOne` Usuario · `@OneToMany` DetalleCompra (columna `compra_id`, cascade) |
| DetalleCompra (`detalles_compra`) | `@ManyToOne` Juego |
| Usuario (`usuarios`) | `@ManyToMany` Juego → biblioteca (tabla `usuarios_juegos`) |

El carrito vive en la sesión HTTP (clase `Carrito`), porque es temporal hasta que se paga.
