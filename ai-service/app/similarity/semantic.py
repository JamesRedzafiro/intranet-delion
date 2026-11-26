import math
from typing import Optional, Tuple
from app.similarity.orthographic import normalize_text

# Mapeo de conceptos y traducciones comunes evaluadas por INDECOPI en cotejo conceptual
COMMON_CONCEPT_EQUIVALENTS = {
    "KING": "REY", "REY": "KING",
    "QUEEN": "REINA", "REINA": "QUEEN",
    "STAR": "ESTRELLA", "ESTRELLA": "STAR",
    "SUN": "SOL", "SOL": "SUN",
    "MOON": "LUNA", "LUNA": "MOON",
    "GOLD": "ORO", "ORO": "GOLD",
    "SILVER": "PLATA", "PLATA": "SILVER",
    "ROYAL": "REAL", "REAL": "ROYAL",
    "EAGLE": "AGUILA", "AGUILA": "EAGLE",
    "BEAUTY": "BELLEZA", "BELLEZA": "BEAUTY",
    "HOUSE": "CASA", "CASA": "HOUSE",
    "MAGIC": "MAGIA", "MAGIA": "MAGIC",
    "NATURE": "NATURALEZA", "NATURALEZA": "NATURE",
    "LIFE": "VIDA", "VIDA": "LIFE",
    "POWER": "PODER", "PODER": "POWER",
    "SMART": "INTELIGENTE", "INTELIGENTE": "SMART",
    "SWEET": "DULCE", "DULCE": "SWEET",
    "FRESH": "FRESCO", "FRESCO": "FRESH",
    "LIGHT": "LUZ", "LUZ": "LIGHT",
    "SEA": "MAR", "MAR": "SEA",
    "OCEAN": "OCEANO", "OCEANO": "OCEAN",
    "WORLD": "MUNDO", "MUNDO": "WORLD"
}

_sbert_model = None

def get_sentence_transformer_model():
    """Carga perezosa del modelo SBERT multilingüe (Torres et al., 2026)."""
    global _sbert_model
    if _sbert_model is None:
        try:
            from sentence_transformers import SentenceTransformer
            _sbert_model = SentenceTransformer("paraphrase-multilingual-MiniLM-L12-v2")
        except Exception:
            _sbert_model = False
    return _sbert_model if _sbert_model is not False else None

def chi_squared_distance(vec_a, vec_b) -> float:
    """
    Distancia Chi-cuadrada (chi^2) en espacios latentes marcarios (Suyahman et al., 2025).
    Ha demostrado superioridad empírica sobre la distancia Euclidiana al comparar
    distribuciones de características de marcas.
    """
    # Para chi-cuadrada se requiere que las componentes sean no negativas
    # Aplicamos traslación min o normalización min-max
    min_val = min(min(vec_a), min(vec_b))
    shift = abs(min_val) + 1e-6 if min_val < 0 else 1e-6
    
    a_shifted = [x + shift for x in vec_a]
    b_shifted = [x + shift for x in vec_b]
    
    sum_a = sum(a_shifted)
    sum_b = sum(b_shifted)
    
    # Normalizar a distribución de probabilidad L1
    p = [x / sum_a for x in a_shifted]
    q = [x / sum_b for x in b_shifted]
    
    chi2 = 0.5 * sum(((pi - qi) ** 2) / (pi + qi) for pi, qi in zip(p, q))
    return chi2

def chi_squared_similarity(vec_a, vec_b, gamma: float = 10.0) -> float:
    """Convierte la distancia Chi-cuadrada a similitud exponencial en escala 0.0 - 100.0."""
    dist = chi_squared_distance(vec_a, vec_b)
    # Similaridad vía RBF kernel sobre chi^2
    sim = math.exp(-gamma * dist) * 100.0
    return round(min(100.0, max(0.0, sim)), 2)

def compute_semantic_similarity(brand_a: str, brand_b: str) -> float:
    """
    Motor Semántico-Vectorial:
    Evalúa colisión conceptual, traducción de términos e inferencia latente con SBERT
    y distancia Chi-cuadrada (Torres et al., 2026; Suyahman et al., 2025).
    """
    clean_a = normalize_text(brand_a)
    clean_b = normalize_text(brand_b)

    if not clean_a or not clean_b:
        return 0.0

    if clean_a == clean_b:
        return 100.0

    words_a = set(clean_a.split())
    words_b = set(clean_b.split())

    # 1. Coincidencia conceptual por traducción directa o sinónimos de INDECOPI
    translation_match = False
    for wa in words_a:
        if wa in COMMON_CONCEPT_EQUIVALENTS and COMMON_CONCEPT_EQUIVALENTS[wa] in words_b:
            translation_match = True
            break

    if translation_match:
        return 90.0

    # 2. Solapamiento léxico de tokens
    inter = words_a.intersection(words_b)
    token_score = (len(inter) / len(words_a.union(words_b))) * 100.0 if inter else 0.0

    # 3. Representación densa con SBERT y métrica Chi-cuadrada
    model = get_sentence_transformer_model()
    if model:
        try:
            emb_a = model.encode([clean_a])[0]
            emb_b = model.encode([clean_b])[0]
            
            # Cálculo de Chi-cuadrada
            chi2_sim = chi_squared_similarity(emb_a, emb_b)
            return round(max(chi2_sim, token_score), 2)
        except Exception:
            pass

    return round(token_score, 2)
