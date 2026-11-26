import os
import sys
import json
import csv
import argparse
from pathlib import Path

# Configurar codificación UTF-8 para consola en Windows
if hasattr(sys.stdout, 'reconfigure'):
    sys.stdout.reconfigure(encoding='utf-8')
if hasattr(sys.stderr, 'reconfigure'):
    sys.stderr.reconfigure(encoding='utf-8')

try:
    from pypdf import PdfReader
except ImportError:
    print("Aviso: pypdf no está instalado. Ejecuta: pip install pypdf google-genai")

EXTRACTION_PROMPT = """
Eres un experto abogado en Propiedad Intelectual especializado en la Dirección de Signos Distintivos y Sala Especializada de INDECOPI (Perú).
Analiza el siguiente texto de una resolución oficial de INDECOPI y extrae la información jurídica del cotejo de marcas en formato JSON estricto.

INSTRUCCIONES DE EXTRACCIÓN:
1. Identifica las denominaciones (nombres) de los signos en conflicto:
   - "marca_solicitada": la denominación o nombre de la marca solicitada (en MAYÚSCULAS).
   - "marca_opositora": la denominación o nombre de la marca opositora o antecedente citada (en MAYÚSCULAS).
   - "hay_conflicto_marcas": true si existe una confrontación o análisis comparativo entre marcas; false si es un trámite puramente formal sin marcas en contraparte.
2. Identifica los detalles jurídicos:
   - "resolucion_numero": número oficial de resolución (ej. "0319-2026/CSD-INDECOPI").
   - "clase_solicitada": número de clase Niza (01 a 45).
   - "clase_opositora": número de clase Niza (01 a 45).
   - "fallo": "FUNDADA" (si se acogió la oposición / denegó registro por riesgo de confusión), "INFUNDADA" (si se desestimó la oposición y se otorgó registro al no haber confusión), u "OTRO".
   - "hay_riesgo_confusion": true si INDECOPI concluyó que hay riesgo de confusión o asociación; false si determinó que no hay confusión.
   - "criterio_principal": factor decisivo ("FONETICO", "ORTOGRAFICO", "CONCEPTUAL", "CONEXIDAD_NIZA").
   - "resumen": explicación de 2 líneas del fundamento del fallo.

Texto de la resolución:
\"\"\"
{document_text}
\"\"\"

Responde ÚNICAMENTE con el objeto JSON con este esquema:
{
  "hay_conflicto_marcas": true/false,
  "resolucion_numero": "string",
  "marca_solicitada": "string",
  "marca_opositora": "string",
  "clase_solicitada": "string",
  "clase_opositora": "string",
  "fallo": "FUNDADA" | "INFUNDADA" | "OTRO",
  "hay_riesgo_confusion": true/false,
  "criterio_principal": "FONETICO" | "ORTOGRAFICO" | "CONCEPTUAL" | "CONEXIDAD_NIZA",
  "resumen": "string"
}
"""

def extract_text_from_pdf(pdf_path: Path, max_pages: int = 15) -> str:
    reader = PdfReader(str(pdf_path))
    text_pieces = []
    num_pages = len(reader.pages)
    
    if num_pages <= max_pages:
        for page in reader.pages:
            t = page.extract_text()
            if t:
                text_pieces.append(t)
    else:
        for i in range(5):
            t = reader.pages[i].extract_text()
            if t:
                text_pieces.append(t)
        for i in range(num_pages - 5, num_pages):
            t = reader.pages[i].extract_text()
            if t:
                text_pieces.append(t)

    return "\n".join(text_pieces)

def count_syllables_es(word: str) -> int:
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

FIELDNAMES = [
    "archivo", "resolucion_numero", "año_resolucion", "organo_resolutivo",
    "marca_solicitada", "marca_opositora",
    "longitud_solicitada", "longitud_opositora", "diferencia_longitud",
    "num_silabas_solicitada", "num_silabas_opositora",
    "es_marca_corta", "misma_silaba_inicial",
    "clase_solicitada", "clase_opositora", "es_misma_clase",
    "fallo", "hay_riesgo_confusion", "criterio_principal", "resumen"
]

def process_year(year: str, base_pdf_dir: Path, output_dir: Path, client, model_name: str):
    year_folder = base_pdf_dir / year
    if not year_folder.exists():
        print(f"⚠️ La carpeta para el año {year} no existe: {year_folder}")
        return

    output_csv = output_dir / f"dataset_indecopi_{year}.csv"
    pdf_files = [p for p in year_folder.glob("*.pdf") if p.stat().st_size > 2000]

    print(f"\n================================================================================")
    print(f"▶ PROCESANDO AÑO: {year} ({len(pdf_files)} resoluciones válidas en disco)")
    print(f"  Salida: {output_csv}")
    print(f"================================================================================")

    processed_files = set()
    existing_rows = []
    if output_csv.exists():
        try:
            with open(output_csv, mode="r", encoding="utf-8") as f:
                reader = csv.DictReader(f)
                for r in reader:
                    existing_rows.append(r)
                    if r.get("archivo"):
                        processed_files.add(r["archivo"])
            print(f"Cargadas {len(existing_rows)} resoluciones previamente procesadas.")
        except Exception as e:
            print(f"Aviso al leer dataset previo de {year}: {e}")

    new_pdfs = [p for p in pdf_files if p.name not in processed_files]
    print(f"Nuevos PDFs pendientes de procesar para {year}: {len(new_pdfs)}")

    if not new_pdfs:
        print(f"[OK] Año {year} ya está completamente procesado.")
        return

    total_validas = len(existing_rows)
    file_mode = "a" if output_csv.exists() and len(existing_rows) > 0 else "w"

    with open(output_csv, mode=file_mode, newline="", encoding="utf-8") as f:
        writer = csv.DictWriter(f, fieldnames=FIELDNAMES)
        if file_mode == "w":
            writer.writeheader()

        for idx, pdf in enumerate(new_pdfs, start=1):
            print(f"[{idx}/{len(new_pdfs)}] Analizando ({year}): {pdf.name} ...")
            try:
                text = extract_text_from_pdf(pdf)
                if len(text.strip()) < 100:
                    print(f"   [AVISO] Texto insuficiente en {pdf.name}, omitiendo.")
                    continue

                prompt = EXTRACTION_PROMPT.replace("{document_text}", text[:15000])

                response = client.models.generate_content(
                    model=model_name,
                    contents=prompt,
                    config={
                        'response_mime_type': 'application/json'
                    }
                )

                data = json.loads(response.text)

                m_sol = str(data.get("marca_solicitada") or "").upper().strip()
                m_opo = str(data.get("marca_opositora") or "").upper().strip()

                if not data.get("hay_conflicto_marcas", True) or not m_sol or not m_opo:
                    print(f"   [INFO] Omitido: Trámite sin cotejo de marcas ({m_sol} vs {m_opo}).")
                    continue

                c_sol = str(data.get("clase_solicitada") or "").zfill(2)
                c_opo = str(data.get("clase_opositora") or "").zfill(2)
                num_res = str(data.get("resolucion_numero") or "")

                organo = "CSD"
                if "/tpi" in num_res.lower() or "/spi" in num_res.lower():
                    organo = "TPI"

                len_sol = len(m_sol)
                len_opo = len(m_opo)
                diff_len = abs(len_sol - len_opo)
                syl_sol = count_syllables_es(m_sol)
                syl_opo = count_syllables_es(m_opo)
                es_corta = (len_sol <= 4 or len_opo <= 4)
                misma_silaba = (get_initial_syllable(m_sol) == get_initial_syllable(m_opo))
                misma_clase = (c_sol == c_opo)

                row = {
                    "archivo": pdf.name,
                    "resolucion_numero": num_res,
                    "año_resolucion": year,
                    "organo_resolutivo": organo,
                    "marca_solicitada": m_sol,
                    "marca_opositora": m_opo,
                    "longitud_solicitada": len_sol,
                    "longitud_opositora": len_opo,
                    "diferencia_longitud": diff_len,
                    "num_silabas_solicitada": syl_sol,
                    "num_silabas_opositora": syl_opo,
                    "es_marca_corta": es_corta,
                    "misma_silaba_inicial": misma_silaba,
                    "clase_solicitada": c_sol,
                    "clase_opositora": c_opo,
                    "es_misma_clase": misma_clase,
                    "fallo": data.get("fallo", ""),
                    "hay_riesgo_confusion": data.get("hay_riesgo_confusion", False),
                    "criterio_principal": data.get("criterio_principal", ""),
                    "resumen": data.get("resumen", "")
                }

                writer.writerow(row)
                f.flush()
                total_validas += 1
                print(f"   ✅ [OK] {m_sol} (L={len_sol}) vs {m_opo} (L={len_opo}) | Fallo: {row['fallo']}")

            except Exception as e:
                print(f"   [ERROR] Procesando {pdf.name}: {e}")

    print(f"\n[FINALIZADO AÑO {year}] Dataset acumulado en: {output_csv.resolve()} ({total_validas} registros)")

def merge_all_years(output_dir: Path, years: list[str]):
    master_csv = output_dir / "dataset_indecopi_denominativas.csv"
    print(f"\n================================================================================")
    print(f"▶ CONSOLIDANDO DATASETS POR AÑO EN ARCHIVO MAESTRO: {master_csv.name}")
    print(f"================================================================================")

    all_rows = []
    seen_keys = set()

    for y in years:
        year_csv = output_dir / f"dataset_indecopi_{y}.csv"
        if not year_csv.exists():
            print(f"Aviso: No se encontró {year_csv.name}, omitiendo.")
            continue

        count = 0
        with open(year_csv, mode="r", encoding="utf-8") as f:
            reader = csv.DictReader(f)
            for r in reader:
                key = (r.get("marca_solicitada", ""), r.get("marca_opositora", ""), r.get("resolucion_numero", ""))
                if key not in seen_keys:
                    seen_keys.add(key)
                    all_rows.append(r)
                    count += 1
        print(f" - Año {y}: {count} resoluciones incorporadas.")

    with open(master_csv, mode="w", newline="", encoding="utf-8") as f:
        writer = csv.DictWriter(f, fieldnames=FIELDNAMES)
        writer.writeheader()
        writer.writerows(all_rows)

    print(f"\n✅ DATASET MAESTRO UNIFICADO CON ÉXITO: {len(all_rows)} resoluciones totales")
    print(f"   Ruta: {master_csv.resolve()}")

def main():
    parser = argparse.ArgumentParser(description="Extracción estructurada con IA por años")
    parser.add_argument("--year", type=str, help="Año a procesar (ej. 2026, 2025, 2024)")
    parser.add_argument("--all", action="store_true", help="Procesar 2026, 2025 y 2024 en secuencia y luego consolidar")
    parser.add_argument("--merge", action="store_true", help="Consolidar los CSVs por año existentes en el dataset maestro")
    parser.add_argument("--input-dir", type=str, default="ai-service/data/resoluciones_pdf", help="Directorio base de PDFs")
    parser.add_argument("--output-dir", type=str, default="ai-service/data", help="Directorio de salida de CSVs")

    args = parser.parse_args()

    output_dir = Path(args.output_dir)
    input_dir = Path(args.input_dir)
    years = ["2026", "2025", "2024"]

    if args.merge:
        merge_all_years(output_dir, years)
        return

    key = os.environ.get("GEMINI_API_KEY")
    if not key:
        print("Error: Configura la variable de entorno GEMINI_API_KEY antes de ejecutar.")
        sys.exit(1)

    from google import genai
    client = genai.Client(api_key=key)
    model_name = os.environ.get("GEMINI_MODEL", "gemini-3.6-flash")

    if args.all:
        for y in years:
            process_year(y, input_dir, output_dir, client, model_name)
        merge_all_years(output_dir, years)
    elif args.year:
        process_year(args.year, input_dir, output_dir, client, model_name)
    else:
        print("Uso: python extract_resolutions_gemini.py [--year 2026 | --all | --merge]")

if __name__ == "__main__":
    main()
