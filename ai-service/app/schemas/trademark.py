from typing import Optional, Dict, Any
from pydantic import BaseModel, Field

class ComparisonRequest(BaseModel):
    brand_protected: str = Field(..., description="Marca del cliente a proteger (registrada o en trámite previo)")
    brand_applied: str = Field(..., description="Nueva marca solicitada en la Gaceta de INDECOPI")
    class_protected: Optional[str] = Field(None, description="Clase Niza de la marca protegida (ej: '35', '03')")
    class_applied: Optional[str] = Field(None, description="Clase Niza de la marca solicitada (ej: '35', '05')")
    include_xai_report: bool = Field(True, description="Indica si se debe generar el dictamen explicativo XAI")

class SimilarityDetails(BaseModel):
    levenshtein_ratio: float = Field(..., description="Ratio de Levenshtein (0 - 100)")
    jaro_winkler: float = Field(..., description="Métrica Jaro-Winkler (0 - 100)")
    ngram_dice: float = Field(..., description="Coeficiente de solapamiento de bigramas (0 - 100)")
    phonetic_code_protected: str = Field(..., description="Representación fonética simplificada en español")
    phonetic_code_applied: str = Field(..., description="Representación fonética simplificada en español")

class SimilarityScores(BaseModel):
    orthographic_score: float = Field(..., description="Similitud ortográfica ponderada (0 - 100)")
    phonetic_score: float = Field(..., description="Similitud fonética en castellano peruano (0 - 100)")
    semantic_score: float = Field(..., description="Similitud semántica o conceptual (0 - 100)")
    nice_affinity_score: float = Field(..., description="Afinidad competitiva entre Clases Niza (0 - 100)")
    overall_similarity: float = Field(..., description="Similitud global combinada (0 - 100)")
    details: SimilarityDetails

class PredictionResponse(BaseModel):
    brand_protected: str
    brand_applied: str
    class_protected: Optional[str] = None
    class_applied: Optional[str] = None
    similarity: SimilarityScores
    risk_of_confusion: bool = Field(..., description="Indica si existe riesgo de confusión relevante")
    confusion_probability: float = Field(..., description="Probabilidad de que INDECOPI declare fundada la oposición (0 - 100%)")
    predicted_verdict: str = Field(..., description="Veredicto proyectado: FUNDADA, INFUNDADA o INDETERMINADA")
    legal_recommendation: str = Field(..., description="Recomendación procesal para el cliente")
    days_opposition_deadline: int = Field(30, description="Plazo legal para interponer oposición (30 días hábiles)")
    xai_report: Optional[str] = Field(None, description="Informe de auditoría y explicabilidad jurídica en lenguaje natural (XAI)")

class BatchComparisonRequest(BaseModel):
    brand_applied: str
    class_applied: Optional[str] = None
    protected_brands: list[ComparisonRequest]
