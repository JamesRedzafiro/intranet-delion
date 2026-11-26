import os
try:
    import joblib
except ImportError:
    joblib = None
from typing import Tuple, Dict, Any
from app.similarity.orthographic import compute_orthographic_similarity
from app.similarity.phonetic_es import compute_phonetic_similarity
from app.similarity.semantic import compute_semantic_similarity
from app.similarity.nice_classification import compute_nice_affinity
from app.similarity.morphological import compute_morphological_features
from app.services.xai_reporter import generate_xai_audit_report
from app.schemas.trademark import (
    ComparisonRequest,
    SimilarityScores,
    SimilarityDetails,
    PredictionResponse
)

MODEL_PATH = os.path.join(os.path.dirname(__file__), "trained_classifier.joblib")
_cached_model = None

def load_trained_model():
    global _cached_model
    if _cached_model is None and os.path.exists(MODEL_PATH):
        try:
            _cached_model = joblib.load(MODEL_PATH)
        except Exception:
            _cached_model = None
    return _cached_model

def predict_trademark_conflict(request: ComparisonRequest) -> PredictionResponse:
    """
    Ejecuta el pipeline completo de cotejo marcario según las directivas de INDECOPI:
    1. Calcula similitud ortográfica, fonética y semántica.
    2. Evalúa conexidad competitiva de clases Niza.
    3. Infiere la probabilidad de que INDECOPI declare FUNDADA la oposición por riesgo de confusión.
    """
    # 1. Cálculos de similitud
    ortho_score, ortho_details = compute_orthographic_similarity(request.brand_protected, request.brand_applied)
    phon_score, phon_code_a, phon_code_b = compute_phonetic_similarity(request.brand_protected, request.brand_applied)
    sem_score = compute_semantic_similarity(request.brand_protected, request.brand_applied)
    nice_score = compute_nice_affinity(request.class_protected, request.class_applied)

    # 2. Regla jurisprudencial de INDECOPI / TJCA:
    # "Basta la similitud en uno solo de los planos (fonético, ortográfico o conceptual)
    # si existe conexidad competitiva en los productos o servicios para que se configure riesgo de confusión."
    max_sign_similarity = max(phon_score, ortho_score, sem_score)
    
    # Ponderación general de signos
    sign_composite = (0.45 * phon_score) + (0.40 * ortho_score) + (0.15 * sem_score)
    
    # Similitud global que integra signos y clases
    overall_similarity = round((0.70 * sign_composite) + (0.30 * nice_score), 2)

    # 3. Inferencia de probabilidad de éxito en oposición (0 - 100%)
    model = load_trained_model()
    analytical_proba = (
        round(max_sign_similarity * 0.25, 2) if nice_score < 20.0
        else round(min(100.0, max_sign_similarity * (0.40 + 0.60 * (nice_score / 100.0))), 2)
    )

    if model:
        try:
            morph = compute_morphological_features(
                request.brand_protected, request.brand_applied,
                request.class_protected, request.class_applied
            )
            features = [[
                ortho_score, phon_score, sem_score, nice_score, max_sign_similarity,
                morph["es_marca_corta"],
                morph["misma_silaba_inicial"],
                morph["diff_len"],
                morph["ratio_len"],
                morph["es_misma_clase"]
            ]]
            model_proba = float(model.predict_proba(features)[0][1]) * 100.0
            confusion_probability = round(0.50 * model_proba + 0.50 * analytical_proba, 2)
            # Salvaguarda jurisprudencial de INDECOPI:
            # Si hay alta similitud en signo (>=75%) y clases idénticas o fuertemente conexas (>=80%),
            # el precedente vinculante de INDECOPI/TJCA califica riesgo de confusión relevante.
            if max_sign_similarity >= 75.0 and nice_score >= 80.0:
                confusion_probability = max(confusion_probability, 75.0)
        except Exception:
            confusion_probability = analytical_proba
    else:
        confusion_probability = analytical_proba

    # 4. Determinación de veredicto proyectado y recomendación legal
    if confusion_probability >= 70.0:
        predicted_verdict = "OPOSICION_FUNDADA_RIESGO_ALTO"
        risk_of_confusion = True
        recommendation = (
            f"Existe alto riesgo de confusión con la marca protegida '{request.brand_protected}' "
            f"(Similitud fonética: {phon_score}%, Ortográfica: {ortho_score}%, Afinidad Niza: {nice_score}%). "
            "Se recomienda formular OPOSICIÓN ante la Dirección de Signos Distintivos dentro del plazo de 30 días hábiles."
        )
    elif confusion_probability >= 45.0:
        predicted_verdict = "RIESGO_MEDIO_EVALUAR"
        risk_of_confusion = True
        recommendation = (
            f"Riesgo moderado de asociación o confusión entre '{request.brand_applied}' y '{request.brand_protected}'. "
            "Se sugiere evaluar el grado de distintividad y notoriedad de la marca del cliente para definir si se formula oposición."
        )
    else:
        predicted_verdict = "OPOSICION_INFUNDADA_RIESGO_BAJO"
        risk_of_confusion = False
        recommendation = (
            "Diferencias suficientes a nivel de conjunto marcario o falta de conexidad entre las clases Niza. "
            "Baja probabilidad de éxito en una eventual oposición ante INDECOPI."
        )

    similarity_scores = SimilarityScores(
        orthographic_score=ortho_score,
        phonetic_score=phon_score,
        semantic_score=sem_score,
        nice_affinity_score=nice_score,
        overall_similarity=overall_similarity,
        details=SimilarityDetails(
            levenshtein_ratio=ortho_details["levenshtein"],
            jaro_winkler=ortho_details["jaro_winkler"],
            ngram_dice=ortho_details["bigram_dice"],
            phonetic_code_protected=phon_code_a,
            phonetic_code_applied=phon_code_b
        )
    )

    xai_report = None
    if getattr(request, "include_xai_report", True):
        xai_data = {
            "brand_protected": request.brand_protected,
            "brand_applied": request.brand_applied,
            "class_protected": request.class_protected,
            "class_applied": request.class_applied,
            "phonetic_score": phon_score,
            "orthographic_score": ortho_score,
            "semantic_score": sem_score,
            "nice_affinity": nice_score,
            "confusion_probability": confusion_probability,
            "predicted_verdict": predicted_verdict
        }
        xai_report = generate_xai_audit_report(xai_data)

    return PredictionResponse(
        brand_protected=request.brand_protected,
        brand_applied=request.brand_applied,
        class_protected=request.class_protected,
        class_applied=request.class_applied,
        similarity=similarity_scores,
        risk_of_confusion=risk_of_confusion,
        confusion_probability=confusion_probability,
        predicted_verdict=predicted_verdict,
        legal_recommendation=recommendation,
        days_opposition_deadline=30,
        xai_report=xai_report
    )
