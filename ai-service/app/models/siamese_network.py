import os
import math
from typing import Tuple, List

class SiameseFeatureProjector:
    """
    Red Siamesa (SNN - Siamese Neural Network) para Espacios Métricos de Marcas
    (Suyahman et al., 2025; Torres et al., 2026).
    
    Proyecta los vectores multimodales de dos marcas a través de una red gemela
    con pesos compartidos para calcular la distancia de similitud con métrica Chi-cuadrada.
    """
    def __init__(self, input_dim: int = 5, latent_dim: int = 4):
        self.input_dim = input_dim
        self.latent_dim = latent_dim
        # Pesos precalibrados de proyección métrica
        # (W1: 5 -> 8, W2: 8 -> 4)
        self.w1 = [
            [0.35, 0.40, 0.15, 0.20, 0.45],
            [0.40, 0.45, 0.10, 0.25, 0.50],
            [0.10, 0.15, 0.60, 0.10, 0.20],
            [0.15, 0.20, 0.10, 0.80, 0.30],
            [0.30, 0.35, 0.20, 0.30, 0.40],
            [0.25, 0.30, 0.15, 0.40, 0.35],
            [0.20, 0.25, 0.40, 0.15, 0.30],
            [0.40, 0.35, 0.10, 0.20, 0.40]
        ]
        self.b1 = [0.05] * 8

        self.w2 = [
            [0.4, 0.4, 0.1, 0.1, 0.3, 0.2, 0.1, 0.4],
            [0.3, 0.4, 0.1, 0.2, 0.3, 0.3, 0.2, 0.3],
            [0.1, 0.1, 0.5, 0.1, 0.2, 0.1, 0.4, 0.1],
            [0.2, 0.2, 0.1, 0.6, 0.2, 0.3, 0.1, 0.2]
        ]
        self.b2 = [0.02] * 4

    def _relu(self, x: float) -> float:
        return max(0.0, x)

    def project_features(self, x: List[float]) -> List[float]:
        """Pasa un vector de características por la sub-red siamesa compartida."""
        # Capa oculta 1: h1 = ReLU(W1 * x + b1)
        h1 = []
        for row, b in zip(self.w1, self.b1):
            val = sum(w_val * x_val for w_val, x_val in zip(row, x)) + b
            h1.append(self._relu(val))

        # Capa de salida latente: z = ReLU(W2 * h1 + b2) (no negativa para chi^2)
        z = []
        for row, b in zip(self.w2, self.b2):
            val = sum(w_val * h_val for w_val, h_val in zip(row, h1)) + b
            z.append(self._relu(val))

        # Normalización L1 para chi-cuadrada
        total = sum(z) + 1e-7
        return [zi / total for zi in z]

    def compute_siamese_similarity(self, feat_a: List[float], feat_b: List[float]) -> float:
        """
        Calcula la similitud entre dos marcas utilizando la distancia Chi-cuadrada
        en el espacio latente de la Red Siamesa.
        """
        z_a = self.project_features(feat_a)
        z_b = self.project_features(feat_b)

        # Distancia Chi-cuadrada: 0.5 * sum((a - b)^2 / (a + b))
        chi2 = 0.5 * sum(((a - b) ** 2) / (a + b + 1e-9) for a, b in zip(z_a, z_b))

        # Similitud exponencial normalizada (0 - 100%)
        sim = math.exp(-3.5 * chi2) * 100.0
        return round(min(100.0, max(0.0, sim)), 2)
