import re
from typing import Tuple, Dict, Any

def count_syllables_es(word: str) -> int:
    """
    Estima el número de sílabas fonológicas en una palabra en español
    agrupando vocales continuas (diptongos/triptongos básicos).
    """
    w = word.lower().strip()
    if not w:
        return 0
    vowels = "aeiouáéíóúü"
    count = 0
    in_vowel = False
    for char in w:
        if char in vowels:
            if not in_vowel:
                count += 1
                in_vowel = True
        else:
            in_vowel = False
    return max(1, count)

def get_initial_syllable(word: str) -> str:
    """
    Extrae la sílaba o núcleo vocálico inicial de la palabra.
    INDECOPI y el TJCA señalan que la primera sílaba suele dejar
    la huella auditiva más indeleble en el consumidor.
    """
    w = word.upper().strip()
    if len(w) <= 3:
        return w
    vowels = "AEIOUÁÉÍÓÚÜ"
    prefix = []
    found_vowel = False
    for c in w:
        prefix.append(c)
        if c in vowels:
            found_vowel = True
        elif found_vowel:
            break
    return "".join(prefix)

def compute_morphological_features(brand_a: str, brand_b: str, class_a: str = "", class_b: str = "") -> Dict[str, float]:
    """
    Extrae vector de variables morfológicas y jurisprudenciales:
    - Longitud y diferencia de longitud
    - Conteo y diferencia de sílabas
    - Indicador binario de marca corta (<= 4 letras)
    - Coincidencia de primera sílaba
    - Identidad de clase Niza
    """
    m_a = brand_a.strip().upper()
    m_b = brand_b.strip().upper()
    
    len_a = len(m_a)
    len_b = len(m_b)
    diff_len = abs(len_a - len_b)
    ratio_len = min(len_a, len_b) / max(1, max(len_a, len_b))
    
    syl_a = count_syllables_es(m_a)
    syl_b = count_syllables_es(m_b)
    diff_syl = abs(syl_a - syl_b)
    
    es_marca_corta = 1.0 if (len_a <= 4 or len_b <= 4) else 0.0
    misma_silaba = 1.0 if (get_initial_syllable(m_a) == get_initial_syllable(m_b)) else 0.0
    
    c_a = str(class_a).strip().zfill(2) if class_a else ""
    c_b = str(class_b).strip().zfill(2) if class_b else ""
    misma_clase = 1.0 if (c_a and c_b and c_a == c_b) else 0.0
    
    return {
        "len_a": float(len_a),
        "len_b": float(len_b),
        "diff_len": float(diff_len),
        "ratio_len": round(ratio_len, 4),
        "syl_a": float(syl_a),
        "syl_b": float(syl_b),
        "diff_syl": float(diff_syl),
        "es_marca_corta": es_marca_corta,
        "misma_silaba_inicial": misma_silaba,
        "es_misma_clase": misma_clase
    }
