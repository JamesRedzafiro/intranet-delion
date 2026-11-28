# Alerta Marcaria — Intranet & AI Surveillance Platform

> **Plataforma de Vigilancia Tecnológica Marcaria, Automatización de Gaceta y Proyección de Oposiciones en INDECOPI**  
> *Desarrollado para Estudio Delion (Abogados en Propiedad Intelectual desde 1984)*  
> *Proyecto de Investigación y Tesis de Ingeniería y Derecho — Lima, Perú (2026)*

---

## Descripción General

**Intranet Delion** es una plataforma tecnológica que combina automatización web (RPA con Playwright) e Inteligencia Artificial (Procesamiento de Lenguaje Natural en español y Aprendizaje Supervisado) para proteger los activos intangibles de los clientes del Estudio Delion.

El sistema audita de manera desatendida las publicaciones de la **Gaceta Electrónica de Propiedad Industrial de INDECOPI**, detectando con anticipación solicitudes que vulneren marcas registradas y proyectando la viabilidad de formular oposición con un **97.73% de exhaustividad (Recall)** y solo **2.27% de omisión**, superando ampliamente a los algoritmos clásicos como Levenshtein (81.82% de omisión).

---

## Arquitectura del Sistema

```mermaid
graph TD
    subgraph "INDECOPI / Fuentes Externas"
        GACETA["Gaceta Electrónica Semanal"]
        RESOLUCIONES["Buscador de Jurisprudencia (PDFs)"]
    end

    subgraph "Backend Core (Spring Boot / Java 21)"
        SCRAPER["Scrapers Playwright (Headless Chromium)"]
        EXCEL_SERVICE["ExcelImportService (Apache POI)"]
        SURVEILLANCE["AiSurveillanceClient (WebClient)"]
        DB[(PostgreSQL / H2 Database)]
    end

    subgraph "Microservicio IA (FastAPI / Python 3.14)"
        NLP["PLN Fonético (PhoneticSpanish) + Ortográfico + Semántico"]
        NICE["Matriz de Conexidad de Clases Niza"]
        MORPH["Vector Morfológico (Longitud, Sílabas, Marcas Cortas)"]
        MODEL["Ensamble Calibrado (trained_classifier.joblib)"]
        XAI["Generador de Explicabilidad Jurídica (XAI)"]
    end

    subgraph "Capa de Presentación"
        UI["Frontend Intranet Delion (Dashboard Web)"]
    end

    GACETA --> SCRAPER
    RESOLUCIONES --> SCRAPER
    SCRAPER --> EXCEL_SERVICE
    EXCEL_SERVICE --> DB
    SURVEILLANCE <-->|"REST API / HTTP JSON"| NLP
    NLP --> NICE --> MORPH --> MODEL --> XAI
    SURVEILLANCE --> DB
    DB --> UI
```

---

## Inicio Rápido

### Requisitos Previos
* **Java 21** (JDK) y **Maven 3.9+**
* **Python 3.12+** (probado con Python 3.14)
* **Navegador Chromium** (instalado automáticamente por Playwright)

---

### 1. Iniciar el Microservicio de IA (Python / FastAPI)

```bash
cd ai-service

# Crear y activar entorno virtual
python -m venv .venv
.\.venv\Scripts\activate   # En Windows

# Instalar dependencias
pip install -r requirements.txt

# Iniciar servidor FastAPI (Puerto 8000)
uvicorn app.main:app --host 0.0.0.0 --port 8000 --reload
```
* Swagger UI interactivo: `http://localhost:8000/docs`
* Health Check: `http://localhost:8000/health`

---

### 2. Iniciar el Backend Principal (Java / Spring Boot)

En una nueva terminal:

```bash
# Compilar y ejecutar la aplicación (Puerto 8080)
mvn spring-boot:run
```

---

### 3. Abrir la Interfaz de Usuario (Frontend)

Abre directamente el archivo `frontend/index.html` en tu navegador o mediante un servidor local (ej. Live Server o extensión de VSCode).

---

## Estructura del Repositorio

```
intranet-delion/
├── README.md                      # Presentación general y arranque rápido
├── docs/                          # Centro de Documentación Integral
│   ├── RESUMEN_Y_ESTADO_PROYECTO.md  # Estado de avance, lo creado, pendiente y futuro
│   ├── BENCHMARK_Y_METODOLOGIA_TESIS.md # Resultados de tesis y comparativa multi-algoritmo
│   ├── ARQUITECTURA_Y_METODOS.md     # Catálogo técnico de clases, métodos y endpoints
│   ├── PLAN_DE_PRUEBAS_Y_TESTS.md    # Guía de testing con JUnit 5 y Playwright
│   └── agentes/                   # Configuración y prompts de Agentes Especializados
│       ├── README.md
│       ├── agente_orquestador.md
│       ├── agente_frontend.md
│       ├── agente_backend.md
│       └── agente_revision.md
├── src/                           # Código fuente Java / Spring Boot
│   ├── main/java/com/delion/intranet/
│   │   ├── client/                # AiSurveillanceClient (WebClient reactivo)
│   │   ├── dto/                   # Data Transfer Objects
│   │   ├── model/                 # Entidades JPA (Marca, MarcaCliente, AlertaOposicion)
│   │   ├── repository/            # Interfaces Spring Data JPA
│   │   ├── scraper/               # Automatización web (Playwright)
│   │   └── service/               # Lógica de negocio (Excel, Marcas)
│   └── test/java/                 # Suite de pruebas automatizadas
├── ai-service/                    # Microservicio Python de Inteligencia Artificial
│   ├── app/                       # Aplicación FastAPI, motores PLN y modelos
│   ├── data/                      # 1,164 PDFs descargados y Datasets CSV consolidados
│   └── scripts/                   # Scripts de entrenamiento y benchmark de tesis
└── frontend/                      # Dashboard web de la Intranet Delion
```

---

## Documentación Detallada

Para consultar la documentación técnica completa del proyecto:

1. **[Resumen Ejecutivo y Estado de Avance](docs/RESUMEN_Y_ESTADO_PROYECTO.md):** Inventario de lo creado, lo que falta terminar y lo que falta iniciar.
2. **[Benchmark Científico y Metodología de Tesis](docs/BENCHMARK_Y_METODOLOGIA_TESIS.md):** Tablas de resultados comparativos (Levenshtein, Jaro-Winkler, Metaphone vs Sistema Propuesto).
3. **[Arquitectura Técnica y Métodos](docs/ARQUITECTURA_Y_METODOS.md):** Explicación detallada de todas las clases, métodos y contratos REST.
4. **[Plan de Pruebas y Testing](docs/PLAN_DE_PRUEBAS_Y_TESTS.md):** Catálogo de pruebas unitarias, integración y arnés de evaluación.
5. **[Agentes Especializados](docs/agentes/README.md):** Roles y especificaciones de los agentes para mejora continua del código.
