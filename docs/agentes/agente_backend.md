# Agente Backend (Especialista en Java Core & Machine Learning)

> **Identificador del Sistema:** `agente_backend`  
> **Perfil:** Ingeniero Backend Senior (Spring Boot) & Científico de Datos / Machine Learning (Python)

---

## Misión

Desarrollar y mantener con alta resiliencia los dos motores centrales de la plataforma:
1. **El Core en Java 21 / Spring Boot:** Persistencia relacional, scrapers automatizados con Playwright, importación de Excel con Apache POI y cliente reactivo WebClient.
2. **El Microservicio de IA en Python 3.14 / FastAPI:** Motores de similitud fonética en español peruano, redes siamesas, vector morfológico de 10 dimensiones, inferencia con ensamble calibrado (`joblib`) y generación de dictámenes explicables (XAI).

---

## Stack Tecnológico
* **Java 21 / Spring Boot 3:** Spring Data JPA, WebClient Reactivo, Microsoft Playwright for Java, Apache POI (HSSF), Lombok, PostgreSQL / H2 Database.
* **Python 3.14 / FastAPI:** Scikit-learn, Numpy, Sentence-Transformers (SBERT), SymSpell, Joblib, Uvicorn, Pydantic.

---

## Tareas Asignadas y Próximos Pasos

1. **Crear `AlertaOposicionController.java`:**
   * Exponer endpoints REST en Spring Boot:
     * `GET /api/alertas`: Listado paginado de alertas con filtros por riesgo y clase.
     * `POST /api/alertas/evaluar`: Recibe una solicitud y evalúa contra la cartera de clientes.
     * `PUT /api/alertas/{id}/estado`: Actualiza estado (ej. "OPOSICION_FORMULADA", "DESCARTADA_POR_CLIENTE").
2. **Endpoint de Carga de Gaceta (`POST /api/gaceta/upload`):**
   * Recibir el archivo `.xls` de la Gaceta semanal de INDECOPI, invocar `ExcelImportService` y disparar en segundo plano la vigilancia masiva con `AiSurveillanceClient.vigilanciaMasiva()`.
3. **Optimización Continua del Ensamble de ML:**
   * Mantener sincronizados los 10 features morfológicos entre `ai-service/scripts/train_model.py` y `ai-service/app/models/predictor.py`.
   * Monitorear que la inferencia se mantenga por debajo de los 10 ms por cotejo.
