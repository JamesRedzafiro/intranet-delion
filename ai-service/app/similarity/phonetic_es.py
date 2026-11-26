import re
from typing import Tuple, List, Set
from app.similarity.orthographic import normalize_text, levenshtein_ratio

def spanish_phonetic_code(text: str) -> str:
    """
    Algoritmo PhoneticSpanish (Amón et al., 2012; Seo et al., 2026):
    Codificación fonética adaptada a la fonología del español peruano e hispanoamericano.
    Resuelve inconsistencias de Soundex/Metaphone anglosajón.
    """
    s = normalize_text(text)
    if not s:
        return ""

    words = s.split()
    coded_words = []

    for word in words:
        w = word.lower()

        # 1. 'CH' -> Representación fonética distintiva '8' (africada palatal sorda)
        w = re.sub(r'ch', '8', w)

        # 2. 'H' muda -> Eliminación de 'h' que no sea parte de 'ch'
        w = re.sub(r'h', '', w)

        # 3. Restaurar '8' como dígrafo 'CH'
        w = re.sub(r'8', 'ch', w)

        # 4. Bilabiales: 'B' y 'V' representan el mismo fonema /b/
        w = re.sub(r'v', 'b', w)

        # 5. Yeísmo: 'LL' e 'Y' (en posición consonántica) se unifican como /j/ o 'Y'
        w = re.sub(r'll', 'y', w)

        # 6. Fonema oclusivo velar /k/: 'K', 'QU' (ante e, i), y 'C' (ante a, o, u o consonante)
        w = re.sub(r'qu([ei])', r'k\1', w)
        w = re.sub(r'c([aou])', r'k\1', w)
        w = re.sub(r'c([^eiy\s])', r'k\1', w)
        w = re.sub(r'c$', 'k', w)

        # 7. Seseo hispano: 'C' (ante e, i) y 'Z' se articulan como fricativa alveolar /s/
        w = re.sub(r'c([ei])', r's\1', w)
        w = re.sub(r'z', 's', w)

        # 8. Fonema fricativo velar /x/: 'G' (ante e, i) y 'J' suenan idénticos
        w = re.sub(r'g([ei])', r'j\1', w)

        # 9. 'GU' (ante e, i sin diéresis) se articula como oclusivo velar sonoro /g/
        w = re.sub(r'gu([ei])', r'g\1', w)

        # 10. 'W' -> adaptado a /u/ o /b/
        w = re.sub(r'w', 'u', w)

        # 11. 'PH' -> /f/
        w = re.sub(r'ph', 'f', w)

        # 12. Reducción de consonantes geminadas (dobles) que suenan como una sola
        w = re.sub(r'([bcdfghjklmnpqrstvwxyz])\1+', r'\1', w)

        coded_words.append(w.upper())

    return " ".join(coded_words)

def extract_phonetic_ngrams(code: str, n: int = 2) -> List[str]:
    """Genera n-gramas fonéticos (2-gramas o 3-gramas) de la transcripción fonética."""
    compact = code.replace(" ", "")
    if len(compact) < n:
        return [compact] if compact else []
    return [compact[i:i+n] for i in range(len(compact) - n + 1)]

def phonetic_ngram_similarity(code_a: str, code_b: str, n: int = 2) -> float:
    """
    Calcula la similitud de Dice basada en n-gramas fonéticos (Amón et al., 2012).
    Permite capturar secuencias fonéticas compartidas aun con alteraciones intermedias.
    """
    ngrams_a = extract_phonetic_ngrams(code_a, n)
    ngrams_b = extract_phonetic_ngrams(code_b, n)

    if not ngrams_a and not ngrams_b:
        return 100.0
    if not ngrams_a or not ngrams_b:
        return 0.0

    total = len(ngrams_a) + len(ngrams_b)
    copy_b = list(ngrams_b)
    matches = 0

    for item in ngrams_a:
        if item in copy_b:
            matches += 1
            copy_b.remove(item)

    return round((2.0 * matches / total) * 100.0, 2)

def compute_phonetic_similarity(brand_a: str, brand_b: str) -> Tuple[float, str, str]:
    """
    Cálculo de Similitud Fonética Hispana Multidimensional:
    Integra Levenshtein sobre código fonético + Coeficiente de 2-gramas fonéticos
    + Bonificaciones por rima y prefijo de pronunciación.
    """
    code_a = spanish_phonetic_code(brand_a)
    code_b = spanish_phonetic_code(brand_b)

    if not code_a and not code_b:
        return 100.0, "", ""
    if not code_a or not code_b:
        return 0.0, code_a, code_b

    # Identidad fonética absoluta en pronunciación
    if code_a == code_b:
        return 100.0, code_a, code_b

    # Métrica 1: Levenshtein fonético normalizado
    lev_phon = levenshtein_ratio(code_a, code_b)

    # Métrica 2: Solapamiento de 2-gramas fonéticos (captura ritmo y secuencias)
    bigram_phon = phonetic_ngram_similarity(code_a, code_b, n=2)

    # Métrica 3: Solapamiento de 3-gramas fonéticos
    trigram_phon = phonetic_ngram_similarity(code_a, code_b, n=3)

    # Combinación ponderada
    combined = (0.45 * lev_phon) + (0.35 * bigram_phon) + (0.20 * trigram_phon)

    # Bonificación por rima o sufijo fonético coincidente (últimos 3 caracteres)
    if len(code_a) >= 3 and len(code_b) >= 3 and code_a[-3:] == code_b[-3:]:
        combined = min(100.0, combined + 5.0)

    # Bonificación por acento/prefijo fonético inicial idéntico (primeros 3 caracteres)
    if len(code_a) >= 3 and len(code_b) >= 3 and code_a[:3] == code_b[:3]:
        combined = min(100.0, combined + 5.0)

    return round(combined, 2), code_a, code_b
