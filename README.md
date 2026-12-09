# pySGRAL

[![CI Build](https://github.com/jpiconcanario-boop/pySGRAL/actions/workflows/ci.yml/badge.svg)](https://github.com/jpiconcanario-boop/pySGRAL/actions/workflows/ci.yml)

Aplicación de escritorio para la gestión de reservación y alquiler de libros (**SGRAL**), desarrollada en Java 21, Swing, Maven y PostgreSQL para el curso *Programación de Aplicaciones de Escritorio* (UNPRG - EPIS, 2026-II).

## Equipo

| Integrante | Rol / Enfoque principal |
| :--- | :--- |
| **Picón Canario, José** | Arquitectura base, conexión PostgreSQL, acceso, importación JSON y circulación |
| **Perales Mondragón, Earvin** | Tablas maestras de catálogo, búsqueda de libros y gestión de multas |
| **Heredia Nazario, Oswaldo** | Lectores, control de ejemplares, reservaciones y reportes |

## Arquitectura

El proyecto sigue una arquitectura estricta de **5 capas** (de arriba hacia abajo, sin dependencias inversas):

```mermaid
flowchart TD
    APP["edu.unprg.app (PySGRAL)"] --> V["vista (Swing JFrame / JInternalFrame)"]
    V --> N["negocio (Validaciones, SHA-256, GSON, Strategy)"]
    N --> D["dao (PreparedStatement, Transacciones JDBC)"]
    D --> C["conexion (Singleton ConexionPostgres)"]
    V -.-> M["modelo (Entidades y DTO)"]
    N -.-> M
    D -.-> M
    C --> PG[("PostgreSQL (bdsgral)")]
```

## Requisitos e instalación local

- **JDK 21** y **Apache Maven** (o NetBeans con Maven integrado)
- **PostgreSQL 15+** (`pgAdmin 4`)

### 1. Base de datos

1. Crear la base de datos **`bdsgral`** (UTF-8) en PostgreSQL.
2. Ejecutar completo el script [`db/bdsgral_postgresql.sql`](db/bdsgral_postgresql.sql).

### 2. Credenciales de conexión

Por defecto [`ConexionPostgres.java`](src/main/java/conexion/ConexionPostgres.java) apunta a `jdbc:postgresql://localhost:5432/bdsgral` con usuario `postgres` y contraseña `123`.

Si tu entorno usa otra clave o puerto, configúralo mediante propiedades JVM en NetBeans (*Properties -> Run -> VM Options*) o variables de entorno, sin modificar el código fuente:

```text
-Dsgral.db.password=tu_clave
```

Variables opcionales: `SGRAL_DB_URL`, `SGRAL_DB_USER`, `SGRAL_DB_PASSWORD`.

### 3. Ejecución

```bash
mvn compile exec:java
```

O abrir el proyecto en Apache NetBeans y ejecutar `PySGRAL` (`F6`).

### Cuentas de prueba (desarrollo)

| Tipo de acceso | Identificador | Contraseña | Rol |
| :--- | :--- | :--- | :--- |
| Personal de Biblioteca | `admin` | `admin123` | `ADMIN` |
| Personal de Biblioteca | `biblio` | `biblio123` | `BIBLIOTECARIO` |
| Lector (Terminal de Sala) | `LEC-001` o `71234567` | `lector123` | `LECTOR` |

## Estado de módulos

| Módulo | Alcance | Estado |
| :--- | :--- | :---: |
| Autenticación y roles | Inicio de sesión (`ADMIN`, `BIBLIOTECARIO`, `LECTOR`), control de menú MDI | Completado |
| Usuarios y Parámetros | Mantenimiento de cuentas internas y parámetros del sistema | Pendiente |
| Catálogo base | Categorías (CRUD + filtro), carga masiva JSON con [`db/lote_libros_ejemplo.json`](db/lote_libros_ejemplo.json) | Completado |
| Catálogo extendido | Editoriales, Autores, alta manual de Libros y control de Ejemplares | Pendiente |
| Buscador de libros | Filtrado combinado por título, autor, categoría, año y disponibilidad | Completado |
| Lectores y Circulación | Registro de lectores, reservaciones (48 h), préstamos, devoluciones y multas | Pendiente |
| Reportes y Pruebas | Reportes exportables y pruebas automatizadas | Pendiente |

## Flujo de colaboración en GitHub

1. Crear una rama desde `main` por cada funcionalidad (`feature/<modulo>`).
2. No editar un mismo archivo `.form` entre dos personas en paralelo.
3. Abrir un **Pull Request** hacia `main` y verificar que pase el check de **CI Build** antes de fusionar.
