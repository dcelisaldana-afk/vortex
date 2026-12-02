# VORTEX · Especificación v1.2 — Sprint 3: Comunidad, Soporte y Calidad (entrega final)

**Fechas:** 30 de noviembre al 4 de diciembre de 2026 · **Puntos:** 16 · **Revisión:** Puerta 1 (aprueba el Product Owner)

**Meta del sprint:** al terminar, los clientes reseñan solo lo que compraron, el Moderador aprueba los juegos nuevos
y oculta reseñas ofensivas, Soporte resuelve reembolsos con respuesta por correo, el Publicador ve sus ventas por fecha
y el Administrador consulta la auditoría; todo con 300 juegos cargados y páginas de menos de 300 ms.

## Historias de usuario
| HU | Rol | Necesidad | Hace | Valida |
| --- | --- | --- | --- | --- |
| HU-12 | Moderador | Aprobar o rechazar los juegos nuevos antes de que salgan en la tienda | Julián S. | Juan Camilo |
| HU-13 | Cliente / Moderador | Reseñar los juegos comprados; ocultar reseñas ofensivas | Juan Camilo | Dylan |
| HU-14 | Cliente / Soporte | Pedir reembolso dentro de 14 días; Soporte aprueba o rechaza y responde por correo | Dylan | Julián S. |
| HU-15 | Publicador | Ver el reporte de ventas de mis juegos por rango de fechas | Dylan | Juan Camilo |
| HU-16 | Administrador | Consultar el registro de auditoría filtrado por usuario, fecha y acción | Julián S. | Dylan |
| — | Equipo | Cargar 300 juegos y medir los tiempos (REQ-17 y REQ-18) | Todos | Docente |

## Reglas de negocio nuevas
- **RN-17** Solo el Cliente que tiene el juego en su biblioteca puede reseñarlo. Una reseña por cliente y juego (si escribe otra, se actualiza la anterior).
- **RN-18** La reseña tiene calificación de 1 a 5 estrellas y comentario de 10 a 1000 caracteres.
- **RN-19** El Moderador o el Administrador ocultan una reseña escribiendo el motivo; la reseña oculta no cuenta en el promedio ni se ve en la tienda.
- **RN-20** Un juego registrado por un Publicador queda **PENDIENTE** y no aparece en la tienda hasta que el Moderador lo **APRUEBE**. Si lo **RECHAZA**, debe escribir el motivo; el Publicador lo corrige y vuelve a la cola. Los juegos que registra el Administrador salen aprobados.
- **RN-21** El reembolso se pide sobre una compra **pagada**, **no gratis** y de **máximo 14 días**. Una sola solicitud por compra.
- **RN-22** Solo el rol **Soporte** aprueba o rechaza un reembolso. Para rechazar debe escribir la razón. En ambos casos el Cliente recibe un correo.
- **RN-23** Al aprobar un reembolso la compra pasa a **REEMBOLSADA**, sus juegos salen de la biblioteca del Cliente, se borran sus reseñas de esos juegos y la venta deja de contar en los reportes.
- **RN-24** El Publicador solo ve las ventas de su estudio; el Administrador puede ver todos o filtrar por estudio.
- **RN-25** Se registran en auditoría: inicio y cierre de sesión, inicios fallidos, registro, accesos denegados, compras, cambios de usuarios, categorías, estudios y juegos, moderación, reseñas y reembolsos. La auditoría es de solo lectura.

## Requisitos (EARS)
| ID | HU | Requisito |
| --- | --- | --- |
| REQ-29 | HU-12 | Cuando un Publicador registre un juego, el sistema lo guardará con estado PENDIENTE y no lo mostrará en la tienda. |
| REQ-30 | HU-12 | Cuando el Moderador apruebe un juego, el sistema lo mostrará en la tienda; cuando lo rechace, guardará el motivo y se lo mostrará al Publicador. |
| REQ-31 | HU-12 | Si un Cliente intenta comprar o abrir la ficha de un juego no aprobado, entonces el sistema lo rechazará. |
| REQ-32 | HU-13 | Cuando un Cliente con el juego en su biblioteca envíe una reseña válida, el sistema la publicará en la ficha del juego y recalculará el promedio. |
| REQ-33 | HU-13 | Si un usuario intenta reseñar un juego que no tiene, entonces el sistema lo rechazará aunque escriba la URL a mano. |
| REQ-34 | HU-13 | Cuando el Moderador oculte una reseña con un motivo, el sistema dejará de mostrarla en la tienda y la marcará como oculta en el listado. |
| REQ-35 | HU-14 | Cuando el Cliente solicite un reembolso válido, el sistema lo registrará como PENDIENTE y le enviará un correo de confirmación. |
| REQ-36 | HU-14 | Si la compra tiene más de 14 días, es gratis, ya fue reembolsada o ya tiene solicitud, entonces el sistema no permitirá solicitar el reembolso. |
| REQ-37 | HU-14 | Cuando Soporte apruebe o rechace la solicitud, el sistema guardará la respuesta y quién la atendió, aplicará RN-23 si se aprueba y enviará la respuesta por correo. |
| REQ-38 | HU-15 | Cuando el Publicador elija un rango de fechas, el sistema mostrará las ventas de sus juegos: total, copias, ventas por juego y por día. |
| REQ-39 | HU-16 | El sistema guardará cada acción de RN-25 con fecha, usuario, rol, acción, detalle e IP. |
| REQ-40 | HU-16 | El sistema permitirá al Administrador filtrar la auditoría por usuario, acción y rango de fechas. |
| REQ-41 | Calidad | El sistema medirá el tiempo de respuesta de cada página y mostrará al Administrador el promedio, el máximo y el porcentaje bajo 300 ms. |
| REQ-42 | Calidad | La base de datos de prueba tendrá 300 juegos; el catálogo y los listados se paginarán. |
| REQ-43 | Portada | La página de inicio mostrará un carrusel de destacados, categorías con imagen y filas de novedades, más vendidos, mejor valorados y gratis, con portadas y estrellas. |
| REQ-44 | Todas | Reseñas, Reembolsos, Moderación, Reportes y Auditoría tendrán dashboard, formulario (o filtros) y listado con el menú lateral. |

## Criterios de aceptación
- **CA-26 (REQ-29)** Dado `publicador@vortex.com`, cuando registra un juego, entonces el mensaje dice «enviado a revisión» y el juego no aparece en `/catalogo`.
- **CA-27 (REQ-30)** Dado `moderador@vortex.com` en `/moderacion/lista`, cuando aprueba un juego pendiente, entonces ese juego aparece en la tienda.
- **CA-28 (REQ-30)** Dado el Moderador, cuando intenta rechazar sin motivo, entonces el sistema muestra «Para rechazar escribe el motivo».
- **CA-29 (REQ-31)** Dado un visitante, cuando abre la ficha de un juego PENDIENTE, entonces vuelve al catálogo con el mensaje «no está disponible».
- **CA-30 (REQ-32)** Dado `cliente@vortex.com` con «Ecos del Páramo», cuando lo reseña con 5 estrellas, entonces la reseña aparece en la ficha y el promedio cambia.
- **CA-31 (REQ-33)** Dado `cliente@vortex.com`, cuando envía una reseña de un juego que no compró, entonces ve «Solo puedes reseñar juegos que están en tu biblioteca».
- **CA-32 (REQ-34)** Dado `moderador@vortex.com`, cuando oculta una reseña con motivo, entonces ya no se ve en la ficha del juego y en el listado sale «Oculta».
- **CA-33 (REQ-35)** Dado un Cliente con una compra de hace 2 días, cuando pide reembolso, entonces queda PENDIENTE y en la consola aparece el correo de confirmación.
- **CA-34 (REQ-36)** Dada una compra gratis o de hace más de 14 días, cuando el Cliente abre su comprobante, entonces no ve el botón «Solicitar reembolso» y sí el motivo.
- **CA-35 (REQ-37)** Dado `soporte@vortex.com`, cuando aprueba la solicitud, entonces la compra queda REEMBOLSADA, los juegos salen de la biblioteca del Cliente y se envía el correo.
- **CA-36 (RN-22)** Dado `admin@vortex.com`, cuando abre una solicitud pendiente, entonces no ve los botones de aprobar o rechazar; y si hace POST a `/reembolsos/resolver/{id}` recibe 403.
- **CA-37 (REQ-38)** Dado `publicador@vortex.com`, cuando consulta del día 1 al 30, entonces solo aparecen juegos de Nébula Forge y el total coincide con la suma de la tabla.
- **CA-38 (REQ-39)** Dado cualquier usuario, cuando inicia sesión, entonces aparece una fila LOGIN con su correo en `/auditoria/lista`.
- **CA-39 (REQ-40)** Dado el Administrador, cuando filtra acción = ACCESO_DENEGADO, entonces solo ve esos registros.
- **CA-40 (REQ-41/42)** Dada la base con 300 juegos, cuando se navega la tienda, el catálogo, la ficha y los listados, entonces `/auditoria/rendimiento` muestra promedios menores a 300 ms.
- **CA-41 (REQ-43)** Dado un visitante, cuando abre `http://localhost:8080`, entonces ve el carrusel con imágenes y las filas de juegos con portada, estrellas y precio.

## Modelo de datos nuevo
| Tabla | Campos | Relación |
| --- | --- | --- |
| `resenas` | id, calificacion (1-5), comentario, fecha, visible, motivo_oculta | `@ManyToOne` usuario, `@ManyToOne` juego; única (usuario_id, juego_id) |
| `reembolsos` | id, motivo, detalle, fecha_solicitud, estado, respuesta, fecha_respuesta | `@OneToOne` compra, `@ManyToOne` atendido_por (usuario de Soporte) |
| `auditoria` | id, fecha, usuario, rol, accion, detalle, ip | sin relación (guarda el correo como texto para no perder el registro si se borra el usuario) |
| `juegos` (cambia) | + estado (PENDIENTE/APROBADO/RECHAZADO), motivo_rechazo, banner_url | — |
| `compras` (cambia) | estado (PAGADA/REEMBOLSADA) ahora se usa | — |
