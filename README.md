# 3-Spring-API — Backend de Gestión de Clientes, Usuarios y Facturación

API REST desarrollada con **Spring Boot 4.1.0** y **Java 25** para la gestión integral de usuarios, clientes y facturación. Implementa autenticación *stateless* basada en **JWT almacenado en cookies HttpOnly**, control de acceso por roles (`ROLE_USER` y `ROLE_ADMIN`), validación de entrada con Jakarta Validation y persistencia con **Spring Data JPA / Hibernate** sobre **PostgreSQL (Supabase)**.

## Stack Tecnológico

- **Lenguaje**: Java 25
- **Framework**: Spring Boot 4.1.0 (`webmvc`, `security`, `data-jpa`, `validation`, `actuator`)
- **Seguridad**: Spring Security + JJWT 0.13.0 (JWT en cookies `HttpOnly`)
- **Base de Datos**: PostgreSQL (Supabase)
- **Gestor de Dependencias / Build**: Maven Wrapper (`mvnw` / `mvnw.cmd`)

## Funcionalidades Principales

- **Autenticación (`/api/auth`)**: Login con emisión de cookie `jwt_token` `HttpOnly`, logout con limpieza de cookie y consulta del perfil autenticado (`/me`).
- **Gestión de Usuarios (`/api/users`)**: Auto-registro público (`POST /api/users`) y administración completa (`GET`, `PUT`, `DELETE`) restringida a `ROLE_ADMIN`.
- **Gestión de Clientes (`/api/customers`)**: Consulta para `ROLE_USER` y `ROLE_ADMIN`; creación, actualización y eliminación restringida a `ROLE_ADMIN`.
- **Sistema de Facturación (`/api/invoices` y `/api/customers/{id}/invoices`)**: Creación, edición, eliminación y consulta de facturas con estados (`PENDING`, `PAID`, `OVERDUE`, `CANCELLED`), líneas de detalle (`InvoiceItem`), cálculo de totales y validación de número de factura único.
- **Carga Inicial (`DataInitializer`)**: Crea automáticamente usuarios de prueba (`admin@example.com` / `admin123` y `user@example.com` / `user123`) y 10 clientes iniciales cuando la base de datos está vacía.
- **Manejo Global de Errores (`GlobalExceptionHandler`)**: Respuestas estructuradas para `400`, `401` y `404`.

## Configuración

1. Copia `.env.example` a `.env` en la raíz del proyecto:
   ```properties
   SUPABASE_DB_URL=jdbc:postgresql://<host>:5432/postgres?sslmode=require
   SUPABASE_DB_USERNAME=postgres.<project_ref>
   SUPABASE_DB_PASSWORD=<your_supabase_password>
   JWT_SECRET=<your_256_bit_jwt_secret>
   CORS_ALLOWED_ORIGINS=http://localhost:5173,http://localhost:4200,http://localhost:3000
   ```
2. `application.properties` importa automáticamente `.env` (`spring.config.import=optional:file:.env[.properties]`).

## Ejecución y Pruebas

```powershell
# Ejecutar la aplicación
.\mvnw.cmd spring-boot:run

# Ejecutar las pruebas
.\mvnw.cmd test
```

## Endpoints Principales

| Método | Endpoint | Permisos | Descripción |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/auth/login` | Público | Inicia sesión y emite cookie JWT |
| `POST` | `/api/auth/logout` | Público | Cierra sesión y limpia la cookie |
| `GET` | `/api/auth/me` | Autenticado | Devuelve el usuario actual |
| `POST` | `/api/users` | Público | Registro de usuario |
| `GET/PUT/DEL` | `/api/users/**` | `ROLE_ADMIN` | Administración de usuarios |
| `GET` | `/api/customers/**` | `USER`, `ADMIN` | Consulta de clientes y sus facturas |
| `POST/PUT/DEL` | `/api/customers/**` | `ROLE_ADMIN` | Gestión de clientes y creación de facturas por cliente |
| `GET` | `/api/invoices/**` | `USER`, `ADMIN` | Consulta de facturas |
| `POST/PUT/DEL` | `/api/invoices/**` | `ROLE_ADMIN` | Creación, edición y eliminación de facturas |
