from typing import Optional

# Matriz de conexidad competitiva y complementariedad consolidada por INDECOPI y TJCA
COMPETITIVE_CONNECTIONS = {
    # Cosméticos y Farmacéuticos
    frozenset(["03", "05"]): 85.0,
    
    # Ropa, Calzado, Cuero y Accesorios
    frozenset(["18", "25"]): 80.0,
    frozenset(["14", "25"]): 70.0,
    frozenset(["14", "18"]): 65.0,

    # Alimentos, Bebidas y Restaurantes
    frozenset(["29", "30"]): 85.0,
    frozenset(["30", "32"]): 75.0,
    frozenset(["32", "33"]): 80.0,
    frozenset(["29", "31"]): 70.0,
    frozenset(["30", "43"]): 80.0,
    frozenset(["32", "43"]): 75.0,
    frozenset(["33", "43"]): 75.0,
    frozenset(["29", "43"]): 80.0,

    # Tecnología, Software y Telecomunicaciones
    frozenset(["09", "42"]): 90.0,
    frozenset(["09", "38"]): 80.0,
    frozenset(["38", "42"]): 80.0,

    # Educación, Publicaciones y Entretenimiento
    frozenset(["16", "41"]): 75.0,

    # Finanzas, Seguros e Inmobiliario
    frozenset(["36", "37"]): 65.0,
}

def clean_class_number(class_str: Optional[str]) -> Optional[str]:
    """Normaliza el número de clase Niza a formato de dos dígitos (ej: '3' -> '03')."""
    if not class_str:
        return None
    cleaned = "".join([c for c in str(class_str) if c.isdigit()])
    if not cleaned:
        return None
    try:
        val = int(cleaned)
        if 1 <= val <= 45:
            return f"{val:02d}"
    except ValueError:
        pass
    return None

def compute_nice_affinity(class_a: Optional[str], class_b: Optional[str]) -> float:
    """
    Calcula el porcentaje de afinidad competitiva entre dos Clases Niza (0.0 a 100.0).
    """
    ca = clean_class_number(class_a)
    cb = clean_class_number(class_b)

    if not ca or not cb:
        # Si no se especifica clase, se asume un escenario neutral
        return 50.0

    # 1. Clases idénticas: Conflicto pleno de productos/servicios
    if ca == cb:
        return 100.0

    # 2. Conexidad competitiva directa tabulada
    pair = frozenset([ca, cb])
    if pair in COMPETITIVE_CONNECTIONS:
        return COMPETITIVE_CONNECTIONS[pair]

    # 3. Clase 35 (Comercialización y Retail) vinculada con clases de productos
    if "35" in pair:
        # Si una marca es tienda/distribución (35) y la otra es el producto concreto, INDECOPI suele hallar conexidad
        return 60.0

    # 4. Clases disímiles sin conexión competitiva evidente
    return 10.0
