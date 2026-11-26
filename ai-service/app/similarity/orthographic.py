import unicodedata
from typing import Tuple

def normalize_text(text: str) -> str:
    """Limpia caracteres especiales, convierte a mayúsculas y quita diacríticos."""
    if not text:
        return ""
    text = text.upper().strip()
    # Normalizar Unicode (descomponer acentos)
    nfkd = unicodedata.normalize('NFKD', text)
    sin_tildes = "".join([c for c in nfkd if not unicodedata.combining(c)])
    # Mantener solo caracteres alfanuméricos y espacios
    limpio = "".join([c for c in sin_tildes if c.isalnum() or c.isspace()])
    return " ".join(limpio.split())

def levenshtein_distance(s1: str, s2: str) -> int:
    """Calcula la distancia de Levenshtein entre dos cadenas."""
    if len(s1) < len(s2):
        return levenshtein_distance(s2, s1)
    if len(s2) == 0:
        return len(s1)
    
    previous_row = range(len(s2) + 1)
    for i, c1 in enumerate(s1):
        current_row = [i + 1]
        for j, c2 in enumerate(s2):
            insertions = previous_row[j + 1] + 1
            deletions = current_row[j] + 1
            substitutions = previous_row[j] + (c1 != c2)
            current_row.append(min(insertions, deletions, substitutions))
        previous_row = current_row
        
    return previous_row[-1]

def levenshtein_ratio(s1: str, s2: str) -> float:
    """Devuelve ratio de similitud Levenshtein normalizado de 0.0 a 100.0."""
    if not s1 and not s2:
        return 100.0
    if not s1 or not s2:
        return 0.0
    dist = levenshtein_distance(s1, s2)
    max_len = max(len(s1), len(s2))
    return round((1.0 - (dist / max_len)) * 100.0, 2)

def jaro_similarity(s1: str, s2: str) -> float:
    """Calcula la similitud de Jaro."""
    if s1 == s2:
        return 1.0
    len1, len2 = len(s1), len(s2)
    if len1 == 0 or len2 == 0:
        return 0.0

    match_distance = max(len1, len2) // 2 - 1
    s1_matches = [False] * len1
    s2_matches = [False] * len2
    matches = 0
    transpositions = 0

    for i in range(len1):
        start = max(0, i - match_distance)
        end = min(i + match_distance + 1, len2)
        for j in range(start, end):
            if s2_matches[j]:
                continue
            if s1[i] != s2[j]:
                continue
            s1_matches[i] = True
            s2_matches[j] = True
            matches += 1
            break

    if matches == 0:
        return 0.0

    k = 0
    for i in range(len1):
        if not s1_matches[i]:
            continue
        while not s2_matches[k]:
            k += 1
        if s1[i] != s2[k]:
            transpositions += 1
        k += 1

    return ((matches / len1) + (matches / len2) + ((matches - transpositions / 2) / matches)) / 3.0

def jaro_winkler_similarity(s1: str, s2: str, p: float = 0.1, max_prefix: int = 4) -> float:
    """Calcula Jaro-Winkler (0.0 a 100.0), premiando coincidencia en el prefijo inicial."""
    jaro = jaro_similarity(s1, s2)
    prefix = 0
    for i in range(min(len(s1), len(s2), max_prefix)):
        if s1[i] == s2[i]:
            prefix += 1
        else:
            break
    jw = jaro + (prefix * p * (1.0 - jaro))
    return round(min(1.0, jw) * 100.0, 2)

def bigram_dice(s1: str, s2: str) -> float:
    """Calcula el coeficiente de Dice sobre bigramas de caracteres (0.0 a 100.0)."""
    if s1 == s2:
        return 100.0
    if len(s1) < 2 or len(s2) < 2:
        return 100.0 if s1 == s2 else 0.0
        
    bigrams1 = [s1[i:i+2] for i in range(len(s1)-1)]
    bigrams2 = [s2[i:i+2] for i in range(len(s2)-1)]
    
    total = len(bigrams1) + len(bigrams2)
    if total == 0:
        return 0.0
        
    matches = 0
    copy2 = list(bigrams2)
    for bg in bigrams1:
        if bg in copy2:
            matches += 1
            copy2.remove(bg)
            
    return round((2.0 * matches / total) * 100.0, 2)

def compute_orthographic_similarity(brand_a: str, brand_b: str) -> Tuple[float, dict]:
    """Calcula la similitud ortográfica ponderada."""
    clean_a = normalize_text(brand_a)
    clean_b = normalize_text(brand_b)
    
    lev = levenshtein_ratio(clean_a, clean_b)
    jw = jaro_winkler_similarity(clean_a, clean_b)
    dice = bigram_dice(clean_a, clean_b)
    
    # Ponderación calibrada para marcas:
    # Jaro-Winkler es clave porque los consumidores peruanos e INDECOPI enfatizan la sílaba o raíz inicial.
    score = round(0.40 * lev + 0.40 * jw + 0.20 * dice, 2)
    
    return score, {
        "levenshtein": lev,
        "jaro_winkler": jw,
        "bigram_dice": dice,
        "clean_a": clean_a,
        "clean_b": clean_b
    }
