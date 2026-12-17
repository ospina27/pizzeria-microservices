<div align="center">

# Pizzería La Bella Napoli

**Aplicación web de gestión y pedidos para una pizzería bajo arquitectura de microservicios con Spring Boot (Java 25), Spring Cloud, PostgreSQL, React y Docker Compose.**

</div>

---

## Descripción

**Pizzería La Bella Napoli** es un proyecto académico desarrollado para la materia **Desarrollo de Software III** (Universidad del Valle — Sede Tuluá). Implementa una plataforma web desacoplada en microservicios que permite administrar el catálogo de pizzas, ingredientes, usuarios y pedidos, con persistencia relacional en **PostgreSQL**, enrutamiento centralizado con **API Gateway**, descubrimiento dinámico mediante **Eureka** y tolerancia a fallos con **Resilience4j Circuit Breaker**.

## Funcionalidades

- Catálogo visual de pizzas con sus ingredientes base y extras asociados.
- Acceso diferenciado por rol:
  - **Cliente:** consulta el menú disponible, se registra o inicia sesión, realiza pedidos y sigue el estado de sus propias órdenes.
  - **Administrador:** CRUD completo de pizzas, ingredientes, usuarios y gestión de todos los pedidos (cambio de estado en cocina y eliminación).
- Persistencia relacional con **Spring Data JPA** sobre 4 tablas con llaves foráneas (`usuarios`, `pizzas`, `ingredientes`, `pedidos`) e inicialización automática mediante `database/init.sql`.
- Comunicación entre microservicios a través de **Eureka** protegida con **Circuit Breaker**.
- Orquestación completa en contenedores mediante **Docker Compose**.

## Herramientas y tecnologías

<div align="center">

<a href="https://www.java.com/"><img src="https://github.com/devicons/devicon/blob/master/icons/java/java-original.svg" title="Java 25" alt="Java 25" width="48" height="48"/></a>
<a href="https://spring.io/projects/spring-boot"><img src="https://github.com/devicons/devicon/blob/master/icons/spring/spring-original.svg" title="Spring Boot & Spring Cloud" alt="Spring" width="48" height="48"/></a>
<a href="https://www.postgresql.org/"><img src="https://github.com/devicons/devicon/blob/master/icons/postgresql/postgresql-original.svg" title="PostgreSQL" alt="PostgreSQL" width="48" height="48"/></a>
<a href="https://react.dev/"><img src="https://github.com/devicons/devicon/blob/master/icons/react/react-original.svg" title="React" alt="React" width="48" height="48"/></a>
<a href="https://www.docker.com/"><img src="https://github.com/devicons/devicon/blob/master/icons/docker/docker-original.svg" title="Docker" alt="Docker" width="48" height="48"/></a>
<a href="https://www.jetbrains.com/idea/"><img src="https://github.com/devicons/devicon/blob/master/icons/intellij/intellij-original.svg" title="IntelliJ IDEA" alt="IntelliJ IDEA" width="48" height="48"/></a>

</div>

<div align="center">

| Herramienta | Uso en el proyecto |
| --- | --- |
| **Java 25 LTS** | Lenguaje principal de los microservicios |
| **Spring Boot 3.5 / Spring Web** | Exposición de APIs REST y lógica de negocio (patrón DTO + Service + Repository) |
| **Spring Data JPA** | Mapeo entidad-relación y persistencia sobre PostgreSQL |
| **Spring Cloud Gateway & Eureka** | API Gateway y registro/descubrimiento dinámico de servicios |
| **Resilience4j** | Patrón Circuit Breaker con métodos `fallback` en `order-service` |
| **Lombok** | Reducción de código repetitivo en entidades, DTOs y servicios |
| **PostgreSQL 16** | Base de datos relacional contenerizada |
| **React (Vite) + Nginx** | Interfaz web de usuario y proxy inverso hacia el Gateway |
| **Docker & Docker Compose** | Contenerización multi-etapa y orquestación de todo el sistema |

</div>

## Arquitectura de servicios

| Servicio | Puerto | Función |
| --- | --- | --- |
| `frontend` | `3000` | Interfaz web en React servida con Nginx |
| `api-gateway` | `8080` | Punto único de entrada para las rutas `/api/**` |
| `discovery-service` | `8761` | Servidor Eureka para registro y descubrimiento de servicios |
| `user-service` | `8081` (red interna) | Gestión de usuarios (`usuarios`) y autenticación (`/api/auth/login`) |
| `menu-service` | `8082` (red interna) | Catálogo de pizzas (`pizzas`) e ingredientes (`ingredientes`) |
| `order-service` | `8083` (red interna) | Gestión de pedidos (`pedidos`) con Circuit Breaker |
| `postgres` | `5432` | Base de datos relacional inicializada con `database/init.sql` |

## Seguridad y autenticación

- `user-service` guarda las contraseñas con BCrypt y valida el login antes de emitir JWT.
- El registro sin token solo crea cuentas `CLIENTE`. La creación y modificación de cuentas administrativas requiere token `ADMIN`.
- `api-gateway` valida la firma y expiración JWT con `JWT_SECRET` (al menos 32 bytes); el mismo secreto se inyecta a `user-service`.
- El Gateway elimina `X-User-Id` y `X-User-Role` recibidas en solicitudes públicas. Para rutas autenticadas, establece esos encabezados únicamente desde claims ya verificados.
- `menu-service` y `order-service` confían en esas cabeceras porque sus puertos no se publican al host y solo son alcanzables dentro de la red Docker.
- CORS se limita a `FRONTEND_ORIGIN` (por defecto `http://localhost:3000`); el frontend usa `Authorization: Bearer ...` y no cookies cross-origin.
- El Gateway expone únicamente Actuator `health` e `info`.

## Cómo y para qué usamos Eureka

### Para qué se usa
En una arquitectura de microservicios, las direcciones IP y contenedores pueden cambiar al reiniciar o escalar servicios. **Netflix Eureka** actúa como un directorio central donde cada microservicio se registra con un nombre lógico (`user-service`, `menu-service`, `order-service`), evitando configurar IPs fijas en el código.

### Cómo está integrado
1. **Servidor de registro (`discovery-service`):** Habilitado con `@EnableEurekaServer` en el puerto `8761` y panel de estado en `http://localhost:8761`.
2. **Registro de clientes:** `user-service`, `menu-service`, `order-service` y `api-gateway` usan `@EnableDiscoveryClient` y se registran al iniciar mediante `EUREKA_URI`.
3. **Enrutamiento en el API Gateway:** En `api-gateway/src/main/resources/application.yml`, las rutas apuntan a nombres lógicos con balanceo de carga (`lb://user-service`, `lb://menu-service`, `lb://order-service`).
4. **Comunicación entre microservicios:** `order-service` valida clientes y pizzas llamando a `http://user-service/...` y `http://menu-service/...` con un `RestTemplate` anotado con `@LoadBalanced`.

## Circuit Breaker (Resilience4j) y cambios de estado

`order-service` protege sus llamadas hacia `user-service` y `menu-service` con dos circuitos independientes (`userService` y `menuService`) definidos en `order-service/src/main/resources/application.yml` y aplicados en `ExternalServiceClient.java`.

- **`CLOSED` (normal):** Las peticiones pasan al servicio remoto. Si en una ventana de `5` llamadas (mínimo `3`) el `50%` o más falla, el circuito se abre.
- **`OPEN` (abierto):** Bloquea las llamadas HTTP durante `10s` para evitar saturación y usa los métodos `fallback` con referencias locales como caché de último recurso. No se crea un pedido si no existe información local válida.
- **`HALF_OPEN` (semiabierto):** Pasados los `10s`, al llegar una nueva petición (`POST /api/pedidos`), permite `2` llamadas de prueba hacia el servicio real.
  - Si las `2` llamadas de prueba responden bien (con el servicio encendido y registrado en Eureka), el circuito regresa automáticamente a **`CLOSED`**.
  - Si fallan, vuelve a **`OPEN`** por otros `10s`.

Los errores de negocio `4xx` se propagan al cliente y se excluyen del conteo del Circuit Breaker.

El estado actual puede consultarse en `http://localhost:8083/actuator/circuitbreakers`.

## Endpoints principales (vía API Gateway)

| Recurso | Endpoints |
| --- | --- |
| **Usuarios y acceso** | `GET/POST /api/usuarios`, `PUT/DELETE /api/usuarios/{id}`, `POST /api/auth/login` |
| **Pizzas** | `GET /api/pizzas` (solo disponibles), `GET /api/pizzas/admin` (ADMIN), `POST /api/pizzas`, `PUT/DELETE /api/pizzas/{id}` |
| **Ingredientes** | `GET/POST /api/ingredientes`, `GET /api/ingredientes/pizza/{pizzaId}`, `PUT/DELETE /api/ingredientes/{id}` |
| **Pedidos** | `GET/POST /api/pedidos`, `GET /api/pedidos/usuario/{usuarioId}`, `PATCH /api/pedidos/{id}/estado`, `DELETE /api/pedidos/{id}` |

## Estructura del proyecto

```text
pizzeria-microservices/
├── docker-compose.yml              # Orquestación de contenedores y red interna
├── .env                            # Variables de entorno locales 
├── README.md
├── database/
│   └── init.sql                    # Esquema de 4 tablas con FKs y datos iniciales
├── docs/
│   └── DOCUMENTO_PROYECTO_FINAL.md # Informe final con las 7 secciones y diagramas
├── discovery-service/              # Servidor Eureka
├── api-gateway/                    # Spring Cloud Gateway WebFlux
├── user-service/                   # Microservicio de usuarios y login
├── menu-service/                   # Microservicio de pizzas e ingredientes
├── order-service/                  # Microservicio de pedidos + Resilience4j
└── frontend/                       # Aplicación web React + Vite + Nginx
```

## Cómo ejecutar

1. Copiar `.env.example` como `.env` en la raíz y reemplazar `POSTGRES_PASSWORD` y `JWT_SECRET` por valores locales fuertes. En PowerShell:
   ```powershell
   Copy-Item .env.example .env
   ```
   `JWT_SECRET` debe tener al menos 32 bytes. No subir `.env` al repositorio.
2. Con **Docker Desktop** abierto, levantar todo el sistema:
   ```bash
   docker compose up -d --build
   ```
3. Abrir los accesos principales en el navegador:
   - Aplicación web: `http://localhost:3000`
   - API Gateway: `http://localhost:8080`
   - Panel de Eureka: `http://localhost:8761`
   - Circuit Breakers (solo red interna): `http://order-service:8083/actuator/circuitbreakers`

### Cuentas de demostración

Las semillas de desarrollo crean `admin@bellanapoli.com` (`admin123`) y clientes de demostración (`cliente123`). Al iniciar `user-service`, cualquier contraseña de usuario que todavía esté en texto plano se convierte idempotentemente a BCrypt; los usuarios y demás datos se conservan. Estas credenciales son exclusivamente para demostración local y deben cambiarse antes de cualquier despliegue accesible desde una red compartida.

### Puertos publicados

Solo se publican PostgreSQL (`5432`), Eureka (`8761`), Gateway (`8080`) y frontend (`3000`). `user-service`, `menu-service` y `order-service` solo son accesibles dentro de la red Docker; las solicitudes externas pasan por Gateway.

### Compilación y pruebas

Los Dockerfiles ejecutan las comprobaciones durante la construcción:

- Servicios Java: `mvn -B clean verify` (compila y ejecuta las pruebas JUnit disponibles).
- Frontend: `npm ci`, `npm test` y `npm run build`.
- Stack local: `docker compose build` y después `docker compose ps --all`.

El volumen `postgres_data` conserva la base existente. No uses `docker compose down -v` si quieres preservar los datos.

> **Requisitos:** Docker Desktop con Docker Compose habilitado.

## Equipo de desarrollo

<div align="center">

<table>
  <tr>
    <td align="center">
      <a href="https://github.com/SantiagoLopezUV">
        <img src="https://github.com/SantiagoLopezUV.png?size=120" width="120" height="120" style="border-radius:50%" alt="Santiago Lopez"/><br/>
        <sub><b>Santiago Lopez</b></sub>
      </a>
    </td>
    <td align="center">
      <a href="https://github.com/ospina27">
        <img src="https://github.com/ospina27.png?size=120" width="120" height="120" style="border-radius:50%" alt="Alejandro Ospina"/><br/>
        <sub><b>Alejandro Ospina</b></sub>
      </a>
    </td>
  </tr>
</table>

</div>

## Documentación académica

El informe completo del proyecto final se encuentra en [`docs/DOCUMENTO_PROYECTO_FINAL.md`](docs/DOCUMENTO_PROYECTO_FINAL.md).
