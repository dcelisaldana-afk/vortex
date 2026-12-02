# VORTEX · Constitución del proyecto (Fase 0 SDD)

**Versión:** 1.0 · **Fecha:** 16 de noviembre de 2026 · **Revisión:** Puerta 0
**Equipo:** Juan Camilo Campo Velandia, Dylan Celis Aldana, Julián Santiago Lache
**Product Owner:** Julián Barney Jaimes Rincón

## Propósito
VORTEX es una tienda web de videojuegos digitales. Objetivo del producto: que un cliente pueda encontrar,
comprar y tener en su biblioteca un juego digital, y que cada venta quede registrada, confirmada por correo
y disponible para auditoría.

## Principios
1. **La especificación manda.** Nada se programa si no está en `02-especificacion-sprint1.md` con su criterio de aceptación. Un cambio se escribe primero en la especificación.
2. **Arquitectura cliente-servidor, un solo proyecto.** Navegador (cliente) → Spring Boot (servidor) → MySQL. Sin microservicios.
3. **Solo tecnología vista en clase:** Java 21, Spring Boot, Spring Data JPA, MySQL (XAMPP), Thymeleaf, Bootstrap 5, Bean Validation y Maven. La única dependencia nueva es Spring Mail (API de correo).
4. **Sin H2, sin MongoDB, sin Docker.**
5. **Cada rol ve y hace solo lo que le corresponde.** Los permisos se validan en el servidor, no solo en el menú.
6. **Las contraseñas nunca se guardan en texto plano** (SHA-256 con sal).
7. **Datos ficticios.** Pago simulado; datos personales según la Ley 1581 de 2012.
8. **Quien hace una tarea no la valida.**

## Instrucciones para la IA
- Generar código solo para requisitos aprobados (REQ-xx) y citar el requisito en el commit.
- Respetar la estructura de paquetes: `entity`, `dao`, `controller`, `service`, `config`.
- Por cada entidad: tres páginas (dashboard, formulario, listado) con el menú lateral desplegable.
- Mensajes, validaciones y comentarios en español.
