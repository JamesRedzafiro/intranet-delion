from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from typing import List
from app.schemas.trademark import (
    ComparisonRequest,
    PredictionResponse,
    BatchComparisonRequest
)
from app.models.predictor import predict_trademark_conflict

app = FastAPI(
    title="Delion AI - Servicio de Inteligencia Artificial para Vigilancia de Marcas (INDECOPI)",
    version="1.0.0",
    description=(
        "Microservicio en Python/FastAPI para cotejo marcario fonético, ortográfico, semántico "
        "y predicción de resoluciones de oposición ante la Dirección de Signos Distintivos de INDECOPI."
    )
)

# Permitir CORS para integración fluida con la Intranet en Spring Boot y frontends
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

@app.get("/health", tags=["Salud"])
def health_check():
    return {
        "status": "healthy",
        "service": "Delion AI Trademark Service",
        "version": "1.0.0"
    }

@app.post("/api/v1/predict", response_model=PredictionResponse, tags=["Cotejo Marcario"])
def predict_conflict(request: ComparisonRequest):
    """
    Compara una marca solicitada en la Gaceta con una marca protegida del cliente.
    Calcula similitudes (ortográfica, fonética, semántica), afinidad de clases Niza y
    proyecta la resolución de INDECOPI.
    """
    try:
        return predict_trademark_conflict(request)
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"Error al procesar cotejo: {str(e)}")

@app.post("/api/v1/batch-predict", response_model=List[PredictionResponse], tags=["Vigilancia Diaria"])
def batch_predict(batch: BatchComparisonRequest):
    """
    Compara una nueva marca publicada en la Gaceta contra toda la cartera de marcas de los clientes.
    Retorna los resultados ordenados de mayor a menor probabilidad de confusión.
    """
    results = []
    for item in batch.protected_brands:
        req = ComparisonRequest(
            brand_protected=item.brand_protected,
            brand_applied=batch.brand_applied,
            class_protected=item.class_protected,
            class_applied=batch.class_applied
        )
        prediction = predict_trademark_conflict(req)
        results.append(prediction)

    # Ordenar por mayor probabilidad de confusión
    results.sort(key=lambda x: x.confusion_probability, reverse=True)
    return results

if __name__ == "__main__":
    import uvicorn
    uvicorn.run("app.main:app", host="0.0.0.0", port=8000, reload=True)
