# ticket-backend

Microservicio REST (Spring Boot 3.5, Java 17) para la app de tickets de mantención. Maneja cuentas (JWT + BCrypt), tickets, respuestas del administrador y archivos adjuntos.

Documentación completa de la API y la arquitectura: ver `docs/DOCUMENTACION_TECNICA.md` en el repositorio de la app.

## Ejecutar

```
mvn spring-boot:run        # usa H2 en memoria si no hay variables de entorno
mvn test                   # pruebas unitarias e integración
```

## Variables de entorno

| Variable | Descripción | Por defecto |
|---|---|---|
| `DB_URL` | URL JDBC (`jdbc:postgresql://host/db?sslmode=require`) | H2 en memoria |
| `DB_USER` / `DB_PASSWORD` | Credenciales de la base | `sa` / vacío |
| `JWT_SECRET` | Secreto para firmar tokens (≥ 32 caracteres) | valor de desarrollo (**cámbialo**) |
| `ADMIN_CORREO` | Correo que se registra como administrador | `admin@colegio.cl` |
| `PORT` | Puerto HTTP (Render lo define solo) | `8080` |

## Docker

```
docker build -t ticket-backend .
docker run -p 8080:8080 ticket-backend
```

## Endpoints

Ver tabla en la documentación técnica. Comprobación rápida: `GET /api/salud`.
