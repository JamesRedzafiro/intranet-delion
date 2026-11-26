# Delion AI Service - Motor de Vigilancia de Marcas e Inferencia (INDECOPI)

Microservicio en Python (FastAPI) diseñado para evaluar la similitud fonética, ortográfica, semántica y conexidad competitiva de marcas, prediciendo la resolución de INDECOPI en trámites de oposición.

---

## 1. Estructura del Servicio

```text
ai-service/
├── app/
│   ├── main.py                  # Servidor FastAPI y endpoints REST
│   ├── models/
│   │   └── predictor.py         # Motor de inferencia y ensamble predictivo
│   ├── schemas/
│   │   └── trademark.py         # Modelos Pydantic (Request y Response)
│   └── similarity/
│       ├── orthographic.py      # Levenshtein y Jaro-Winkler
│       ├── phonetic_es.py       # Fonética para castellano peruano (c/s/z, b/v, ll/y, k/qu/c)
│       ├── semantic.py          # Análisis conceptual y Sentence-Transformers
│       └── nice_classification.py# Matriz de conexidad entre Clases Niza (1 - 45)
├── data/                        # Datasets limpios extraídos con Gemini
├── scripts/
│   ├── extract_resolutions_gemini.py # Extracción de resoluciones PDF con Gemini API
│   └── train_model.py           # Pipeline de entrenamiento supervisado
└── requirements.txt
```

---

## 2. Instalación y Ejecución

### Crear entorno virtual y activar
```powershell
python -m venv ai-service/venv
.\ai-service\venv\Scripts\Activate.ps1
pip install -r ai-service/requirements.txt
```

### Iniciar el servidor FastAPI
```powershell
cd ai-service
uvicorn app.main:app --host 0.0.0.0 --port 8000 --reload
```

La documentación Swagger interactiva estará disponible en:
👉 `http://localhost:8000/docs`

---

## 3. Extracción de Resoluciones con Gemini

Para extraer únicamente conflictos denominativos desde la carpeta de PDFs descargados:
```powershell
$env:GEMINI_API_KEY="tu_api_key"
python ai-service/scripts/extract_resolutions_gemini.py "target/descargas_indecopi_test"
```

El script genera `ai-service/data/dataset_indecopi_denominativas.csv`.

---

## 4. Entrenamiento del Modelo Predictivo

Una vez generado el dataset con Gemini:
```powershell
python ai-service/scripts/train_model.py
```
