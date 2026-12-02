# VORTEX · Especificación v1.0 — Sprint 1 (Fases 1 a 3 SDD)

**Alcance del Sprint 1 (17 al 20 de noviembre de 2026):** acceso por rol, registro de clientes con correo de
bienvenida, gestión de usuarios, catálogo de juegos con categorías y estudios.
**Revisión:** Puerta 1 (aprueba el Product Owner).

## Contexto
Una tienda pequeña de juegos digitales necesita un catálogo ordenado y cuentas con permisos claros antes de vender.

## Actores (5 roles)
| Rol | En el Sprint 1 puede |
| --- | --- |
| Administrador | Gestionar usuarios y roles, categorías, estudios y todos los juegos |
| Cliente | Registrarse, iniciar sesión y explorar la tienda |
| Publicador | Registrar, editar y eliminar los juegos de **su** estudio |
| Moderador | Consultar los juegos publicados (solo lectura) |
| Soporte | Consultar el listado de usuarios (solo lectura) |

## Reglas de negocio
- **RN-01** El correo de cada usuario es único.
- **RN-02** La contraseña tiene mínimo 8 caracteres, con al menos una letra y un número.
- **RN-03** Un usuario desactivado no puede iniciar sesión. Los usuarios no se borran: se desactivan.
- **RN-04** El Administrador no puede desactivarse ni quitarse su propio rol.
- **RN-05** Un Publicador pertenece a un estudio y solo modifica los juegos de ese estudio.
- **RN-06** Un juego tiene un estudio y entre 1 y 4 categorías.
- **RN-07** Precio entre $0 (gratis) y $1.000.000 COP; clasificación +3, +7, +12, +16 o +18.
- **RN-08** No se elimina una categoría con juegos, ni un estudio con juegos o publicadores.
- **RN-09** Nombres de categorías y de estudios únicos.

## Requisitos (notación EARS)
| ID | HU | Requisito |
| --- | --- | --- |
| REQ-01 | HU-01 | Cuando un usuario envíe un correo y una contraseña válidos de una cuenta activa, el sistema iniciará la sesión y lo llevará a su panel. |
| REQ-02 | HU-01 | Si el correo no existe o la contraseña no coincide, entonces el sistema mostrará «Correo o contraseña incorrectos», sin indicar cuál de los dos falló. |
| REQ-03 | HU-01 | Cuando el usuario cierre sesión, el sistema invalidará la sesión y lo llevará al inicio de sesión. |
| REQ-04 | HU-02 | Cuando un visitante complete el registro con datos válidos, el sistema creará una cuenta con rol Cliente. |
| REQ-05 | HU-02 | Cuando se cree una cuenta de Cliente, el sistema enviará un correo de bienvenida mediante la API de correo. |
| REQ-06 | HU-02 | El sistema guardará las contraseñas como hash SHA-256 con sal, nunca en texto plano. |
| REQ-07 | HU-03 | Cuando el Administrador cree o edite un usuario, el sistema le asignará uno de los 5 roles. |
| REQ-08 | HU-03 | Cuando el Administrador desactive una cuenta, el sistema impedirá que ese usuario inicie sesión. |
| REQ-09 | HU-04 | El sistema mostrará en el menú lateral solo las opciones permitidas para el rol del usuario. |
| REQ-10 | HU-04 | Si un usuario abre una página que su rol no permite, entonces el sistema responderá «Acceso denegado» (403). |
| REQ-11 | HU-04 | Si un visitante sin sesión abre una página interna, entonces el sistema lo llevará al inicio de sesión. |
| REQ-12 | HU-05 | Cuando un Publicador registre un juego, el sistema lo asociará automáticamente a su estudio. |
| REQ-13 | HU-05 | Si un Publicador intenta editar o eliminar un juego de otro estudio, entonces el sistema lo rechazará. |
| REQ-14 | HU-06 | Cuando el Administrador registre una categoría o un estudio, el sistema validará que el nombre no exista. |
| REQ-15 | HU-07 | El sistema mostrará el catálogo a cualquier visitante, con búsqueda por título y filtros por categoría y precio máximo. |
| REQ-16 | Todas | Por cada entidad, el sistema ofrecerá un dashboard, un formulario y un listado con menú lateral desplegable. |
| REQ-17 | Calidad | Cada página cargará en menos de 300 ms con los datos de prueba. |
| REQ-18 | Calidad | Cada formulario se podrá diligenciar en menos de 30 segundos y mostrará el error junto al campo. |

## Criterios de aceptación (Dado / Cuando / Entonces)
- **CA-01 (REQ-01)** Dado `admin@vortex.com` / `Vortex2026`, cuando inicia sesión, entonces ve su panel y el menú de Administrador.
- **CA-02 (REQ-02)** Dado un correo existente con contraseña errada, cuando inicia sesión, entonces ve «Correo o contraseña incorrectos».
- **CA-03 (REQ-04, REQ-05)** Dado un correo nuevo, cuando se registra, entonces la cuenta queda con rol Cliente y se envía (o simula en consola) el correo de bienvenida.
- **CA-04 (REQ-04, RN-01)** Dado un correo ya registrado, cuando se registra, entonces ve «Ya existe una cuenta con ese correo».
- **CA-05 (RN-02)** Dada la contraseña `abcdefgh`, cuando se registra, entonces ve el mensaje de la política de contraseñas.
- **CA-06 (REQ-06)** Dado cualquier usuario, cuando se revisa la tabla `usuarios` en phpMyAdmin, entonces `password_hash` tiene 64 caracteres hexadecimales y no la contraseña.
- **CA-07 (REQ-08, RN-03)** Dada una cuenta desactivada, cuando intenta iniciar sesión, entonces ve «Tu cuenta está desactivada».
- **CA-08 (REQ-09)** Dado el rol Cliente, cuando entra, entonces el menú muestra solo Panel y Tienda.
- **CA-09 (REQ-10)** Dado el rol Moderador, cuando abre `/juegos/nuevo`, entonces ve la página 403.
- **CA-10 (REQ-11)** Dado un visitante, cuando abre `/panel`, entonces va a `/login`.
- **CA-11 (REQ-12)** Dado `publicador@vortex.com`, cuando registra un juego, entonces queda con el estudio Nébula Forge sin elegirlo.
- **CA-12 (REQ-13)** Dado el Publicador, cuando abre `/juegos/editar/{id}` de un juego de otro estudio, entonces ve «Solo puedes editar los juegos de tu estudio».
- **CA-13 (RN-06)** Dado un juego sin categorías, cuando se guarda, entonces ve «Elige entre 1 y 4 categorías».
- **CA-14 (RN-08)** Dada la categoría Acción, cuando se intenta eliminar, entonces ve que tiene juegos asociados.
- **CA-15 (REQ-15)** Dado el catálogo, cuando busca «reino» y filtra «RPG», entonces aparece «Reino de Ceniza».

## Decisiones del Product Owner
- El pago es simulado en todo el proyecto.
- El correo se puede simular en consola mientras el equipo no configure Gmail (`vortex.correo.habilitado=false`).
- La moderación de juegos nuevos queda para el Sprint 3; en el Sprint 1 los juegos se publican directamente.
