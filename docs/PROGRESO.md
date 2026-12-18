# Progreso de implementación

Actualizado: 2026-12-16

| Fase | Estado | Avance y evidencia |
| --- | --- | --- |
| 1. Seguridad y autenticación | PARCIAL | BCrypt, migración idempotente de contraseñas, JWT compartido, validación en Gateway, control de roles y CORS restrictivo. Login y respuestas `401`/`403` comprobados; pruebas automatizadas cubren token ausente, firma incorrecta, identidad/rol y migración BCrypt. Falta cobertura integrada de seguridad de extremo a extremo. |
| 2. Base de datos y persistencia | PARCIAL | Semillas vinculadas por claves naturales e idempotentes; servicios usan `ddl-auto: validate`. No se tocó el esquema ni los datos persistidos. Falta documentar y probar migraciones versionadas. |
| 3. User Service | PARCIAL | Validaciones, BCrypt, JWT, roles y respuestas de errores implementadas; login y CRUD vía Gateway comprobados. Suite User Service `6/6`, incluida migración idempotente BCrypt. Falta cobertura automatizada de controladores y persistencia real. |
| 4. Menu Service | COMPLETADA | Validaciones, unicidad de pizzas e ingredientes por pizza, consultas `EntityGraph`, catálogo público filtrado, baja lógica, asociación bidireccional y ruta admin protegida. Gateway `4/4`, Menu `3/3`; HTTP catálogo público `200`, ruta admin cliente `403`, admin `200`. Hay una pizza de prueba previa pendiente de autorización para su limpieza. |
| 5. Order Service | PARCIAL | Propiedad del pedido, validaciones, transiciones y propagación de autorización. Tests de spoofing/propiedad y fallbacks cubiertos; suite Order `7/7`. Falta probar apertura y recuperación real del Circuit Breaker. |
| 6. API Gateway y Discovery | COMPLETADA | Rutas `lb://` operativas, Eureka registró `API-GATEWAY`, `USER-SERVICE`, `MENU-SERVICE` y `ORDER-SERVICE`; Gateway `6/6` pruebas correctas, incluyendo falta de token, firma incorrecta, rechazo CLIENTE en admin y saneamiento de cabeceras. HTTP login `200`, falta token `401`, cliente en ruta admin `403`, acceso permitido `200`; Actuator de rutas no expuesto (`404`). |
| 7. Docker y Compose | COMPLETADA | `docker compose config --quiet` correcto; Dockerfiles ejecutan `mvn clean verify` y `npm test` + `npm run build`. Siete contenedores en ejecución y saludables, incluido PostgreSQL. Puertos internos `8081`–`8083` no accesibles desde host. Se mantuvo el volumen PostgreSQL. |
| 8. Frontend React | PARCIAL | Cliente HTTP centralizado corregido, expiración de sesión, login sin token previo, registro público sin token, mensajes de error, validación de acceso, límites de formularios y prevención de doble envío en autenticación/pedidos. Vite compiló y Nginx respondió `200`. Falta prueba automatizada de flujos en navegador. |
| 9. Pruebas automatizadas e integración | PARCIAL | 25 pruebas automatizadas pasan: Gateway `6`, User Service `6`, Menu `3`, Order `7` y frontend `3`. Dockerfiles ejecutan `mvn clean verify` y `npm test`. Faltan pruebas de repositorio/DB, UI en navegador, recuperación del Circuit Breaker y reinicio con persistencia. |
| 10. Documentación y entrega | COMPLETADA | README y documento académico actualizados con JWT/BCrypt, autorización, confianza de cabeceras internas, puertos publicados, estrategia del Circuit Breaker, comandos de compilación/prueba y resultados verificados. |

## Verificación más reciente

- `BUILDX_CONFIG=.buildx docker compose up -d --build`: reconstrucción correcta de las seis imágenes de aplicación; las capas de compilación Maven y pruebas npm estaban vigentes en caché.
- Tras agregar la prueba de migración BCrypt, `docker compose build user-service` volvió a compilar desde cero y terminó `BUILD SUCCESS`; User Service `6/6` pruebas correctas. El contenedor se recreó y volvió a `healthy`; login admin y lectura de usuarios `200`.
- Tras agregar casos de token ausente y firma incorrecta, `docker compose build api-gateway` terminó `BUILD SUCCESS`; Gateway `6/6` pruebas correctas. El Gateway se recreó y volvió a `healthy`.
- `docker compose ps --all`: los siete contenedores (PostgreSQL, Discovery, User, Menu, Order, Gateway y frontend) están `Up`; todos reportan `healthy`.
- Login admin (`admin@bellanapoli.com`) y cliente (`laura.martinez@correo.com`): `200`.
- HTTP: `GET /api/pedidos` sin token `401`; cliente `GET /api/usuarios` y `GET /api/pizzas/admin` `403`; admin `GET /api/usuarios` y `GET /api/pizzas/admin` `200`; cliente `GET /api/pedidos/usuario/2` `200`; catálogo público `200`.
- Creación usuario: cliente autenticado `403`; duplicado desde admin `409` (confirma que el permiso admin llega al servicio y no inserta datos); registro público duplicado `409`.
- Acceso TCP directo del host a `8081`, `8082`, `8083`: conexión fallida en los tres puertos.
- Frontend `http://localhost:3000`: `200`.
- No se modificó el esquema de PostgreSQL ni se eliminó información persistida.
- `npm ci` reportó dos avisos de auditoría (moderado y crítico); `npm audit` no pudo consultar advisories porque el entorno no resuelve `registry.npmjs.org`, por lo que queda pendiente identificar y revisar esos avisos.
