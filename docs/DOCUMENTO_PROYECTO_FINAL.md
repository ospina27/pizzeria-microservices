# Proyecto Final — Desarrollo de Software III

**Universidad del Valle — Sede Tuluá**  
**Programa:** Tecnología en Desarrollo de Software  
**Materia:** Desarrollo de Software III  
**Docente:** Mg(c). Juan Pablo Pinillos Reina  
**Proyecto:** Sistema Web de Gestión y Pedidos para Pizzería **La Bella Napoli**

---

## 1. Descripción del problema

Las pizzerías locales suelen gestionar su catálogo de productos, ingredientes adicionales, registro de clientes y toma de pedidos mediante procesos manuales, hojas de cálculo o mensajería informal. Esta falta de centralización genera errores en el cálculo de precios, pérdida de trazabilidad sobre el estado de preparación de los pedidos (*Pendiente, En horno, En camino, Entregado*), dificultad para actualizar la disponibilidad del menú en tiempo real y problemas al escalar el negocio en horas pico.

**Usuario final:**
- **Clientes:** Consultan el catálogo actualizado de pizzas e ingredientes, se registran y realizan pedidos a domicilio.
- **Administradores / Personal de cocina:** Gestionan el menú (pizzas e ingredientes), administran usuarios y actualizan el estado de cada pedido en tiempo real.

**Necesidad que resuelve:** Proveer una plataforma web moderna, desacoplada y tolerante a fallos que centralice la operación completa de la pizzería con persistencia relacional y despliegue reproducible mediante contenedores Docker.

---

## 2. Objetivo general de la aplicación

Desarrollar una aplicación web basada en arquitectura de microservicios con Spring Boot y React que permita gestionar el catálogo de pizzas, ingredientes, usuarios y pedidos de una pizzería, garantizando persistencia de datos relacional con Spring Data JPA y despliegue orquestado mediante Docker y Docker Compose.

---

## 3. Objetivos específicos

- Diseñar la estructura de base de datos relacional en PostgreSQL con 4 entidades (`usuarios`, `pizzas`, `ingredientes` y `pedidos`), relaciones de llaves foráneas y datos semilla automatizados (`init.sql`).
- Implementar APIs REST completas bajo el patrón **DTO + Service + Repository** con operaciones CRUD en las 4 entidades del dominio.
- Integrar los microservicios mediante los patrones **API Gateway** (Spring Cloud Gateway), **Service Discovery** (Netflix Eureka) y **Circuit Breaker** (Resilience4j) para comunicación resiliente entre servicios.
- Desarrollar una interfaz web en React (Vite) con menú de navegación, listados dinámicos y formularios de registro/edición consumiendo el API Gateway.
- Contenerizar cada componente con su respectivo `Dockerfile` y orquestar el ecosistema completo con `docker-compose.yml` para iniciar el sistema con un único comando (`docker compose up`).

---

## 4. Justificación de la aplicación

- **¿Por qué se eligió esta temática?** El dominio de una pizzería ofrece una separación natural de responsabilidades en microservicios independientes (usuarios/autenticación, catálogo de menú/ingredientes y procesamiento de pedidos), permitiendo demostrar de manera clara tanto las relaciones JPA en base de datos como la comunicación distribuida entre servicios.
- **¿Qué problema real resuelve?** Elimina la desorganización en la toma de pedidos, automatiza el cálculo de totales según la pizza y cantidad seleccionada, mantiene trazabilidad del estado de entrega y evita que una caída temporal en un servicio detenga completamente el flujo de la aplicación gracias al patrón Circuit Breaker.
- **¿Quién lo usaría?** Emprendimientos gastronómicos, pizzerías artesanales locales, administradores de cocina y clientes finales que desean realizar pedidos desde un navegador web.

---

## 5. Patrón de microservicio utilizado

El sistema combina tres patrones clave de arquitectura de microservicios:

1. **API Gateway (`api-gateway` — Spring Cloud Gateway):** Actúa como punto de entrada único (`http://localhost:8080`). Centraliza el enrutamiento dinámico hacia los microservicios registrados (`/api/usuarios/**`, `/api/auth/**`, `/api/pizzas/**`, `/api/ingredientes/**`, `/api/pedidos/**`) y la configuración global de CORS.
2. **Service Registry / Discovery (`discovery-service` — Netflix Eureka):** Permite que cada microservicio se registre automáticamente al iniciar y que el Gateway y `order-service` descubran instancias mediante nombres lógicos (`lb://user-service`, `lb://menu-service`, `lb://order-service`) sin acoplar direcciones IP fijas.
3. **Circuit Breaker (`order-service` — Resilience4j):** Protege las llamadas HTTP de `order-service` a `user-service` y `menu-service` al crear o actualizar pedidos. Ante interrupciones de red, los *fallbacks* usan referencias locales existentes como caché de último recurso; los errores de negocio (`4xx`) se propagan y no activan el circuito. Si no existe una referencia local válida, la operación responde `503`.
4. **Patrón en capas DTO + Service + Repository:** Aplicado en los tres microservicios de negocio para separar el modelo de persistencia JPA de los contratos JSON expuestos en la API REST.

---

## 6. Arquitectura general

### Diagrama de arquitectura de microservicios

```mermaid
flowchart LR
    U[Navegador Web] --> FE["Frontend React + Nginx (:3000)"]
    FE -->|/api/*| GW["API Gateway (:8080)"]
    GW -.->|Consulta rutas| EU["Eureka Discovery (:8761)"]

    GW -->|lb://user-service| US["user-service (:8081, red interna)"]
    GW -->|lb://menu-service| MS["menu-service (:8082, red interna)"]
    GW -->|lb://order-service| OS["order-service (:8083, red interna)"]

    OS -.->|RestTemplate + Resilience4j Circuit Breaker| US
    OS -.->|RestTemplate + Resilience4j Circuit Breaker| MS

    US --> DB[(PostgreSQL :5432\npizzeria_db)]
    MS --> DB
    OS --> DB
```

### Modelo Entidad-Relación (4 tablas obligatorias con llaves foráneas)

```mermaid
erDiagram
    USUARIOS ||--o{ PEDIDOS : "realiza (FK usuario_id)"
    PIZZAS ||--o{ PEDIDOS : "incluida en (FK pizza_id)"
    PIZZAS ||--o{ INGREDIENTES : "contiene (FK pizza_id)"

    USUARIOS {
        bigint id PK
        varchar nombre
        varchar email UK
        varchar telefono
        varchar direccion
        varchar password
        varchar rol
        boolean activo
        timestamp fecha_registro
    }

    PIZZAS {
        bigint id PK
        varchar nombre UK
        varchar descripcion
        varchar tamano
        numeric precio
        boolean disponible
        varchar imagen_url
    }

    INGREDIENTES {
        bigint id PK
        varchar nombre
        boolean es_extra
        numeric costo_adicional
        boolean disponible
        bigint pizza_id FK
    }

    PEDIDOS {
        bigint id PK
        bigint usuario_id FK
        bigint pizza_id FK
        integer cantidad
        numeric total
        varchar estado
        varchar direccion_entrega
        varchar notas
        timestamp fecha_pedido
    }
```

---

## 7. Conclusiones finales del proyecto

### Dificultades
- **Orden de arranque en contenedores:** Garantizar que los microservicios no fallen al iniciar antes de que PostgreSQL y Eureka estén listos requirió configurar `healthcheck` con `depends_on: condition: service_healthy` en `docker-compose.yml`.
- **Persistencia compartida:** Por requisito académico, los servicios usan una instancia y esquema PostgreSQL compartidos. Cada microservicio es responsable únicamente de sus tablas lógicas; `order-service` mantiene referencias JPA ligeras a usuarios y pizzas para conservar las claves foráneas. Hibernate usa `ddl-auto: validate` y `open-in-view: false`; el esquema existente no se modifica al iniciar los servicios. `database/init.sql` es la fuente de creación para instalaciones nuevas y sus semillas se enlazan por claves naturales, con protección ante duplicados.

### Aprendizajes
- Comprensión práctica de cómo desacoplar un monolito en microservicios independientes comunicados a través de un **API Gateway** y registrados dinámicamente en **Eureka**.
- Implementación de resiliencia en sistemas distribuidos mediante **Resilience4j Circuit Breaker** y monitoreo con **Spring Boot Actuator**.
- Uso de builds multi-etapa en Docker (`maven` → `jre-alpine` y `node` → `nginx-alpine`) para obtener imágenes livianas y reproducibles en cualquier equipo.

### Seguridad implementada

- `user-service` almacena contraseñas con BCrypt. Al iniciar, convierte contraseñas legadas en texto plano a hashes BCrypt de forma idempotente, conservando las filas de usuarios.
- El login emite JWT firmado con HMAC usando `JWT_SECRET`, configurada por entorno y con al menos 32 bytes.
- `api-gateway` valida firma y expiración y aplica autorización por rol. Descarta cabeceras de identidad recibidas del cliente y establece `X-User-Id` y `X-User-Role` desde claims verificados.
- `menu-service` y `order-service` confían en las cabeceras internas del Gateway. Sus puertos no se publican al host.
- El registro público asigna siempre rol `CLIENTE`; la creación administrativa requiere token con rol `ADMIN`.
- CORS restringe el origen a `FRONTEND_ORIGIN`; Actuator del Gateway publica solo `health` e `info`.
- El catálogo público lista únicamente pizzas disponibles. El borrado de una pizza es lógico (`disponible=false`) para preservar las referencias históricas de pedidos; el listado administrativo permite volver a activarla.

### Pruebas y verificación

En la verificación local se construyeron las seis imágenes y se ejecutaron las pruebas Maven y del frontend. Las suites disponibles suman 25 pruebas aprobadas: Gateway (6), User Service (6), Menu Service (3), Order Service (7) y cliente API frontend (3). Los smoke tests HTTP comprobaron login `200`, solicitud protegida sin token `401`, cliente en ruta administrativa `403`, acceso permitido `200`; el frontend respondió `200` y los puertos internos no aceptaron conexiones desde el host. Aún faltan pruebas de repositorio/DB, UI en navegador y recuperación del Circuit Breaker.

### Mejoras futuras
- Añadir pruebas de integración con **Testcontainers** para validar repositorios y persistencia PostgreSQL.
- Probar en navegador formularios, expiración de sesión y navegación por rol.
- Añadir pruebas controladas de apertura, estado semiabierto y recuperación del Circuit Breaker.
- Evolucionar hacia una base de datos independiente por microservicio combinada con mensajería asíncrona (**RabbitMQ** o **Apache Kafka**) para sincronización de eventos de pedidos e inventario.
