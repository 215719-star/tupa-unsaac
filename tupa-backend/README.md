# TUPA UNSAAC – Backend (API REST)

Spring Boot 4 · Java 17 · Spring Security + JWT · JPA/Hibernate · MySQL 8

## Ejecutar en local
1. Crear la base de datos con el script (carga catálogo, 10 usuarios de ejemplo):
   `mysql -u root -p < sql/tupa_unsaac.sql`  (o abrirlo en MySQL Workbench y pulsar el rayo).
2. Configurar variables (opcional, hay valores por defecto para desarrollo): ver `.env.example`.
3. Importar como *Existing Maven Project* en Spring Tools / Eclipse y ejecutar `TupaApplication`,
   o por consola: `mvn spring-boot:run`.
4. Probar: http://localhost:8080/api/salud  →  `{"estado":"ok"}`

## Usuarios de ejemplo (contraseña `Tupa2026!`)
| Rol | Código |
|---|---|
| Administrador | 10000001 |
| Oficina (Escuela / Sec. Académica / Registro / Sec. General) | 20000001 / 20000002 / 20000003 / 20000004 |
| Usuarios (estudiantes) | 210369, 215719, 215275, 230253, 230251 |

## Pruebas
`mvn test`  →  55 pruebas (servicios y controladores). En Spring Tools: clic derecho al proyecto → Run As → JUnit Test.

## Variables de entorno
| Variable | Uso | Por defecto |
|---|---|---|
| `PORT` | Puerto HTTP | 8080 |
| `DB_URL` | URL JDBC de MySQL | `jdbc:mysql://localhost:3306/tupa_unsaac?...` |
| `DB_USUARIO` / `DB_CLAVE` | Credenciales de la base | root / root |
| `JWT_SECRETO` | Clave de firma HS256 (**cámbiala en producción**) | clave de desarrollo |
| `CORS_ORIGENES` | URL(s) del frontend, separadas por coma | http://localhost:5173 |
| `UPLOADS_DIR` | Carpeta donde se guardan los archivos subidos | `uploads` |

## Docker
`docker build -t tupa-backend .` y `docker run -p 8080:8080 --env-file .env tupa-backend`.
`docker-compose.yml` levanta MySQL + backend + frontend (el frontend debe estar en la carpeta `../tupa-frontend`):
`docker compose up --build` → web en http://localhost:5173.

## Endpoints principales
Públicos: `POST /api/auth/login`, `POST /api/auth/registro`, `GET /api/procedimientos`, `/api/categorias`, `/api/oficinas`, `/api/facultades`.
Usuario: `POST /api/tramites`, `GET /api/tramites/mis`, `GET /api/tramites/seguimiento/{codigo}`, `POST /api/documentos/{id}/subsanar`, `/api/notificaciones`.
Oficina/Admin: `GET /api/bandeja`, `PUT /api/documentos/{id}/validar|observar`, `PUT /api/tramites/{id}/estado`, `/api/reportes/resumen`, `/api/reportes/tramites.csv`.
Admin: `/api/mantenimiento/{categorias,oficinas,procedimientos,personal}`.
