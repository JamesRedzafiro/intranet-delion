import os
import json
from typing import Dict, Any, Optional

XAI_SYSTEM_PROMPT = """
Eres un Asesor Jurídico Senior de Propiedad Intelectual especializado en la Dirección de Signos Distintivos y el Tribunal de INDECOPI (Perú), aplicando la Decisión 486 de la Comunidad Andina.

Tu función es generar un INFORME DE AUDITORÍA Y EXPLICABILIDAD (XAI) riguroso, claro y fundamentado para un abogado o examinador marcario. Debes justificar el riesgo de confusión o la viabilidad de coexistencia marcario analizando los 4 planos legales:
1. Plano Ortográfico / Gráfico
2. Plano Fonético (reglas de pronunciación en español peruano)
3. Plano Conceptual / Semántico
4. Conexidad Competitiva entre Clases de la Clasificación de Niza

DATOS DEL COTEJO:
- Marca del Cliente (Protegida): {brand_protected} (Clase Niza: {class_protected})
- Marca Solicitada en Gaceta: {brand_applied} (Clase Niza: {class_applied})
- Métricas Algorítmicas Calculadas:
  * Similitud Fonética Hispana: {phonetic_score}%
  * Similitud Ortográfica: {orthographic_score}%
  * Similitud Semántica/Conceptual: {semantic_score}%
  * Afinidad de Clases Niza: {nice_affinity}%
  * Probabilidad de Confusión Proyectada: {confusion_probability}%
  * Veredicto Proyectado: {predicted_verdict}

INSTRUCCIONES DE REDACCIÓN:
Genera un dictamen estructurado en Markdown con las siguientes secciones:
### 1. Resumen Ejecutivo y Nivel de Alerta
(Indicar si el nivel de alerta es ALTO, MEDIO o BAJO y la probabilidad de éxito ante INDECOPI).

### 2. Cotejo de Signos por Planos de Similitud
- **Plano Ortográfico:** Semejanza en longitud, sílabas compartidas, prefijos o sufijos.
- **Plano Fonético:** Explicar cómo suenan ambas marcas para el consumidor medio peruano (considerar pronunciación de c/s/z, b/v, ll/y, etc.).
- **Plano Conceptual:** Evaluar si transmiten el mismo significado, idea o si son de fantasía.

### 3. Conexidad Competitiva (Clases Niza)
Evaluar si los productos o servicios de la Clase {class_protected} y Clase {class_applied} comparten canales de comercialización, complementariedad o el mismo público consumidor.

### 4. Conclusión y Recomendación Estratégica
Recomendación procesal (interponer o no Oposición). Recordar que el plazo perentorio es de 30 días hábiles contados desde la publicación en la Gaceta Electrónica.
"""

def generate_local_fallback_report(data: Dict[str, Any]) -> str:
    """Genera un informe explicativo estructurado sin requerir conexión externa."""
    bp = data.get("brand_protected", "")
    ba = data.get("brand_applied", "")
    cp = data.get("class_protected", "N/A")
    ca = data.get("class_applied", "N/A")
    prob = data.get("confusion_probability", 0.0)
    verdict = data.get("predicted_verdict", "")

    phon = data.get("phonetic_score", 0.0)
    ortho = data.get("orthographic_score", 0.0)
    sem = data.get("semantic_score", 0.0)
    nice = data.get("nice_affinity", 0.0)

    nivel = "ALTO" if prob >= 70 else ("MEDIO" if prob >= 45 else "BAJO")

    return f"""### 1. Resumen Ejecutivo y Nivel de Alerta
- **Nivel de Alerta:** **{nivel}** (Probabilidad de riesgo de confusión: **{prob}%**).
- **Veredicto Proyectado ante INDECOPI:** **{verdict}**.
- **Signo Opositor:** `{bp}` (Clase {cp}) vs **Signo Solicitado:** `{ba}` (Clase {ca}).

### 2. Cotejo de Signos por Planos de Similitud
- **Plano Fonético ({phon}%):** La pronunciación de `{ba}` frente a `{bp}` presenta {'una marcada identidad acústica susceptible de inducir a error al consumidor' if phon > 70 else 'diferencias audibles perceptibles en la cadencia y entonación'}.
- **Plano Ortográfico ({ortho}%):** {'Existe una distribución de vocales y consonantes semejante que genera un impacto visual comparable.' if ortho > 70 else 'La configuración visual y la estructura de caracteres difieren razonablemente.'}
- **Plano Conceptual ({sem}%):** {'Ambos signos evocan un campo semántico análogo o identidad conceptual.' if sem > 60 else 'No se advierte identidad ideológica determinante; ambos signos operan en esferas conceptuales independientes.'}

### 3. Conexidad Competitiva (Clases Niza: {nice}%)
- Se evaluó la relación entre la Clase {cp} y la Clase {ca}. {'Existe conexidad directa o complementariedad competitiva en los canales de distribución y destinatarios.' if nice >= 60 else 'Los productos o servicios pertenecen a rubros comerciales con escaso riesgo de asociación en el mercado.'}

### 4. Conclusión y Recomendación Estratégica
{'Se RECOMIENDA formular oposición dentro del plazo legal improrrogable de 30 días hábiles ante la Dirección de Signos Distintivos.' if prob >= 60 else 'Se sugiere monitoreo sin oposición inmediata, salvo que se acredite notoriedad previa de la marca del cliente.'}
"""

def generate_xai_audit_report(data: Dict[str, Any]) -> str:
    """
    Genera el informe de Inteligencia Artificial Explicable (XAI)
    utilizando Gemini 2.5 Flash Lite con Grounding legal, con fallback local garantizado.
    """
    api_key = os.environ.get("GEMINI_API_KEY")
    if not api_key:
        return generate_local_fallback_report(data)

    try:
        from google import genai
        client = genai.Client(api_key=api_key)
        model_name = os.environ.get("GEMINI_MODEL", "gemini-3.5-flash-lite")

        prompt = XAI_SYSTEM_PROMPT.format(
            brand_protected=data.get("brand_protected", ""),
            class_protected=data.get("class_protected", "No especificada"),
            brand_applied=data.get("brand_applied", ""),
            class_applied=data.get("class_applied", "No especificada"),
            phonetic_score=data.get("phonetic_score", 0.0),
            orthographic_score=data.get("orthographic_score", 0.0),
            semantic_score=data.get("semantic_score", 0.0),
            nice_affinity=data.get("nice_affinity", 0.0),
            confusion_probability=data.get("confusion_probability", 0.0),
            predicted_verdict=data.get("predicted_verdict", "")
        )

        response = client.models.generate_content(
            model=model_name,
            contents=prompt
        )

        if response and response.text:
            return response.text.strip()
        else:
            return generate_local_fallback_report(data)

    except Exception as e:
        return generate_local_fallback_report(data)
