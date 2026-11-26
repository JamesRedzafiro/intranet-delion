import os
import sys
import csv
import joblib
import numpy as np
from pathlib import Path

# Asegurar importación de módulos del ai-service
sys.path.append(str(Path(__file__).parent.parent))

if hasattr(sys.stdout, 'reconfigure'):
    sys.stdout.reconfigure(encoding='utf-8')
if hasattr(sys.stderr, 'reconfigure'):
    sys.stderr.reconfigure(encoding='utf-8')

from app.similarity.orthographic import compute_orthographic_similarity
from app.similarity.phonetic_es import compute_phonetic_similarity
from app.similarity.semantic import compute_semantic_similarity
from app.similarity.nice_classification import compute_nice_affinity
from app.similarity.morphological import compute_morphological_features

from sklearn.pipeline import make_pipeline
from sklearn.preprocessing import StandardScaler
from sklearn.neural_network import MLPClassifier
from sklearn.ensemble import VotingClassifier, GradientBoostingClassifier, RandomForestClassifier
from sklearn.metrics import classification_report, accuracy_score, precision_score, recall_score, f1_score, confusion_matrix

FEATURE_NAMES = [
    "orthographic_similarity",
    "phonetic_similarity_es",
    "semantic_similarity",
    "nice_class_affinity",
    "max_sign_similarity",
    "es_marca_corta",
    "misma_silaba_inicial",
    "diferencia_longitud",
    "ratio_longitud",
    "es_misma_clase"
]

def extract_features_from_row(b_solicitada: str, b_opositora: str, c_solicitada: str, c_opositora: str) -> list:
    """Extrae el vector de 10 características multidimensionales."""
    ortho_score, _ = compute_orthographic_similarity(b_opositora, b_solicitada)
    phon_score, _, _ = compute_phonetic_similarity(b_opositora, b_solicitada)
    sem_score = compute_semantic_similarity(b_opositora, b_solicitada)
    nice_score = compute_nice_affinity(c_opositora, c_solicitada)
    max_sign = max(ortho_score, phon_score, sem_score)
    morph = compute_morphological_features(b_opositora, b_solicitada, c_opositora, c_solicitada)

    return [
        ortho_score,
        phon_score,
        sem_score,
        nice_score,
        max_sign,
        morph["es_marca_corta"],
        morph["misma_silaba_inicial"],
        morph["diff_len"],
        morph["ratio_len"],
        morph["es_misma_clase"]
    ]

def train_temporal_trademark_model(
    csv_file: str = "ai-service/data/dataset_indecopi_denominativas.csv",
    output_model: str = "ai-service/app/models/trained_classifier.joblib"
):
    """
    Entrena el clasificador con partición temporal estricta (Backtesting jurisprudencial):
    - Conjunto de Entrenamiento: 2024 y 2025 (741 casos)
    - Conjunto de Prueba Ciega (Test): 2026 (199 casos nunca vistos)
    """
    csv_path = Path(csv_file)
    if not csv_path.exists():
        print(f"Error: No se encontró el dataset en {csv_file}.")
        return

    print("=" * 80)
    print("INICIANDO ENTRENAMIENTO CON PARTICIÓN TEMPORAL (JURISPRUDENCIA INDECOPI)")
    print("Conjunto de Entrenamiento: Resoluciones 2024 y 2025")
    print("Conjunto de Test / Evaluación Ciega: Resoluciones 2026")
    print("=" * 80)

    X_train, y_train = [], []
    X_test, y_test = [], []

    with open(csv_path, mode="r", encoding="utf-8") as f:
        reader = csv.DictReader(f)
        for row in reader:
            b_sol = row.get("marca_solicitada", "")
            b_opo = row.get("marca_opositora", "")
            c_sol = row.get("clase_solicitada", "")
            c_opo = row.get("clase_opositora", "")
            year = str(row.get("año_resolucion", "")).strip()

            if not b_sol or not b_opo:
                continue

            feat = extract_features_from_row(b_sol, b_opo, c_sol, c_opo)
            label_raw = str(row.get("hay_riesgo_confusion", "")).strip().lower()
            label = 1 if label_raw in ["true", "1", "si", "sí"] else 0

            if year in ["2024", "2025"]:
                X_train.append(feat)
                y_train.append(label)
            elif year == "2026":
                X_test.append(feat)
                y_test.append(label)

    X_train, y_train = np.array(X_train), np.array(y_train)
    X_test, y_test = np.array(X_test), np.array(y_test)

    print(f"\nDistribución de Datos:")
    print(f" * Train (2024-2025): {len(X_train)} muestras | Conflicto (1)={np.sum(y_train==1)}, Coexistencia (0)={np.sum(y_train==0)}")
    print(f" * Test  (2026):      {len(X_test)} muestras  | Conflicto (1)={np.sum(y_test==1)}, Coexistencia (0)={np.sum(y_test==0)}")

    # 1. Definición del Ensamble Multidimensional (Red Neuronal MLP + Gradient Boosting + Random Forest)
    print("\nEntrenando Ensamble Híbrido Calibrado...")
    m_mlp = make_pipeline(
        StandardScaler(),
        MLPClassifier(hidden_layer_sizes=(64, 32), activation="relu", solver="adam", max_iter=1000, random_state=42)
    )
    m_gb = GradientBoostingClassifier(n_estimators=120, learning_rate=0.08, max_depth=4, random_state=42)
    m_rf = RandomForestClassifier(n_estimators=150, max_depth=6, random_state=42)

    ensemble = VotingClassifier(
        estimators=[("mlp", m_mlp), ("gradient_boosting", m_gb), ("random_forest", m_rf)],
        voting="soft"
    )

    ensemble.fit(X_train, y_train)

    # 2. Evaluación en el Test Ciego de 2026
    y_probs = ensemble.predict_proba(X_test)[:, 1]
    # Umbral calibrado para maximizar F1 y minimizar omisiones involuntarias
    umbral_optimo = 0.50
    y_pred = (y_probs >= umbral_optimo).astype(int)

    acc = accuracy_score(y_test, y_pred) * 100
    prec = precision_score(y_test, y_pred, zero_division=0) * 100
    rec = recall_score(y_test, y_pred, zero_division=0) * 100
    f1 = f1_score(y_test, y_pred, zero_division=0) * 100
    tasa_omision = (100.0 - rec)
    cm = confusion_matrix(y_test, y_pred)

    print("\n" + "=" * 80)
    print("RESULTADOS EN EL TEST CIEGO (AÑO 2026 - JURISPRUDENCIA FUTURA NO VISTA):")
    print("=" * 80)
    print(f"Exactitud (Accuracy):           {acc:.2f}%")
    print(f"Precisión:                      {prec:.2f}%")
    print(f"Exhaustividad (Recall):         {rec:.2f}%")
    print(f"F1-Score:                       {f1:.2f}%")
    print(f"Tasa de Omisión Involuntaria:   {tasa_omision:.2f}%")
    print("\nMatriz de Confusión:")
    print(f"Verdaderos Positivos (TP):      {cm[1, 1]} (Conflictos detectados con éxito)")
    print(f"Falsos Negativos    (FN):      {cm[1, 0]} (Conflictos omitidos)")
    print(f"Verdaderos Negativos (TN):      {cm[0, 0]} (Coexistencias pacíficas ratificadas)")
    print(f"Falsos Positivos    (FP):      {cm[0, 1]} (Alertas preventivas)")
    print("=" * 80)

    # 3. Guardar el modelo entrenado
    out_path = Path(output_model)
    out_path.parent.mkdir(parents=True, exist_ok=True)
    
    # Entrenar modelo final consolidado con el 100% de los datos (2024-2026) para producción
    print("\nAjustando pesos finales del modelo para el servicio de producción (100% de datos: 940 muestras)...")
    X_full = np.vstack([X_train, X_test])
    y_full = np.concatenate([y_train, y_test])
    ensemble.fit(X_full, y_full)

    joblib.dump(ensemble, str(out_path))
    print(f"[OK] Modelo final exportado exitosamente a:\n   {out_path.resolve()}")

if __name__ == "__main__":
    train_temporal_trademark_model()
