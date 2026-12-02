# VORTEX · Tareas y trazabilidad del Sprint 2

**Sprint 2:** 23 al 27 de noviembre de 2026 · 13 puntos

## Tareas
| ID | Tarea | HU | Requisitos | Hace | Valida | Horas | Estado |
| --- | --- | --- | --- | --- | --- | --- | --- |
| T-13 | Especificación v1.1 del Sprint 2 | Todas | — | Juan Camilo | Julián S. | 2 | Hecho |
| T-14 | Entidades Compra, DetalleCompra y biblioteca | HU-09, HU-11 | REQ-22, REQ-23 | Dylan | Juan Camilo | 2 | Hecho |
| T-15 | Carrito en sesión (agregar, quitar, vaciar) | HU-08 | REQ-19..21 | Dylan | Juan Camilo | 3 | Hecho |
| T-16 | CompraService: compra transaccional y reglas | HU-09 | REQ-22..24 | Dylan | Juan Camilo | 4 | Hecho |
| T-17 | Correo de confirmación de compra | HU-10 | REQ-25 | Dylan | Julián S. | 2 | Hecho |
| T-18 | Biblioteca con fecha de compra | HU-11 | REQ-26 | Juan Camilo | Dylan | 2 | Hecho |
| T-19 | Dashboard, historial y comprobante de compras | HU-11 | REQ-27, REQ-28 | Juan Camilo | Dylan | 4 | Hecho |
| T-20 | Permisos y menú del Sprint 2 | Todas | RN-10, RN-16 | Juan Camilo | Dylan | 1 | Hecho |
| T-21 | Datos de prueba del Sprint 2 y medición de tiempos | Calidad | REQ-17, REQ-18 | Juan Camilo | Julián S. | 2 | Por validar |
| T-22 | Sprint Review y Retrospective | — | — | Julián S. | PO | 2 | Por hacer |

## Matriz de trazabilidad
| Requisito | Criterio | Dónde está implementado | Cómo se prueba |
| --- | --- | --- | --- |
| REQ-19 | CA-16 | `CarritoController.agregar`, `service/Carrito` | Botón «Agregar al carrito» en la ficha |
| REQ-20 | CA-17 | `CarritoController.agregar`, `CatalogoController.detalle` | Ficha de un juego ya comprado |
| REQ-21 | — | `CarritoController.ver`, `templates/carrito/index.html` | `/carrito` |
| REQ-22 | CA-18, CA-19 | `CompraController.confirmar`, `CompraService.confirmar` | Formulario `/compras/nuevo` |
| REQ-23 | CA-18 | `CompraService.registrar` (`@Transactional`) | Biblioteca después de pagar |
| REQ-24 | CA-20 | `CompraService.confirmar` | Comprar el mismo juego en dos pestañas |
| REQ-25 | CA-21 | `CorreoService.enviarConfirmacionCompra` | Consola `[CORREO SIMULADO]` o Gmail |
| REQ-26 | CA-22 | `BibliotecaController`, `templates/biblioteca.html` | `/biblioteca` |
| REQ-27 | CA-23 | `CompraController.lista`, `CompraController.detalle` | `/compras/lista` y comprobante |
| REQ-28 | — | `templates/compras/{dashboard,form,lista,detalle}.html` | Menú lateral → Mis compras / Ventas |
| RN-10 | CA-24 | `config/Permisos` | `/carrito` con el Moderador |
| RN-15 | CA-25 | `JuegoController.eliminar` | Eliminar un juego vendido |
