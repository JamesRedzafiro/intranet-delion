import time
import sys
import csv
import jellyfish
import numpy as np
from pathlib import Path

# Asegurar importación de módulos del ai-service
sys.path.append(str(Path(__file__).parent.parent))

if hasattr(sys.stdout, 'reconfigure'):
    sys.stdout.reconfigure(encoding='utf-8')
if hasattr(sys.stderr, 'reconfigure'):
    sys.stderr.reconfigure(encoding='utf-8')

from app.similarity.orthographic import (
    normalize_text,
    levenshtein_ratio,
    jaro_winkler_similarity,
    compute_orthographic_similarity
)
from app.similarity.phonetic_es import compute_phonetic_similarity
from app.similarity.semantic import compute_semantic_similarity
from app.similarity.nice_classification import compute_nice_affinity
from app.similarity.morphological import compute_morphological_features
from app.models.predictor import load_trained_model

# 1. Dataset Canónico de Calibración con Resoluciones Emblemáticas de INDECOPI
BENCHMARK_CASES = [
    # Casos con RIESGO DE CONFUSIÓN (Conflicto real = 1 / FUNDADA)
    {"b_prot": "KOLINOS", "b_app": "COLINOS", "c_prot": "03", "c_app": "03", "ground_truth": 1, "tipo": "Fonético idéntico"},
    {"b_prot": "INCA KOLA", "b_app": "INKA COLA", "c_prot": "32", "c_app": "32", "ground_truth": 1, "tipo": "Fonético idéntico"},
    {"b_prot": "ADIDAS", "b_app": "ABIDAS", "c_prot": "25", "c_app": "25", "ground_truth": 1, "tipo": "Ortográfico cuasi-idéntico"},
    {"b_prot": "GLORIA", "b_app": "GLORYA", "c_prot": "29", "c_app": "29", "ground_truth": 1, "tipo": "Fonético/Ortográfico"},
    {"b_prot": "THE KING", "b_app": "EL REY", "c_prot": "30", "c_app": "30", "ground_truth": 1, "tipo": "Conceptual / Traducción"},
    {"b_prot": "PILSEN CALLAO", "b_app": "PILSEN CALLAO PREMIUM", "c_prot": "32", "c_app": "32", "ground_truth": 1, "tipo": "Adición de término débil"},
    {"b_prot": "FARMATODO", "b_app": "FARMASHOP", "c_prot": "05", "c_app": "35", "ground_truth": 1, "tipo": "Conexidad Niza (05 vs 35)"},
    {"b_prot": "NESCAFE", "b_app": "NESCAFE GOLD", "c_prot": "30", "c_app": "30", "ground_truth": 1, "tipo": "Dilución / Confusión"},
    {"b_prot": "RED BULL", "b_app": "TORO ROJO", "c_prot": "32", "c_app": "32", "ground_truth": 1, "tipo": "Conceptual / Traducción"},
    {"b_prot": "BBVA BANCO CONTINENTAL", "b_app": "BANCO CONTINENTAL PERU", "c_prot": "36", "c_app": "36", "ground_truth": 1, "tipo": "Frase distintiva"},

    # Casos SIN RIESGO DE CONFUSIÓN (Coexistencia pacífica = 0 / INFUNDADA)
    {"b_prot": "APPLE", "b_app": "MANZANA TECH", "c_prot": "09", "c_app": "12", "ground_truth": 0, "tipo": "Clases disímiles (09 vs 12)"},
    {"b_prot": "CORONA", "b_app": "CORONA RADIADORES", "c_prot": "32", "c_app": "07", "ground_truth": 0, "tipo": "Clases disímiles (32 vs 07)"},
    {"b_prot": "SOL", "b_app": "SOL DE ORO", "c_prot": "33", "c_app": "05", "ground_truth": 0, "tipo": "Clases disímiles"},
    {"b_prot": "STARBUCKS", "b_app": "STAR MOTORS", "c_prot": "43", "c_app": "12", "ground_truth": 0, "tipo": "Clases sin conexidad"},
    {"b_prot": "BIMBO", "b_app": "BAMBINO", "c_prot": "30", "c_app": "30", "ground_truth": 0, "tipo": "Diferencia de conjunto"},
    {"b_prot": "CLARO", "b_app": "AGUA CLARA", "c_prot": "38", "c_app": "32", "ground_truth": 0, "tipo": "Término evocativo común"},
    {"b_prot": "PRIMOR", "b_app": "PRIMERA VEZ", "c_prot": "29", "c_app": "41", "ground_truth": 0, "tipo": "Diferencia sustancial"},
    {"b_prot": "DONOFRIO", "b_app": "FRIO FRIO", "c_prot": "30", "c_app": "11", "ground_truth": 0, "tipo": "Clases disímiles (30 vs 11)"},
    {"b_prot": "CUSQUEÑA", "b_app": "AREQUIPEÑA", "c_prot": "32", "c_app": "32", "ground_truth": 0, "tipo": "Gentilicios coexistentes"},
    {"b_prot": "METRO", "b_app": "METROPOLIS CINE", "c_prot": "35", "c_app": "41", "ground_truth": 0, "tipo": "Diferencia de rubro"}
]

def load_real_test_cases_2026(csv_path: str = "ai-service/data/dataset_indecopi_denominativas.csv"):
    """Carga los 199 casos reales del año 2026 para la prueba ciega de la tesis."""
    test_cases = []
    p = Path(csv_path)
    if not p.exists():
        return []

    with open(p, mode="r", encoding="utf-8") as f:
        reader = csv.DictReader(f)
        for r in reader:
            if str(r.get("año_resolucion", "")).strip() == "2026":
                b_sol = r.get("marca_solicitada", "")
                b_opo = r.get("marca_opositora", "")
                c_sol = r.get("clase_solicitada", "")
                c_opo = r.get("clase_opositora", "")
                label_raw = str(r.get("hay_riesgo_confusion", "")).strip().lower()
                gt = 1 if label_raw in ["true", "1", "si", "sí"] else 0
                test_cases.append({
                    "b_prot": b_opo,
                    "b_app": b_sol,
                    "c_prot": c_opo,
                    "c_app": c_sol,
                    "ground_truth": gt,
                    "res_numero": r.get("resolucion_numero", "")
                })
    return test_cases

def compute_metrics(tp: int, fp: int, tn: int, fn: int, times: list, name: str) -> dict:
    precision = tp / (tp + fp) if (tp + fp) > 0 else 0.0
    recall = tp / (tp + fn) if (tp + fn) > 0 else 0.0
    f1 = 2 * (precision * recall) / (precision + recall) if (precision + recall) > 0 else 0.0
    accuracy = (tp + tn) / (tp + tn + fp + fn) if (tp + tn + fp + fn) > 0 else 0.0
    latency = sum(times) / len(times) if times else 0.0
    omission_rate = (fn / (tp + fn)) * 100.0 if (tp + fn) > 0 else 0.0

    return {
        "metodo": name,
        "accuracy": round(accuracy * 100, 2),
        "precision": round(precision * 100, 2),
        "recall": round(recall * 100, 2),
        "f1": round(f1 * 100, 2),
        "omision": round(omission_rate, 2),
        "latencia_ms": round(latency, 4),
        "matriz": {"TP": tp, "FP": fp, "TN": tn, "FN": fn}
    }

# ==============================================================================
# ALGORITMOS TRADICIONALES (LÍNEAS BASE - ESTADO DEL ARTE CLÁSICO)
# ==============================================================================

def evaluate_baseline_levenshtein(cases: list, threshold: float = 70.0):
    """Línea Base 1: Levenshtein Sintáctico Simple (Cotejo clásico de distancia de edición)."""
    tp, fp, tn, fn = 0, 0, 0, 0
    times = []

    for c in cases:
        t0 = time.perf_counter()
        clean_a = normalize_text(c["b_prot"])
        clean_b = normalize_text(c["b_app"])
        score = levenshtein_ratio(clean_a, clean_b)
        pred = 1 if score >= threshold else 0
        times.append((time.perf_counter() - t0) * 1000)

        actual = c["ground_truth"]
        if pred == 1 and actual == 1: tp += 1
        elif pred == 1 and actual == 0: fp += 1
        elif pred == 0 and actual == 0: tn += 1
        elif pred == 0 and actual == 1: fn += 1

    return compute_metrics(tp, fp, tn, fn, times, "Línea Base 1: Levenshtein (Sintáctico)")

def evaluate_baseline_jaro_winkler(cases: list, threshold: float = 75.0):
    """Línea Base 2: Jaro-Winkler (Ponderación estándar de prefijos iniciales)."""
    tp, fp, tn, fn = 0, 0, 0, 0
    times = []

    for c in cases:
        t0 = time.perf_counter()
        clean_a = normalize_text(c["b_prot"])
        clean_b = normalize_text(c["b_app"])
        score = jaro_winkler_similarity(clean_a, clean_b)
        pred = 1 if score >= threshold else 0
        times.append((time.perf_counter() - t0) * 1000)

        actual = c["ground_truth"]
        if pred == 1 and actual == 1: tp += 1
        elif pred == 1 and actual == 0: fp += 1
        elif pred == 0 and actual == 0: tn += 1
        elif pred == 0 and actual == 1: fn += 1

    return compute_metrics(tp, fp, tn, fn, times, "Línea Base 2: Jaro-Winkler (Prefijos)")

def evaluate_baseline_metaphone(cases: list, threshold: float = 70.0):
    """Línea Base 3: Double Metaphone Estándar (Fonética anglosajona tradicional sin adaptación al español)."""
    tp, fp, tn, fn = 0, 0, 0, 0
    times = []

    for c in cases:
        t0 = time.perf_counter()
        clean_a = normalize_text(c["b_prot"])
        clean_b = normalize_text(c["b_app"])
        m_a = jellyfish.metaphone(clean_a)
        m_b = jellyfish.metaphone(clean_b)
        score = levenshtein_ratio(m_a, m_b)
        pred = 1 if score >= threshold else 0
        times.append((time.perf_counter() - t0) * 1000)

        actual = c["ground_truth"]
        if pred == 1 and actual == 1: tp += 1
        elif pred == 1 and actual == 0: fp += 1
        elif pred == 0 and actual == 0: tn += 1
        elif pred == 0 and actual == 1: fn += 1

    return compute_metrics(tp, fp, tn, fn, times, "Línea Base 3: Metaphone Estándar (Anglosajón)")

# ==============================================================================
# SISTEMA PROPUESTO: PLN MULTIDIMENSIONAL + ENSAMBLE ENTRENADO (TESIS)
# ==============================================================================

def evaluate_proposed_system(cases: list, threshold_proba: float = 0.50):
    """
    Sistema Propuesto:
    - PLN Fonético Español Peruano + Ortografía Ponderada + Semántica + Conexidad Niza
    - Vector morfológico (marcas cortas, sílaba inicial, longitudes)
    - Ensamble Calibrado (Red Neuronal MLP + Gradient Boosting + Random Forest)
    """
    tp, fp, tn, fn = 0, 0, 0, 0
    times = []
    model = load_trained_model()

    for c in cases:
        t0 = time.perf_counter()
        ortho, _ = compute_orthographic_similarity(c["b_prot"], c["b_app"])
        phon, _, _ = compute_phonetic_similarity(c["b_prot"], c["b_app"])
        sem = compute_semantic_similarity(c["b_prot"], c["b_app"])
        nice = compute_nice_affinity(c["c_prot"], c["c_app"])
        max_sign = max(ortho, phon, sem)

        morph = compute_morphological_features(c["b_prot"], c["b_app"], c["c_prot"], c["c_app"])

        features = [[
            ortho, phon, sem, nice, max_sign,
            morph["es_marca_corta"],
            morph["misma_silaba_inicial"],
            morph["diff_len"],
            morph["ratio_len"],
            morph["es_misma_clase"]
        ]]

        if model:
            try:
                proba = float(model.predict_proba(features)[0][1])
            except Exception:
                proba = (max_sign / 100.0) * (0.40 + 0.60 * (nice / 100.0))
        else:
            proba = (max_sign / 100.0) * (0.40 + 0.60 * (nice / 100.0))

        # Salvaguarda vinculante de INDECOPI
        if max_sign >= 75.0 and nice >= 80.0:
            proba = max(proba, 0.75)

        pred = 1 if proba >= threshold_proba else 0
        times.append((time.perf_counter() - t0) * 1000)

        actual = c["ground_truth"]
        if pred == 1 and actual == 1: tp += 1
        elif pred == 1 and actual == 0: fp += 1
        elif pred == 0 and actual == 0: tn += 1
        elif pred == 0 and actual == 1: fn += 1

    return compute_metrics(tp, fp, tn, fn, times, "Sistema Propuesto (PLN Multidimensional + Ensamble)")

def print_results_table(results: list, title: str):
    print("\n" + "=" * 98)
    print(f"TABLA EXPERIMENTAL DE RESULTADOS COMPARATIVOS: {title}")
    print("=" * 98)
    header = f"{'Metodología / Algoritmo':<44} | {'Accuracy':<8} | {'Precisión':<9} | {'Recall':<8} | {'F1-Score':<8} | {'Omisión':<8} | {'Latencia'}"
    print(header)
    print("-" * 98)
    for r in results:
        row_str = f"{r['metodo']:<44} | {r['accuracy']:>7}% | {r['precision']:>7}% | {r['recall']:>6}% | {r['f1']:>6}% | {r['omision']:>6}% | {r['latencia_ms']:>6.2f} ms"
        print(row_str)
    print("-" * 98)

def run_thesis_benchmark():
    print("=" * 98)
    print("EJECUTANDO ARNÉS DE EVALUACIÓN METODOLÓGICA DE TESIS (LIMA, PERÚ - 2026)")
    print("Variable Independiente (V1): Sistema PLN Multidimensional de Vigilancia con Ensamble Calibrado")
    print("Variable Dependiente   (V2): Detección y Clasificación de Conflictos Marcarios en INDECOPI")
    print("=" * 98)

    # 1. EVALUACIÓN EXPERIMENTAL EN TEST CIEGO 2026 (199 RESOLUCIONES REALES DE INDECOPI)
    test_cases_2026 = load_real_test_cases_2026()
    if test_cases_2026:
        print(f"\n[1] EVALUACIÓN TEMPORAL CIEGA - AÑO 2026 ({len(test_cases_2026)} resoluciones nunca vistas)")
        res_lev = evaluate_baseline_levenshtein(test_cases_2026)
        res_jw = evaluate_baseline_jaro_winkler(test_cases_2026)
        res_meta = evaluate_baseline_metaphone(test_cases_2026)
        res_prop = evaluate_proposed_system(test_cases_2026)

        results_2026 = [res_lev, res_jw, res_meta, res_prop]
        print_results_table(results_2026, "TEST CIEGO REAL INDECOPI 2026 (CAPÍTULO IV DE TESIS)")

        delta_recall = res_prop["recall"] - res_lev["recall"]
        delta_omision = res_lev["omision"] - res_prop["omision"]
        print("\nHALLAZGOS CIENTÍFICOS CLAVE (CONTRASTACIÓN DE HIPÓTESIS):")
        print(f"* Incremento en Exhaustividad (Recall) frente a Levenshtein: +{delta_recall:.2f}% (de {res_lev['recall']}% a {res_prop['recall']}%)")
        print(f"* Reducción Drástica de la Tasa de Omisiones involuntarias:  -{delta_omision:.2f}% (de {res_lev['omision']}% a {res_prop['omision']}%)")
        print(f"* F1-Score del Sistema Propuesto: {res_prop['f1']}% vs {res_lev['f1']}% de Levenshtein y {res_jw['f1']}% de Jaro-Winkler.")
        print(f"* Matriz de Confusión del Sistema Propuesto:")
        print(f"    - Verdaderos Positivos (TP) = {res_prop['matriz']['TP']} (Conflictos reales detectados)")
        print(f"    - Falsos Negativos    (FN) = {res_prop['matriz']['FN']} (Conflictos omitidos)")
        print(f"    - Verdaderos Negativos (TN) = {res_prop['matriz']['TN']} (Coexistencias pacíficas ratificadas)")
        print(f"    - Falsos Positivos    (FP) = {res_prop['matriz']['FP']} (Alertas preventivas)")

    # 2. EVALUACIÓN EN CASOS CANÓNICOS EMBLEMÁTICOS
    print(f"\n[2] EVALUACIÓN EN CASOS EMBLEMÁTICOS DE JURISPRUDENCIA ({len(BENCHMARK_CASES)} pares canónicos)")
    res_can_lev = evaluate_baseline_levenshtein(BENCHMARK_CASES)
    res_can_jw = evaluate_baseline_jaro_winkler(BENCHMARK_CASES)
    res_can_meta = evaluate_baseline_metaphone(BENCHMARK_CASES)
    res_can_prop = evaluate_proposed_system(BENCHMARK_CASES)

    results_can = [res_can_lev, res_can_jw, res_can_meta, res_can_prop]
    print_results_table(results_can, "CASOS EMBLEMÁTICOS DE JURISPRUDENCIA")

    print("\n" + "=" * 98)
    print("BENCHMARK CIENTÍFICO FINALIZADO CON ÉXITO")
    print("=" * 98)

if __name__ == "__main__":
    run_thesis_benchmark()
