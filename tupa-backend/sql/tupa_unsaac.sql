-- TUPA UNSAAC: esquema y datos iniciales (MySQL 8)
-- Ejecutar en MySQL Workbench (abrir el archivo y pulsar el rayo) o con:  mysql -u root -p < tupa_unsaac.sql
-- Contraseña de todos los usuarios de ejemplo: Tupa2026!

SET NAMES utf8mb4;
CREATE DATABASE IF NOT EXISTS tupa_unsaac CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE tupa_unsaac;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS notificacion, historial, documento, tramite, requisito, procedimiento, categoria, usuario, carrera, facultad, oficina;
SET FOREIGN_KEY_CHECKS = 1;

CREATE TABLE facultad (
  id      INT AUTO_INCREMENT PRIMARY KEY,
  nombre  VARCHAR(150) NOT NULL UNIQUE
) ENGINE=InnoDB;

CREATE TABLE carrera (
  id          INT AUTO_INCREMENT PRIMARY KEY,
  facultad_id INT NOT NULL,
  nombre      VARCHAR(150) NOT NULL,
  UNIQUE (facultad_id, nombre),
  FOREIGN KEY (facultad_id) REFERENCES facultad(id)
) ENGINE=InnoDB;

CREATE TABLE oficina (
  id      INT AUTO_INCREMENT PRIMARY KEY,
  nombre  VARCHAR(120) NOT NULL UNIQUE
) ENGINE=InnoDB;

CREATE TABLE usuario (
  id              INT AUTO_INCREMENT PRIMARY KEY,
  codigo          VARCHAR(11)  NOT NULL UNIQUE,            -- código de alumno, DNI o RUC (6 a 11 dígitos)
  tipo_documento  VARCHAR(10)  NOT NULL DEFAULT 'DNI',
  nombres         VARCHAR(150) NOT NULL,
  correo          VARCHAR(120) NOT NULL UNIQUE,
  telefono        CHAR(9),
  direccion       VARCHAR(200),
  facultad_id     INT,
  carrera_id      INT,
  rol             VARCHAR(10)  NOT NULL DEFAULT 'USUARIO',
  oficina_id      INT,
  clave_hash      VARCHAR(100) NOT NULL,                   -- BCrypt: nunca se guarda la contraseña en texto
  activo          BOOLEAN      NOT NULL DEFAULT TRUE,
  creado_en       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT ck_tipo_doc CHECK (tipo_documento IN ('DNI','RUC','CODIGO','EXTRANJERO')),
  CONSTRAINT ck_codigo   CHECK (codigo REGEXP '^[0-9]{6,11}$'),
  CONSTRAINT ck_telefono CHECK (telefono IS NULL OR telefono REGEXP '^[0-9]{9}$'),
  CONSTRAINT ck_rol      CHECK (rol IN ('USUARIO','OFICINA','ADMIN')),
  CONSTRAINT ck_oficina_rol CHECK ((rol = 'OFICINA' AND oficina_id IS NOT NULL) OR (rol <> 'OFICINA' AND oficina_id IS NULL)),
  FOREIGN KEY (facultad_id) REFERENCES facultad(id),
  FOREIGN KEY (carrera_id)  REFERENCES carrera(id),
  FOREIGN KEY (oficina_id)  REFERENCES oficina(id)
) ENGINE=InnoDB;

CREATE TABLE categoria (
  id      INT AUTO_INCREMENT PRIMARY KEY,
  nombre  VARCHAR(100) NOT NULL UNIQUE
) ENGINE=InnoDB;

CREATE TABLE procedimiento (
  id            INT AUTO_INCREMENT PRIMARY KEY,
  categoria_id  INT NOT NULL,
  oficina_id    INT NOT NULL,
  nombre        VARCHAR(200) NOT NULL,
  costo         DECIMAL(8,2) NOT NULL DEFAULT 0,
  plazo_dias    INT NOT NULL,
  activo        BOOLEAN NOT NULL DEFAULT TRUE,
  UNIQUE (categoria_id, nombre),
  CONSTRAINT ck_costo CHECK (costo >= 0),
  CONSTRAINT ck_plazo CHECK (plazo_dias > 0),
  FOREIGN KEY (categoria_id) REFERENCES categoria(id),
  FOREIGN KEY (oficina_id)   REFERENCES oficina(id)
) ENGINE=InnoDB;

CREATE TABLE requisito (
  id                INT AUTO_INCREMENT PRIMARY KEY,
  procedimiento_id  INT NOT NULL,
  descripcion       VARCHAR(200) NOT NULL,
  obligatorio       BOOLEAN NOT NULL DEFAULT TRUE,
  FOREIGN KEY (procedimiento_id) REFERENCES procedimiento(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE tramite (
  id                INT AUTO_INCREMENT PRIMARY KEY,
  codigo            VARCHAR(16) NOT NULL UNIQUE,           -- EXP-2026-0001
  usuario_id        INT NOT NULL,
  procedimiento_id  INT NOT NULL,
  tipo_documento    VARCHAR(30) NOT NULL,                  -- Solicitud, Carta, Oficio, Informe
  numero_documento  VARCHAR(40),
  asunto            VARCHAR(200) NOT NULL,
  aclaracion        VARCHAR(180),
  clave_pago        VARCHAR(10),
  estado            VARCHAR(12) NOT NULL DEFAULT 'Registrado',
  fecha_registro    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT ck_aclaracion CHECK (aclaracion IS NULL OR CHAR_LENGTH(aclaracion) >= 10),
  CONSTRAINT ck_clave_pago CHECK (clave_pago IS NULL OR clave_pago REGEXP '^[0-9]{4,10}$'),
  CONSTRAINT ck_estado_tramite CHECK (estado IN ('Registrado','En revisión','Observado','Aprobado','Finalizado')),
  FOREIGN KEY (usuario_id)       REFERENCES usuario(id),
  FOREIGN KEY (procedimiento_id) REFERENCES procedimiento(id)
) ENGINE=InnoDB;

CREATE TABLE documento (
  id              INT AUTO_INCREMENT PRIMARY KEY,
  tramite_id      INT NOT NULL,
  requisito_id    INT,
  nombre_archivo  VARCHAR(200) NOT NULL,
  ruta_archivo    VARCHAR(400) NOT NULL,                   -- nombre con el que se guardó en la carpeta de archivos
  tamano_bytes    BIGINT NOT NULL,
  estado          VARCHAR(10) NOT NULL DEFAULT 'Pendiente',
  observacion     VARCHAR(300),
  subido_en       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT ck_tamano    CHECK (tamano_bytes > 0 AND tamano_bytes <= 52428800),   -- máx. 50 MB
  CONSTRAINT ck_extension CHECK (LOWER(nombre_archivo) REGEXP '\\.(pdf|zip|rar|xls|xlsx|doc|docx)$'),
  CONSTRAINT ck_estado_doc CHECK (estado IN ('Pendiente','Validado','Observado')),
  CONSTRAINT ck_obs CHECK (estado <> 'Observado' OR CHAR_LENGTH(IFNULL(observacion,'')) >= 5),
  FOREIGN KEY (tramite_id)   REFERENCES tramite(id) ON DELETE CASCADE,
  FOREIGN KEY (requisito_id) REFERENCES requisito(id)
) ENGINE=InnoDB;

CREATE TABLE historial (
  id          INT AUTO_INCREMENT PRIMARY KEY,
  tramite_id  INT NOT NULL,
  usuario_id  INT,                                          -- quien realizó el cambio
  estado      VARCHAR(12) NOT NULL,
  detalle     VARCHAR(300) NOT NULL,
  fecha       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (tramite_id) REFERENCES tramite(id) ON DELETE CASCADE,
  FOREIGN KEY (usuario_id) REFERENCES usuario(id)
) ENGINE=InnoDB;

CREATE TABLE notificacion (
  id          INT AUTO_INCREMENT PRIMARY KEY,
  usuario_id  INT NOT NULL,
  tramite_id  INT,
  mensaje     VARCHAR(300) NOT NULL,
  leida       BOOLEAN NOT NULL DEFAULT FALSE,
  fecha       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (usuario_id) REFERENCES usuario(id) ON DELETE CASCADE,
  FOREIGN KEY (tramite_id) REFERENCES tramite(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE INDEX ix_tramite_usuario ON tramite(usuario_id);
CREATE INDEX ix_tramite_estado ON tramite(estado);
CREATE INDEX ix_documento_tramite ON documento(tramite_id);
CREATE INDEX ix_historial_tramite ON historial(tramite_id);
CREATE INDEX ix_notif_usuario ON notificacion(usuario_id, leida);

-- ===== Datos iniciales =====
INSERT INTO facultad(nombre) VALUES
 ('Facultad de Ingeniería Eléctrica, Electrónica, Informática y Mecánica'),('Facultad de Ingeniería Civil'),('Facultad de Arquitectura'),
 ('Facultad de Ciencias Administrativas y Turismo'),('Facultad de Derecho y Ciencias Sociales'),('Facultad de Educación y Ciencias de la Comunicación'),
 ('Facultad de Medicina y Odontología'),('Facultad de Contabilidad'),('Facultad de Economía'),('Facultad de Ciencias');
INSERT INTO carrera(facultad_id,nombre) VALUES
 (1,'Ingeniería Informática y de Sistemas'),(1,'Ingeniería Eléctrica'),(1,'Ingeniería Electrónica'),(1,'Ingeniería Mecánica'),
 (2,'Ingeniería Civil'),(3,'Arquitectura'),(4,'Administración'),(4,'Turismo'),(5,'Derecho'),(5,'Ciencia Política'),
 (6,'Educación Primaria'),(6,'Ciencias de la Comunicación'),(7,'Medicina Humana'),(7,'Odontología'),(8,'Contabilidad'),(9,'Economía'),(10,'Física'),(10,'Matemática');

INSERT INTO oficina(nombre) VALUES ('Dirección de Escuela'),('Secretaría Académica'),('Registro Académico'),('Secretaría General');
INSERT INTO categoria(nombre) VALUES ('Facultades (estudiantes)'),('Dirección de Registro y Servicios Académicos'),('Trámites exonerados de pago');

INSERT INTO procedimiento(categoria_id,oficina_id,nombre,costo,plazo_dias) VALUES
 (1,1,'Constancia de estudios',10.00,3),
 (1,2,'Constancia de egresado',25.00,5),
 (2,3,'Rectificación de matrícula',15.00,2),
 (2,3,'Certificado de notas',20.00,4),
 (1,1,'Licencia de estudios',30.00,7),
 (2,2,'Duplicado de carné universitario',12.00,5),
 (3,4,'Solicitud de información pública',0.00,7),
 (3,4,'Recurso de reconsideración',0.00,15);

INSERT INTO requisito(procedimiento_id,descripcion) VALUES
 (1,'Solicitud dirigida al director'),(1,'Copia de DNI'),(1,'Voucher de pago'),
 (2,'Solicitud dirigida al decano'),(2,'Copia de DNI'),(2,'Voucher de pago'),
 (3,'Solicitud'),(3,'Ficha de matrícula'),(3,'Voucher de pago'),
 (4,'Solicitud'),(4,'Copia de DNI'),(4,'Voucher de pago'),
 (5,'Solicitud con motivo'),(5,'Copia de DNI'),(5,'Documento sustentatorio'),(5,'Voucher de pago'),
 (6,'Solicitud'),(6,'Declaración jurada de pérdida'),(6,'Voucher de pago'),
 (7,'Solicitud'),(7,'Copia de DNI'),
 (8,'Recurso fundamentado'),(8,'Copia de DNI');

-- Usuarios de ejemplo (contraseña de todos: Tupa2026!)
INSERT INTO usuario(codigo,tipo_documento,nombres,correo,telefono,facultad_id,carrera_id,rol,oficina_id,clave_hash) VALUES
 ('10000001','DNI','Administrador TUPA','admin@unsaac.edu.pe',NULL,NULL,NULL,'ADMIN',NULL,'$2a$10$XIBnVW8UBYxFXennABu29e5dd5YwsEopodm2lDNUn9yw4L5EsMRsG'),
 ('20000001','DNI','Personal Dirección de Escuela','escuela@unsaac.edu.pe',NULL,NULL,NULL,'OFICINA',1,'$2a$10$XIBnVW8UBYxFXennABu29e5dd5YwsEopodm2lDNUn9yw4L5EsMRsG'),
 ('20000002','DNI','Personal Secretaría Académica','secretaria@unsaac.edu.pe',NULL,NULL,NULL,'OFICINA',2,'$2a$10$XIBnVW8UBYxFXennABu29e5dd5YwsEopodm2lDNUn9yw4L5EsMRsG'),
 ('20000003','DNI','Personal Registro Académico','registro@unsaac.edu.pe',NULL,NULL,NULL,'OFICINA',3,'$2a$10$XIBnVW8UBYxFXennABu29e5dd5YwsEopodm2lDNUn9yw4L5EsMRsG'),
 ('20000004','DNI','Personal Secretaría General','general@unsaac.edu.pe',NULL,NULL,NULL,'OFICINA',4,'$2a$10$XIBnVW8UBYxFXennABu29e5dd5YwsEopodm2lDNUn9yw4L5EsMRsG'),
 ('210369','CODIGO','Jack Eliezer Ttito Huaman','210369@unsaac.edu.pe','951234567',1,1,'USUARIO',NULL,'$2a$10$XIBnVW8UBYxFXennABu29e5dd5YwsEopodm2lDNUn9yw4L5EsMRsG'),
 ('215719','CODIGO','Brayan Isau Choque Mamani','215719@unsaac.edu.pe','987654321',1,1,'USUARIO',NULL,'$2a$10$XIBnVW8UBYxFXennABu29e5dd5YwsEopodm2lDNUn9yw4L5EsMRsG'),
 ('215275','CODIGO','Orlando Cochama Bornas','215275@unsaac.edu.pe','964321876',1,1,'USUARIO',NULL,'$2a$10$XIBnVW8UBYxFXennABu29e5dd5YwsEopodm2lDNUn9yw4L5EsMRsG'),
 ('230253','CODIGO','Franklin Gilberto Mamani Condori','230253@unsaac.edu.pe','956781234',1,1,'USUARIO',NULL,'$2a$10$XIBnVW8UBYxFXennABu29e5dd5YwsEopodm2lDNUn9yw4L5EsMRsG'),
 ('230251','CODIGO','Dominic Jair Delgado Huamputupa','230251@unsaac.edu.pe','945612378',1,1,'USUARIO',NULL,'$2a$10$XIBnVW8UBYxFXennABu29e5dd5YwsEopodm2lDNUn9yw4L5EsMRsG');
