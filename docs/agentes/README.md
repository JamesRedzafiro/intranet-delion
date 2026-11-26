# Sistema de Agentes Especializados para Intranet Delion

> **Ecosistema Multi-Agente para Desarrollo, Mejora Continua y Validación de Tesis**  
> *Plataforma de Inteligencia Artificial para Vigilancia Marcaria en INDECOPI*

---

## Equipo de Agentes Especializados

Para garantizar la máxima calidad arquitectónica, velocidad de implementación y rigurosidad metodológica, se han definido y configurado **4 agentes autónomos especializados**:

```mermaid
graph TD
    USER["Usuario / Director de Proyecto"] <--> ORQ["Agente Orquestador (Tech Lead)"]
    ORQ <--> FRONT["Agente Frontend (UI/UX)"]
    ORQ <--> BACK["Agente Backend & ML (Java + Python)"]
    ORQ <--> REV["Agente de Revisión (QA & Metodología)"]
    
    FRONT -.->|"Comunican contratos"| BACK
    BACK -.->|"Valida código y métricas"| REV
    FRONT -.->|"Valida accesibilidad y UX"| REV
```

---

## Resumen de Agentes y Responsabilidades

| Agente | Nombre en Sistema | Rol Principal | Tecnologías Dominadas |
| :--- | :--- | :--- | :--- |
| **Orquestador** | `agente_orquestador` | Tech Lead & Project Manager | Arquitectura global, orquestación multi-agente, contratos REST, gestión de roadmap y tesis |
| **Frontend** | `agente_frontend` | Especialista en UI/UX y Dashboards | HTML5, CSS3, JavaScript, React, Vite, Tailwind CSS, gráficos de radar, accesibilidad |
| **Backend** | `agente_backend` | Especialista en Java Core y Machine Learning | Java 21, Spring Boot, WebClient, Playwright, Python 3.14, FastAPI, PLN fonético, Scikit-learn, joblib |
| **Revisión** | `agente_revision` | Auditor de Calidad, QA y Metodología | JUnit 5, Playwright Test, pytest, Code Review, auditoría de seguridad, validación de benchmarks de tesis |

---

## Cómo Utilizar los Agentes

Los agentes están registrados en el entorno de Antigravity y pueden ser invocados mediante la herramienta `invoke_subagent` o comunicándose a través de mensajes.

### Ejemplos de Flujos de Trabajo:

1. **Desarrollo de un Nuevo Endpoint y su Visualización:**
   * El **Agente Orquestador** planifica el contrato JSON del endpoint `GET /api/alertas`.
   * El **Agente Backend** implementa el controlador REST en Spring Boot y asegura la compilación.
   * El **Agente Frontend** conecta la tabla interactiva de alertas y renderiza el dictamen XAI.
   * El **Agente de Revisión** ejecuta las pruebas unitarias y valida que no existan regresiones.

2. **Optimización del Modelo de Inteligencia Artificial:**
   * El **Agente Backend** calibra nuevos hiperparámetros o incorpora nuevas dimensiones léxicas.
   * El **Agente de Revisión** ejecuta `benchmark_evaluation.py`, compara las matrices de confusión y verifica que el Recall se mantenga en $\ge 95\%$.

---

## Especificaciones Individuales

* [Agente Orquestador](agente_orquestador.md)
* [Agente Frontend](agente_frontend.md)
* [Agente Backend](agente_backend.md)
* [Agente de Revisión](agente_revision.md)
