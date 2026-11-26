import unicodedata
from typing import Dict, Set, List, Tuple
from app.similarity.orthographic import normalize_text, levenshtein_ratio, jaro_winkler_similarity

class SymSpellFilter:
    """
    Motor Ortográfico en tiempo constante O(1) basado en Symmetric Delete (SymSpell)
    (Pham 2025; Stein et al. 2012).
    
    Permite preindexar miles de marcas protegidas y buscar candidatos colisionantes
    en milisegundos sin recorrer linealmente toda la base de datos.
    """
    def __init__(self, max_edit_distance: int = 2):
        self.max_edit_distance = max_edit_distance
        # Diccionario de deleciones: delete_string -> set de marcas originales
        self.deletes_index: Dict[str, Set[str]] = {}
        # Conjunto de términos conocidos indexados
        self.indexed_brands: Set[str] = set()

    def _get_deletes(self, word: str, distance: int) -> Set[str]:
        """Genera todas las variaciones de eliminación de caracteres hasta distancia d."""
        deletes = set()
        queue = [(word, 0)]
        visited = {word}

        while queue:
            current, d = queue.pop(0)
            if d < distance:
                for i in range(len(current)):
                    delete_candidate = current[:i] + current[i+1:]
                    if delete_candidate and delete_candidate not in visited:
                        visited.add(delete_candidate)
                        deletes.add(delete_candidate)
                        queue.append((delete_candidate, d + 1))
        return deletes

    def index_brand(self, brand: str):
        """Indexa una marca en el índice de deleciones simétricas."""
        norm_brand = normalize_text(brand)
        if not norm_brand or norm_brand in self.indexed_brands:
            return

        self.indexed_brands.add(norm_brand)

        # Indexar la marca completa y sus palabras individuales
        tokens = [norm_brand] + norm_brand.split()
        for token in set(tokens):
            if len(token) < 2:
                continue
            # La palabra misma se indexa
            self.deletes_index.setdefault(token, set()).add(norm_brand)
            # Y todas sus deleciones
            deletes = self._get_deletes(token, self.max_edit_distance)
            for d in deletes:
                self.deletes_index.setdefault(d, set()).add(norm_brand)

    def index_brands_bulk(self, brands: List[str]):
        """Indexa en bloque una lista de marcas protegidas."""
        for b in brands:
            self.index_brand(b)

    def lookup_candidates(self, query_brand: str) -> List[Tuple[str, float]]:
        """
        Búsqueda O(1) de marcas candidatas en conflicto.
        Devuelve una lista de (marca_protegida_candidata, score_ortografico)
        ordenada por mayor similitud.
        """
        norm_query = normalize_text(query_brand)
        if not norm_query:
            return []

        candidates: Set[str] = set()
        tokens = [norm_query] + norm_query.split()

        for token in set(tokens):
            # 1. Coincidencia directa en el índice
            if token in self.deletes_index:
                candidates.update(self.deletes_index[token])

            # 2. Coincidencia a través de deleciones de la consulta
            deletes = self._get_deletes(token, self.max_edit_distance)
            for d in deletes:
                if d in self.deletes_index:
                    candidates.update(self.deletes_index[d])

        # Si no hubo candidatos por SymSpell (distancia > 2), fallback opcional
        # para asegurar cero falsos negativos en marcas cortas
        if not candidates and len(self.indexed_brands) <= 500:
            candidates = set(self.indexed_brands)

        # Calcular scores exactos ponderados (Levenshtein + Jaro-Winkler) para los candidatos filtrados
        results = []
        for candidate in candidates:
            lev = levenshtein_ratio(norm_query, candidate)
            jw = jaro_winkler_similarity(norm_query, candidate)
            score = round(0.5 * lev + 0.5 * jw, 2)
            results.append((candidate, score))

        # Ordenar por mayor score
        results.sort(key=lambda x: x[1], reverse=True)
        return results
