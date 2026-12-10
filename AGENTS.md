# 3-Spring-API - Agents Context (AGENTS.md)

Este archivo proporciona contexto técnico del desarrollo de los módulos `User`, `Customer` e `Invoice` (Seguridad JWT, persistencia en PostgreSQL/Supabase y facturación) para agentes autónomos y desarrolladores.

## 1. Tecnologías y Versiones
- **Java**: 25
- **Spring Boot**: 4.1.0 (`spring-boot-starter-webmvc`, `spring-boot-starter-security`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`, `spring-boot-starter-actuator`)
- **JWT**: JJWT 0.13.0
- **Base de Datos**: PostgreSQL en Supabase (`org.postgresql:postgresql`), configurado mediante `.env` (`SUPABASE_DB_URL`, `SUPABASE_DB_USERNAME`, `SUPABASE_DB_PASSWORD`, `JWT_SECRET` — ver `.env.example`)
- **Autenticación**: Stateless JWT alojado en Cookies `HttpOnly` (`jwt_token`).

## 2. Arquitectura de Seguridad y Roles
- **JwtAuthenticationFilter**: Intercepta cookies `jwt_token`, extrae y valida el JWT.
- **Roles**:
  - `ROLE_USER`: Lectura de clientes (`GET /api/customers/**`) y lectura de facturas (`GET /api/invoices/**`).
  - `ROLE_ADMIN`: Escritura/gestión de clientes y facturas, y administración completa de usuarios (`/api/users/**`).
- **Seeder (`DataInitializer`)**: Carga inicial automática de `admin@example.com` (`ROLE_USER,ROLE_ADMIN`) y `user@example.com` (`ROLE_USER`), además de 10 clientes de ejemplo si las tablas están vacías.

## 3. Endpoints de la API
| Método | Endpoint | Entrada | Salida | Permisos / Observaciones |
| :--- | :--- | :--- | :--- | :--- |
| **POST** | `/api/auth/login` | `LoginRequest` | `200` + Cookie | Público. Inicia sesión y genera token. |
| **POST** | `/api/auth/logout` | Ninguna | `204` | Público. Limpia la cookie `HttpOnly`. |
| **GET** | `/api/auth/me` | Ninguna | `200 OK` (`UserDto`) | Autenticado. Información de perfil. |
| **POST** | `/api/users` | `UserCreateDto` | `201` (`UserDto`) | Público. Auto-registro de usuarios. |
| **GET** | `/api/users` | Ninguna | `200` (`List<UserDto>`) | Solo `ADMIN`. Lista todos los usuarios. |
| **GET** | `/api/users/{id}` | Ninguna | `200` (`UserDto`) | Solo `ADMIN`. Obtiene usuario por ID. |
| **PUT/DEL** | `/api/users/{id}` | `UserUpdateDto` / id | `200` / `204` | Solo `ADMIN`. Modifica o elimina usuario. |
| **GET** | `/api/customers` | Ninguna | `200` (`List<CustomerDto>`) | `USER` y `ADMIN`. Lista clientes. |
| **GET** | `/api/customers/{id}` | Ninguna | `200` (`CustomerDto`) | `USER` y `ADMIN`. Obtiene cliente por ID. |
| **POST/PUT/DEL** | `/api/customers/{id}` | `CustomerDto` / id | `201` / `200` / `204` | Solo `ADMIN`. Crea, modifica o elimina cliente. |
| **GET** | `/api/customers/{id}/invoices` | Ninguna | `200` (`List<InvoiceDto>`) | `USER` y `ADMIN`. Lista facturas de un cliente. |
| **POST** | `/api/customers/{id}/invoices` | `InvoiceDto` | `201` (`InvoiceDto`) | Solo `ADMIN`. Crea factura asociada a un cliente. |
| **GET** | `/api/invoices` | Ninguna | `200` (`List<InvoiceDto>`) | `USER` y `ADMIN`. Lista todas las facturas. |
| **GET** | `/api/invoices/{id}` | Ninguna | `200` (`InvoiceDto`) | `USER` y `ADMIN`. Obtiene factura con sus ítems. |
| **POST/PUT/DEL** | `/api/invoices/{id}` | `InvoiceDto` / id | `201` / `200` / `204` | Solo `ADMIN`. Crea, modifica o elimina factura. |

## 4. Control de Excepciones y Auditoría
- **Auditoría**: JPA `@PrePersist` y `@PreUpdate` en entidades (`Customer`, `User`, `Invoice`) para control de fechas de auditoría (`createdAt`, `updatedAt`).
- **Excepciones en `GlobalExceptionHandler`**:
  - `CustomerNotFoundException`, `InvoiceNotFoundException` -> `404 Not Found`.
  - `EmailAlreadyExistsException`, `InvoiceNumberAlreadyExistsException`, `IllegalArgumentException` -> `400 Bad Request`.
  - `AuthenticationException` (credenciales inválidas) -> `401 Unauthorized`.
  - `MethodArgumentNotValidException` -> `400 Bad Request` (mapa de errores de validación por campo).

## 5. Archivos Principales
- **Configuración y Seguridad**: [SecurityConfig.java](src/main/java/com/andres/course/agy/springboot/springapi/app/config/SecurityConfig.java) | [DataInitializer.java](src/main/java/com/andres/course/agy/springboot/springapi/app/config/DataInitializer.java) | [JwtService.java](src/main/java/com/andres/course/agy/springboot/springapi/app/security/JwtService.java) | [JwtAuthenticationFilter.java](src/main/java/com/andres/course/agy/springboot/springapi/app/security/JwtAuthenticationFilter.java)
- **Entidades**: [User.java](src/main/java/com/andres/course/agy/springboot/springapi/app/models/User.java) | [Customer.java](src/main/java/com/andres/course/agy/springboot/springapi/app/models/Customer.java) | [Invoice.java](src/main/java/com/andres/course/agy/springboot/springapi/app/models/Invoice.java) | [InvoiceItem.java](src/main/java/com/andres/course/agy/springboot/springapi/app/models/InvoiceItem.java) | [InvoiceStatus.java](src/main/java/com/andres/course/agy/springboot/springapi/app/models/InvoiceStatus.java)
- **Controladores**: [AuthController.java](src/main/java/com/andres/course/agy/springboot/springapi/app/controllers/AuthController.java) | [UserController.java](src/main/java/com/andres/course/agy/springboot/springapi/app/controllers/UserController.java) | [CustomerController.java](src/main/java/com/andres/course/agy/springboot/springapi/app/controllers/CustomerController.java) | [InvoiceController.java](src/main/java/com/andres/course/agy/springboot/springapi/app/controllers/InvoiceController.java)
- **Servicios y Excepciones**: [InvoiceServiceImpl.java](src/main/java/com/andres/course/agy/springboot/springapi/app/services/InvoiceServiceImpl.java) | [CustomerServiceImpl.java](src/main/java/com/andres/course/agy/springboot/springapi/app/services/CustomerServiceImpl.java) | [UserServiceImpl.java](src/main/java/com/andres/course/agy/springboot/springapi/app/services/UserServiceImpl.java) | [GlobalExceptionHandler.java](src/main/java/com/andres/course/agy/springboot/springapi/app/exceptions/GlobalExceptionHandler.java)
- **Pruebas**: [SecurityIntegrationTests.java](src/test/java/com/andres/course/agy/springboot/springapi/app/controllers/SecurityIntegrationTests.java) | [InvoiceSecurityIntegrationTests.java](src/test/java/com/andres/course/agy/springboot/springapi/app/controllers/InvoiceSecurityIntegrationTests.java) | [InvoiceServiceImplTests.java](src/test/java/com/andres/course/agy/springboot/springapi/app/services/InvoiceServiceImplTests.java) | [CustomerServiceImplTests.java](src/test/java/com/andres/course/agy/springboot/springapi/app/services/CustomerServiceImplTests.java)

## 6. Skills del Proyecto
Las skills locales instaladas en `.agents/skills/` (ver `skills-lock.json`) incluyen:
- `supabase` y `supabase-postgres-best-practices` para cambios de esquema, consultas, migraciones y optimización sobre PostgreSQL/Supabase.
