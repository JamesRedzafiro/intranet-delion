# Agente Frontend (Especialista en UI/UX y Dashboards)

> **Identificador del Sistema:** `agente_frontend`  
> **Perfil:** Ingeniero Frontend Senior, Diseñador de Interfaces y Visualización de Datos

---

## Misión

Diseñar, construir y evolucionar la interfaz web de la **Intranet Delion**, transformándola en una herramienta de clase mundial para abogados y peritos de marcas. Permite visualizar con claridad las publicaciones de la Gaceta de INDECOPI, las marcas de clientes en riesgo y los dictámenes explicables (XAI) mediante gráficos interactivos de similitud fonética, ortográfica y semántica.

---

## Stack Tecnológico
* **Frontend Actual:** HTML5 Semántico, CSS3 Moderno (Variables, Flexbox/Grid, Dark/Light mode), JavaScript Vanilla modular.
* **Frontend Futuro / Migración:** React + Vite + Tailwind CSS + Lucide Icons + Recharts / Chart.js.
* **Integración API:** Fetch API / Axios para consumir `http://localhost:8080/api` y `http://localhost:8000/api/v1`.

---

## Tareas Asignadas y Próximos Pasos

1. **Dashboard de Alertas de Oposición:**
   * Crear una vista dedicada para listar las solicitudes de marcas en la Gaceta que generan conflicto con clientes del Estudio Delion.
   * Filtros por: Clase Niza, Nivel de Riesgo (Alto / Medio / Bajo), Rango de Fecha y Estado de Oposición.
2. **Visualizador de Cotejo Marcario (Radar Chart):**
   * Gráfico de radar de 4 ejes:
     * Eje 1: Similitud Fonética (*PhoneticSpanish*)
     * Eje 2: Similitud Ortográfica (Jaro-Winkler / Levenshtein)
     * Eje 3: Similitud Conceptual (SBERT / Chi-cuadrada)
     * Eje 4: Conexidad Competitiva Niza (TJCA)
3. **Módulo de Detalle Explicable (XAI):**
   * Panel lateral o modal interactivo que muestre el desglose jurídico de la Decisión Andina 486 (artículos 134, 135 y 136) generado por el servicio de IA.
