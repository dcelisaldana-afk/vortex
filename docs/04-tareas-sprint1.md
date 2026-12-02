# VORTEX · Tareas y trazabilidad del Sprint 1 (Fases 5 a 7 SDD)

**Sprint 1:** 17 al 20 de noviembre de 2026 · 13 puntos · Tablero: Por hacer → En curso (máx. 3) → En revisión (máx. 2) → Bloqueado → Hecho

## Tareas
| ID | Tarea | HU | Requisitos | Hace | Valida | Horas | Estado |
| --- | --- | --- | --- | --- | --- | --- | --- |
| T-01 | Constitución y especificación v1.0 | Todas | — | Juan Camilo | Julián S. | 3 | Hecho |
| T-02 | Plan técnico y modelo de datos | Todas | REQ-16 | Dylan | Juan Camilo | 2 | Hecho |
| T-03 | Proyecto Spring Boot + MySQL + entidades y DAO | Todas | REQ-16 | Dylan | Juan Camilo | 3 | Hecho |
| T-04 | Cifrado de contraseñas y login/logout | HU-01 | REQ-01..03, REQ-06 | Dylan | Juan Camilo | 3 | Hecho |
| T-05 | Registro de clientes + correo de bienvenida | HU-02 | REQ-04, REQ-05 | Dylan | Julián S. | 3 | Hecho |
| T-06 | CRUD de usuarios y activar/desactivar | HU-03 | REQ-07, REQ-08 | Juan Camilo | Dylan | 3 | Hecho |
| T-07 | Matriz de permisos, interceptor y menú lateral | HU-04 | REQ-09..11 | Juan Camilo | Dylan | 3 | Hecho |
| T-08 | CRUD de juegos con reglas del Publicador | HU-05 | REQ-12, REQ-13 | Dylan | Juan Camilo | 4 | Hecho |
| T-09 | CRUD de categorías y estudios | HU-06 | REQ-14 | Juan Camilo | Julián S. | 3 | Hecho |
| T-10 | Tienda pública con búsqueda y filtros | HU-07 | REQ-15 | Juan Camilo | Dylan | 3 | Hecho |
| T-11 | Datos de prueba y medición de tiempos | Calidad | REQ-17, REQ-18 | Juan Camilo | Julián S. | 2 | Por validar |
| T-12 | Sprint Review y Retrospective | — | — | Julián S. | PO | 2 | Por hacer |

## Matriz de trazabilidad
| Requisito | Criterio | Dónde está implementado | Cómo se prueba |
| --- | --- | --- | --- |
| REQ-01 | CA-01 | `AuthController.entrar` | Iniciar sesión con cada cuenta de prueba |
| REQ-02 | CA-02 | `AuthController.entrar` | Contraseña errada |
| REQ-03 | — | `AuthController.salir` | Botón «Cerrar sesión» y volver atrás |
| REQ-04 | CA-03, CA-04, CA-05 | `AuthController.registrar`, `RegistroForm` | Formulario `/registro` |
| REQ-05 | CA-03 | `CorreoService.enviarBienvenida` | Consola (simulado) o bandeja de Gmail |
| REQ-06 | CA-06 | `PasswordService` | Tabla `usuarios` en phpMyAdmin |
| REQ-07 | — | `UsuarioController.guardar` | `/usuarios/nuevo` |
| REQ-08 | CA-07 | `UsuarioController.cambiarEstado`, `AuthController.entrar` | Desactivar y volver a entrar |
| REQ-09 | CA-08 | `Permisos.menu`, `fragments/layout.html` | Entrar con cada rol |
| REQ-10 | CA-09 | `SesionInterceptor`, `templates/error/403.html` | Escribir la URL a mano |
| REQ-11 | CA-10 | `SesionInterceptor` | Abrir `/panel` sin sesión |
| REQ-12 | CA-11 | `JuegoController.guardar` | Registrar juego como Publicador |
| REQ-13 | CA-12 | `JuegoController.puedeModificar` | URL de editar de otro estudio |
| REQ-14 | — | `CategoriaController`, `EstudioController` | Crear un nombre repetido |
| REQ-15 | CA-15 | `CatalogoController`, `JuegoDao.buscar` | Tienda sin sesión |
| REQ-16 | — | 12 plantillas en `templates/{juegos,categorias,estudios,usuarios}` | Menú lateral → Resumen / Registrar / Listado |
| REQ-17 | — | Toda la aplicación | Pestaña Red del navegador |
| REQ-18 | — | Formularios con validación | Cronometrar con un compañero |
