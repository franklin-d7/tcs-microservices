# Servicios Bancarios

Solución de la prueba técnica Backend Java. Implementa dos microservicios Spring Boot para clientes, cuentas, movimientos financieros y estados de cuenta. Usa Java 25, Spring Boot 4.1.0, PostgreSQL, RabbitMQ y Docker Compose.

La solución prioriza ownership de datos, trazabilidad financiera, consistencia transaccional y comunicación asíncrona sin compartir bases de datos.

Los módulos Maven y los paquetes Java usan el namespace `com.tcs.bank`.

**Autor: Franklin Rochina**

## Inicio rápido

### Requisitos

- Java 25.
- Docker Engine y Docker Compose 2 o superior.
- Postman, opcionalmente, para ejecutar la colección entregada. 
- Spring Boot 4.1.0

### Ejecutar la solución

1. Crear la configuración local y reemplazar los valores de ejemplo de las contraseñas.

```bash
cp .env.example .env
```

2. Ejecutar todas las pruebas del reactor Maven.

```bash
./mvnw test
```

3. Construir e iniciar la infraestructura y ambos servicios.

```bash
docker compose --env-file .env up --build -d --wait
```

4. Comprobar el estado de los servicios.

```bash
curl http://localhost:8081/actuator/health
curl http://localhost:8082/actuator/health
```

Ambos endpoints deben responder `{"status":"UP"}`.

5. Importar `bank-services.postman_collection.json` en Postman y ejecutar las solicitudes en orden.

### Detener la solución

```bash
docker compose --env-file .env down
```

El comando anterior conserva los volúmenes de PostgreSQL y RabbitMQ. Para eliminar los datos locales y empezar desde cero, usar:

```bash
docker compose --env-file .env down --volumes
```
## Arquitectura

```text
Cliente HTTP
    |
    +--> customer-service ----> customer-postgres
    |          |
    |          | outbox transaccional
    |          v
    |       RabbitMQ
    |          |
    |          v
    +--> account-service -----> account-postgres
               |
               +--> proyección local de clientes + inbox idempotente
```

| Decisión                 | Implementación                                                                                              | Motivo                                                                                       |
| ------------------------ | ----------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------- |
| Separación de dominio    | `customer-service` administra Persona y Cliente; `account-service` administra Cuenta, Movimiento y Reporte. | Cada servicio conserva ownership de sus reglas y datos.                                      |
| Persistencia aislada     | Cada servicio usa su propia instancia PostgreSQL y sus propias migraciones Flyway.                          | No hay tablas, entidades JPA ni claves foráneas entre microservicios.                        |
| Integración asíncrona    | RabbitMQ publica eventos `CustomerChangedEvent`.                                                            | Cuenta no consulta por HTTP ni lee la base de Clientes.                                      |
| Entrega al menos una vez | Outbox en Clientes e inbox idempotente en Cuentas.                                                          | Un evento puede reenviarse sin duplicar la proyección.                                       |
| Orden de eventos         | La proyección sólo acepta una versión de agregado mayor.                                                    | Un evento atrasado no sobrescribe un cambio más reciente.                                    |
| Contrato compartido      | `customer-events-contract` contiene sólo el record versionado del evento, sin dependencias Spring.          | El contrato es explícito y pequeño; los servicios mantienen su implementación independiente. |

### Flujo de integración Cliente -> Cuenta

1. Se crea, actualiza o desactiva un cliente.
2. La misma transacción guarda el cambio y un evento JSON en `customer_outbox_event`.
3. Un publicador programado toma eventos pendientes con `FOR UPDATE SKIP LOCKED`.
4. RabbitMQ confirma la publicación antes de marcar el evento como publicado.
5. `account-service` consume el evento y registra su `eventId` en `customer_event_inbox`.
6. La proyección local de cliente se actualiza sólo si la versión recibida es más nueva.

El identificador compartido entre servicios es `customerIdentifier`, expuesto por `customer-service` como `customerId` para la creación de cuentas. El campo `Persona.id` es interno al bounded context de Clientes y no viaja en eventos.

## Reglas de negocio

| Área                      | Regla                                                                                                                                                      |
| ------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Cliente                   | La identificación es única. Las contraseñas se almacenan con BCrypt y nunca se exponen en respuestas ni eventos.                                           |
| Baja de cliente o cuenta  | `DELETE` realiza una desactivación lógica. El historial permanece disponible.                                                                              |
| Cuenta                    | El `customerId` se establece al crear la cuenta y no puede cambiarse al actualizar sus datos.                                                              |
| Saldo inicial             | Un `initialBalance` distinto de cero crea un movimiento inmutable de tipo `OPENING`.                                                                       |
| Depósito y retiro         | `POST /movimientos` recibe un `value` distinto de cero. Un valor positivo es `CREDIT`; uno negativo es `DEBIT`.                                            |
| Precisión monetaria       | Los importes se manejan con `BigDecimal` y columnas `NUMERIC(19,2)`. Nunca se utiliza `double`.                                                            |
| Saldo insuficiente        | Un débito que dejaría el saldo negativo responde `422 Unprocessable Content` con el detalle exacto `Saldo no disponible`.                                  |
| Concurrencia financiera   | Los movimientos bloquean pesimistamente la cuenta y también usan versionado optimista. Dos débitos concurrentes no pueden consumir el mismo saldo.         |
| Corrección de movimientos | `PUT` revierte el movimiento original y crea uno de reemplazo. `DELETE` crea un movimiento compensatorio. Nunca se elimina historia financiera.            |
| Consistencia eventual     | Una cuenta sólo puede crearse cuando llegó la proyección activa del cliente. Antes de eso responde `503 CUSTOMER_PROJECTION_NOT_READY` y `Retry-After: 1`. |
| Cliente inactivo          | La creación de una cuenta para un cliente proyectado como inactivo responde `409 CUSTOMER_INACTIVE`.                                                       |

## Reporte de estado de cuenta

El reporte usa UTC y un rango inclusivo de fechas.

| Campo            | Significado                                                                                       |
| ---------------- | ------------------------------------------------------------------------------------------------- |
| `openingBalance` | Saldo resultante del último movimiento estrictamente anterior a `from`.                           |
| `closingBalance` | Saldo resultante del último movimiento anterior al inicio del día siguiente a `to`.               |
| `balance`        | Alias de compatibilidad de `closingBalance`. Los nuevos consumidores deben usar `closingBalance`. |
| `movements`      | Movimientos ocurridos entre `from 00:00:00Z` y el instante anterior a `to + 1 día 00:00:00Z`.     |

Si una cuenta no tiene movimientos previos a una frontera, su saldo para esa frontera es `0.00`. Los balances se obtienen con consultas PostgreSQL bulk, sin una consulta por cuenta.

## API REST

Las rutas versionadas son la interfaz recomendada. También se incluyen aliases en español para respetar el enunciado de la prueba.

| Servicio    | Ruta versionada                                                    | Alias en español                                                          | Propósito                                                       |
| ----------- | ------------------------------------------------------------------ | ------------------------------------------------------------------------- | --------------------------------------------------------------- |
| Clientes    | `POST /api/v1/customers`                                           | `POST /clientes`                                                          | Crear un cliente.                                               |
| Clientes    | `GET /api/v1/customers`                                            | `GET /clientes`                                                           | Listar clientes.                                                |
| Clientes    | `GET /api/v1/customers/{id}`                                       | `GET /clientes/{id}`                                                      | Consultar un cliente.                                           |
| Clientes    | `PUT /api/v1/customers/{id}`                                       | `PUT /clientes/{id}`                                                      | Actualizar un cliente.                                          |
| Clientes    | `DELETE /api/v1/customers/{id}`                                    | `DELETE /clientes/{id}`                                                   | Desactivar lógicamente un cliente.                              |
| Cuentas     | `POST /api/v1/accounts`                                            | `POST /cuentas`                                                           | Crear una cuenta usando `customerIdentifier` como `customerId`. |
| Cuentas     | `GET /api/v1/accounts`                                             | `GET /cuentas`                                                            | Listar cuentas.                                                 |
| Cuentas     | `GET /api/v1/accounts/{id}`                                        | `GET /cuentas/{id}`                                                       | Consultar una cuenta.                                           |
| Cuentas     | `PUT /api/v1/accounts/{id}`                                        | `PUT /cuentas/{id}`                                                       | Actualizar número y tipo de cuenta.                             |
| Cuentas     | `DELETE /api/v1/accounts/{id}`                                     | `DELETE /cuentas/{id}`                                                    | Desactivar lógicamente una cuenta.                              |
| Movimientos | `POST /api/v1/movements`                                           | `POST /movimientos`                                                       | Registrar un depósito o retiro.                                 |
| Movimientos | `GET /api/v1/movements/{id}`                                       | `GET /movimientos/{id}`                                                   | Consultar un movimiento.                                        |
| Movimientos | `GET /api/v1/movements?accountId=...`                              | `GET /movimientos?accountId=...`                                          | Listar movimientos de una cuenta.                               |
| Movimientos | `PUT /api/v1/movements/{id}`                                       | `PUT /movimientos/{id}`                                                   | Reemplazar mediante compensación.                               |
| Movimientos | `DELETE /api/v1/movements/{id}`                                    | `DELETE /movimientos/{id}`                                                | Revertir mediante compensación.                                 |
| Reportes    | `GET /api/v1/reports?customerId=...&from=YYYY-MM-DD&to=YYYY-MM-DD` | `GET /reportes?clienteId=...&fechaDesde=YYYY-MM-DD&fechaHasta=YYYY-MM-DD` | Obtener el estado de cuenta por cliente y rango.                |
| Operación   | `GET /actuator/health`                                             | No aplica                                                                 | Consultar salud del servicio.                                   |

Los parámetros ingleses y españoles del reporte pueden usarse de manera equivalente. Si ambos se envían con valores diferentes, la API responde `400 Bad Request` con código `INVALID_REQUEST_PARAMETER`.

Los errores REST se devuelven como `ProblemDetail` e incluyen un campo `code`. Un conflicto de versionado optimista responde `409 Conflict` con código `CONCURRENT_MODIFICATION`.

## Configuración y Docker

`compose.yaml` construye ambos servicios desde Dockerfiles multi-stage:

- La etapa de build usa `eclipse-temurin:25-jdk`.
- La etapa de runtime usa `eclipse-temurin:25-jre`.
- La imagen final contiene sólo el JAR empaquetado.
- Los procesos se ejecutan con el usuario no-root `bank`.

Dentro de Docker Compose, cada servicio accede a su propia base mediante DNS interno:

```text
customer-service -> customer-postgres:5432
account-service  -> account-postgres:5432
ambos servicios  -> rabbitmq:5672
```

| Endpoint expuesto para desarrollo | Variable                        | Puerto por defecto |
| --------------------------------- | ------------------------------- | ------------------ |
| API de Clientes                   | `CUSTOMER_SERVICE_HOST_PORT`    | `8081`             |
| API de Cuentas                    | `ACCOUNT_SERVICE_HOST_PORT`     | `8082`             |
| PostgreSQL de Clientes            | `CUSTOMER_POSTGRES_HOST_PORT`   | `55432`            |
| PostgreSQL de Cuentas             | `ACCOUNT_POSTGRES_HOST_PORT`    | `55433`            |
| RabbitMQ AMQP                     | `RABBITMQ_AMQP_HOST_PORT`       | `5673`             |
| RabbitMQ Management               | `RABBITMQ_MANAGEMENT_HOST_PORT` | `15673`            |

`.env.example` contiene valores locales de ejemplo, URLs de conexión desde el host y controles del publicador/consumidor. Copiarlo a `.env`, reemplazar los placeholders y no versionar ese archivo.

Para validar la sintaxis de Compose sin crear `.env` ni iniciar contenedores:

```bash
docker compose --env-file .env.example config --quiet
```

### Aislamiento para producción

La configuración actual publica puertos de PostgreSQL y RabbitMQ para facilitar pruebas locales. Eso no debe trasladarse a producción.

- No publicar los puertos `5432`, `5672` ni `15672` al host.
- Usar redes privadas separadas para `customer-data`, `account-data` y `messaging`.
- Conectar `customer-service` sólo a `customer-data` y `messaging`.
- Conectar `account-service` sólo a `account-data` y `messaging`.
- Mantener credenciales PostgreSQL independientes y sin permisos cruzados.
- Exponer sólo las APIs HTTP detrás de un reverse proxy con TLS.

RabbitMQ es el mecanismo de integración permitido entre ambos contextos. Ningún microservicio debe leer la base de datos del otro, salvo una necesidad excepcional, temporal y explícitamente gobernada.

## Pruebas y verificación

La suite usa JUnit, Mockito, MockMvc y Testcontainers con PostgreSQL y RabbitMQ reales.

```bash
./mvnw test
```

La verificación cubre, entre otros escenarios:

- Reglas de cliente, hashing BCrypt y validación UTF-8 de contraseñas.
- CRUD de clientes, cuentas y movimientos.
- Unicidad de identificación y número de cuenta.
- Débitos concurrentes y protección contra saldo negativo.
- Apertura, reemplazo y reversa de movimientos.
- Reportes históricos con movimientos posteriores al rango.
- Flyway sobre PostgreSQL real.
- Consumo RabbitMQ, duplicados, eventos atrasados e inbox idempotente.
- Construcción de imágenes Docker y health checks del stack.

La colección Postman cubre el flujo completo y captura automáticamente los identificadores. En Collection Runner, la creación de cuenta reintenta de forma acotada el `503` mientras espera la proyección asíncrona del cliente.

### Pruebas de mutación con PIT

PIT evalúa la capacidad de las pruebas para detectar cambios deliberados en el código: genera mutantes, ejecuta las pruebas unitarias seleccionadas y falla si el porcentaje de mutantes eliminados o de líneas cubiertas queda por debajo del 70 %.

El perfil Maven `mutation` está aislado: no se activa durante `./mvnw test` ni durante el empaquetado normal. Usa `pitest-maven` 1.25.7 y su integración JUnit 5 `pitest-junit5-plugin` 1.2.3, versiones fijadas y verificadas en Maven Central.

| Módulo             | Código mutado                                                           | Pruebas ejecutadas                                                                                             |
| ------------------ | ----------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------- |
| `customer-service` | `domain.model`, `domain.security`                                       | Unitarias de esos paquetes. Incluyen las fronteras UTF-8 de contraseña.                                        |
| `account-service`  | `domain.model`, `ReportApplicationService`, `AccountApplicationService` | Unitarias de dominio y de aplicación con mocks. Incluyen saldo cero, reversas y balances históricos del rango. |

No se mutan controladores, DTOs, entidades JPA, persistencia, configuración ni mensajería: son adaptadores o estructuras de transporte cuyo riesgo se valida mejor con pruebas de integración, MVC y contrato. El perfil además excluye explícitamente pruebas de persistencia, web, mensajería y Testcontainers, por lo que no requiere Docker.

Ejecutar los dos análisis desde la raíz:

```bash
./mvnw --batch-mode --no-transfer-progress -pl customer-service -am -Pmutation test-compile org.pitest:pitest-maven:mutationCoverage
./mvnw --batch-mode --no-transfer-progress -pl account-service -am -Pmutation test-compile org.pitest:pitest-maven:mutationCoverage
```

Los informes HTML se generan en `customer-service/target/pit-reports/index.html` y `account-service/target/pit-reports/index.html`; los datos automatizables quedan en el respectivo `mutations.xml`. El job obligatorio `mutation-tests` de CI ejecuta los mismos comandos en un entorno sin Docker.

## Entregables

| Archivo                                                      | Contenido                                                                                                                                                |
| ------------------------------------------------------------ | -------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `BaseDatos.sql`                                              | Vista reproducible de las migraciones Flyway V1 y V2, separada por base de datos. Flyway sigue siendo la única fuente de verdad para cambios de esquema. |
| `bank-services.postman_collection.json`                      | Colección Postman v2.1 con ciclo de vida de cliente, cuenta, movimientos, reporte y caso de saldo insuficiente.                                          |
| `compose.yaml` y `.env.example`                              | Stack local completo, configuración externa, health checks y puertos configurables.                                                                      |
| `customer-service/Dockerfile` y `account-service/Dockerfile` | Imágenes Java 25 multi-stage con ejecución no-root.                                                                                                      |

## Alcance de seguridad

Las contraseñas de clientes se hashean con BCrypt y no se exponen por API, logs ni eventos. La autenticación y autorización de usuarios no están definidas por el enunciado de la prueba y no se implementan de forma parcial o ficticia.

Para un entorno productivo, el siguiente paso es integrar OIDC/OAuth2, definir roles y permisos, restringir los puertos de infraestructura y administrar secretos mediante un gestor dedicado.
