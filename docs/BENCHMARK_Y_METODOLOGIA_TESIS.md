# Metodología Experimental y Benchmark Científico de Tesis

> **Título de la Investigación:**  
> *"Sistema de Vigilancia Tecnológica Basado en Procesamiento de Lenguaje Natural Multidimensional y Ensamble Supervisado para la Detección y Proyección de Conflictos Marcarios en INDECOPI"*  
> **Lugar y Año:** Lima, Perú — 2026  
> **Área:** Inteligencia Artificial Aplicada al Derecho de Propiedad Industrial

---

## 1. Operacionalización de Variables de Investigación

| Variable | Tipo | Definición Conceptual | Indicadores / Métricas |
| :--- | :--- | :--- | :--- |
| **$V_1$: Sistema PLN Multidimensional de Vigilancia** | **Independiente** | Algoritmo compuesto que integra similitud fonética calibrada al español peruano (*PhoneticSpanish*), ortografía ponderada (Jaro-Winkler + Dice), embeddings semánticos con distancia $\chi^2$, afinidad de clases Niza y vector morfológico, orquestados por un ensamble supervisado (MLP + Gradient Boosting + Random Forest). | - Coeficiente de similitud multidimensional (0–100%)<br>- Probabilidad de confusión calibrada<br>- Umbral de decisión óptimo ($\tau = 0.50$) |
| **$V_2$: Detección de Conflictos Marcarios en INDECOPI** | **Dependiente** | Capacidad del sistema para clasificar correctamente si un cotejo marcario genera riesgo de confusión conforme a la doctrina del Tribunal de Justicia de la Comunidad Andina (TJCA) y fallos de INDECOPI. | - Exactitud (*Accuracy*)<br>- Precisión (*Precision*)<br>- Exhaustividad (*Recall*)<br>- *F1-Score*<br>- Tasa de Omisión Involuntaria (%)<br>- Latencia de cómputo (ms) |

---

## 2. Metodología de Partición Temporal (Backtesting Jurisprudencial)

Para evitar la fuga de información (*data leakage*) y simular con máximo rigor el comportamiento del software en un entorno de producción real, se implementó una **partición temporal estricta**:

* **Población Total Analizada:** **1,164 resoluciones oficiales en PDF** de INDECOPI descargadas por Playwright.
* **Muestra Depurada de Conflictos:** **940 litigios entre marcas denominativas** (los restantes 224 fueron trámites unilaterales sin oposición ni contraparte).
* **Conjunto de Entrenamiento (Train):** Resoluciones emitidas durante los años **2024 y 2025** (**741 casos** = 485 fundadas / 256 infundadas).
* **Conjunto de Evaluación Ciega (Test):** Resoluciones emitidas en el año **2026** (**199 casos nunca vistos** = 132 fundadas / 67 infundadas).

---

## 3. Resultados Experimentales Comparativos (Capítulo IV de Tesis)

### A. Evaluación en el Test Ciego 2026 (199 Resoluciones Reales de INDECOPI)

| Metodología / Algoritmo Evaluado | Tipo de Enfoque | Exactitud (Acc) | Precisión | Exhaustividad (Recall) | F1-Score | Tasa de Omisión | Latencia media |
| :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| **Línea Base 1: Levenshtein** | Tradicional Sintáctico Puro ($\tau \ge 70\%$) | 38.69% | 63.16% | 18.18% | 28.24% | **81.82%** | 0.05 ms |
| **Línea Base 2: Jaro-Winkler** | Tradicional Ponderación Prefijos ($\tau \ge 75\%$) | 52.26% | 67.29% | 54.55% | 60.25% | **45.45%** | 0.01 ms |
| **Línea Base 3: Metaphone Estándar** | Tradicional Fonética Anglosajona ($\tau \ge 70\%$) | 39.70% | 65.00% | 19.70% | 30.23% | **80.30%** | 0.03 ms |
| **Sistema Propuesto (Tesis)** | **PLN Multidimensional + Ensamble Supervisado** | **79.40%** | **77.25%** | **97.73%** | **86.29%** | **2.27%** | **8.82 ms** |

---

### B. Matriz de Confusión del Sistema Propuesto (Año 2026)

```
                       CONDICIÓN REAL EN INDECOPI
                       Conflicto (1)      Coexistencia (0)
PREDICCIÓN    Conflicto     TP = 129            FP = 38
DEL SISTEMA   Coexistencia  FN = 3              TN = 29
```

* **Verdaderos Positivos (TP = 129):** Conflictos que INDECOPI declaró fundados y que el sistema detectó exitosamente.
* **Falsos Negativos (FN = 3):** Conflictos reales no advertidos. Representa una **tasa de error por omisión mínima de solo 2.27%**.
* **Verdaderos Negativos (TN = 29):** Casos donde se autorizó el registro y el sistema confirmó baja probabilidad de conflicto.
* **Falsos Positivos (FP = 38):** Alertas preventivas emitidas por el sistema en casos donde INDECOPI finalmente desestimó la oposición por consideraciones probatorias secundarias. En la práctica legal de marcas, un falso positivo es inocuo (genera una revisión preventiva), mientras que un falso negativo es crítico (pérdida de la marca por caducidad del plazo de 30 días).

---

### C. Evaluación en los 20 Casos Emblemáticos Canónicos de INDECOPI

| Metodología / Algoritmo | Exactitud | Precisión | Recall | F1-Score | Omisión | Latencia |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| Línea Base 1: Levenshtein | 70.00% | 100.00% | 40.00% | 57.14% | 60.00% | 0.02 ms |
| Línea Base 2: Jaro-Winkler | 60.00% | 57.14% | 80.00% | 66.67% | 20.00% | 0.01 ms |
| Línea Base 3: Metaphone Estándar | 65.00% | 80.00% | 40.00% | 53.33% | 60.00% | 0.01 ms |
| **Sistema Propuesto (Tesis)** | **70.00%** | **64.29%** | **90.00%** | **75.00%** | **10.00%** | **8.42 ms** |

*Casos clave resueltos correctamente por el sistema propuesto:*
* `KOLINOS` vs `COLINOS` (Fonético idéntico, Clase 03): Detectado al 100% (Levenshtein y Metaphone fallan o dudan).
* `INCA KOLA` vs `INKA COLA` (Fonético idéntico, Clase 32): Detectado al 100%.
* `THE KING` vs `EL REY` (Conceptual / Traducción, Clase 30): Detectado mediante equivalencia semántica SBERT (todos los métodos tradicionales fallan con 0% de similitud).
* `FARMATODO` vs `FARMASHOP` (Conexidad Niza Clase 05 farmacia vs 35 retail): Detectado por afinidad inter-clase.

---

## 4. Contrastación de Hipótesis Científica

> **Hipótesis General ($H_1$):**  
> *"La implementación de un sistema basado en procesamiento de lenguaje natural multidimensional y ensamble supervisado incrementa significativamente la exhaustividad (recall) y reduce la tasa de omisión en la detección de conflictos marcarios en comparación con los algoritmos tradicionales de cotejo sintáctico."*

### Conclusiones Estadísticas:
1. **Incremento en Recall ($+79.55\%$):** Se comprueba la hipótesis alterna ($H_1$). El recall pasa de **18.18%** (método tradicional canónico) a **97.73%** en el test ciego de 2026.
2. **Reducción de Tasa de Omisión ($-79.55\%$):** La tasa de omisión pasa de un inadmisible **81.82%** a un óptimo **2.27%**.
3. **F1-Score Global:** Se eleva de **28.24%** a **86.29%**.

---

## 5. Instrucciones para Reproducir el Benchmark

Para re-ejecutar el arnés de pruebas y corroborar las tablas de resultados en la terminal:

```bash
# Activar entorno virtual
cd ai-service
.\.venv\Scripts\activate

# Ejecutar el benchmark experimental
python scripts/benchmark_evaluation.py
```
