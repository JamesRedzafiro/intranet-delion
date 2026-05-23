# TODO - Comparación Excel vs Gaceta + API/Thymeleaf

## Objetivo
1) Leer el Excel (archivo .xls en `src/main/resources/static/descargas/excel/`).
2) Extraer registros desde la Gaceta (tabla/HTML con Playwright). --- INNECESARIO, AHORA SE DESCARGA UN EXCEL
3) Crear/guardar “marcas” (registros normalizados).  --- ESTO ES PARA PRUEBAS
4) Calcular similitudes y marcar MATCH/NO_MATCH.  ---- FALTA
5) Exponer resultados al frontend mediante API y/o Thymeleaf.   -FALTA

---

## Estado actual (hallazgos)
- La extracción de Gaceta devuelve `List<MarcaDTO>` con una `descripcion` concatenada; aún no mapea `nombre/titular/clase/expediente/fecha`.   --- QUÉ DEBEMOS HACER PARA EMPEZAR A MAPEARLOS
- No existen controladores REST/MVC ni templates Thymeleaf en el repo (no hay `templates/*.html`).  --- TENEMOS QUE CREARLOS
- Hay un fallo crítico en tests: `StackOverflowError` al construir `MarcaDTO`.  --- A QUÉ SE DEBE EL FALLO?

---

## Paso 0 - Corregir el bug crítico (StackOverflowError)
**Causa probable:** En `MarcaDTO` existe lógica recursiva dentro del constructor/field `MarcaDTO dto = MarcaDTO.builder()...`.  
- Acción: inspeccionar `src/main/java/com/delion/intranet/dto/MarcaDTO.java`.
- Acción: eliminar el campo recursivo `MarcaDTO dto = MarcaDTO.builder()...` y usar solo el constructor/builder estándar.  ---SE ELIMINÓ
- Resultado esperado: `GacetaScraperTest` y `GacetaExcelExtraccionTest` deben correr sin `StackOverflowError`.

---

## Paso 1 - Implementar lectura de Excel .xls
1. Agregar dependencia Apache POI si no existe (para `.xls`, usar HSSF/POI). ---DEBEMOS MODIFICAR LA CARPETA DONDE SE EXTRAEN LOS EXCEL, CADA EXCEL SE DEBE GUARDAR EN UNA CARPETA CON EL RANGO DE FECHAS, SI YA EXISTE LA CARPETA Y TIENE UN ARCHIVO EXCEL DENTRO DE ELLA, ESTE SE DEBE REEMPLAZAR CON LA NUEVA DESCARGA, INTENTA HACER ESTO POST DESCARGA DESDE LA WEB.
2. Crear `ExcelImportService`:
   - Buscar el/los `.xls` dentro de `src/main/resources/static/descargas/excel/`.
   - Elegir el archivo más reciente por fecha/modificación o por nombre (criterio a definir al implementarlo).
   - Mapear columnas a una estructura `MarcaDTO` o a una entidad intermedia “MarcaExcel”.
3. Normalización de campos (upper/trim/sin espacios dobles).
4. Insertar/guardar registros en DB (H2 en test, Postgres en dev).

---

## Paso 2 - Extraer/normalizar registros desde la Gaceta
1. Revisar `GacetaExtractor`:
   - Actualmente llena `MarcaDTO.descripcion`.
2. Implementar `GacetaMarcaParser` (o método auxiliar) que derive una key y/o campos mínimos desde `descripcion`.
3. Enfocar matching por: **(clase + expediente)** (según se acordó).

---

## Paso 3 - Crear modelo para almacenar resultados de comparación
1. Crear entidad `MarcaComparacion` (o similar):
   - id
   - keyExcel
   - keyGaceta
   - similitud (double/int)
   - match (boolean)
   - fechaProceso
2. Crear repository `MarcaComparacionRepository`.

---

## Paso 4 - Matching y similitud
1. Definir función `buildMatchKey(clase, expediente)`.
2. Matching por key exacta.
3. Si no coincide exacto, aplicar tolerancia:
   - expedientes casi iguales (normalización)
   - o fuzzy Levenshtein en nombre si la key no está disponible (fallback).
4. Guardar resultados en `MarcaComparacion`.

---

REALICEMOS TODO HASTA AQUÍ, VEAMOS LA SALIDA DE ESTO POR CONSOLA POR MIENTRAS, LA CREACIÓN DE APIS SEGUIRA DESPUES DE AQUI. 
TAMBIÉN CONSIDERA UN MÉTODO PARA IR LLENANDO LA BASE DE DATOS CON LOS PROPIOS DATOS DEL EXCEL, POR EJEMPLO LA GACETA GUARDA SOLICITUDES DESDE 30/06/2017, PODRÍAMOS HACER UN BUCLE PARA IR REGISTRANDO TODAS LAS MARCAS DESDE ESA FECHA, CLARO, EN ESTE CASO ELIMINANDO LOS EXCEL UNA VEZ SON EXTRAIDOS SU INFORMACIÓN, ESTO SOLO DIME SI ES POSIBLE Y QUE TANTO DAÑO HARÍA A MI LAPTOP EN TEMAS DE RENDIMIENTO

## Paso 5 - Exponer resultados al frontend (API + Thymeleaf)
### API (REST opcional)
- Crear `@RestController`:
  - `GET /api/comparacion?limit=...`
  - retorna JSON con lista de `MarcaComparacion`.

### Thymeleaf (obligatorio según pedido)
- Añadir `spring-boot-starter-thymeleaf` si hace falta.
- Crear template:
  - `src/main/resources/templates/comparacion.html`
  - iterar `th:each` con `comparaciones`.
- Crear `@Controller`:
  - `GET /comparacion`
  - `model.addAttribute("comparaciones", service.findAll(...))`
  - `return "comparacion"`.

---

## Paso 6 - Control de flujo (cómo ejecutar)
1. Test de integración:
   - correr `mvn test`.
2. Endpoint manual:
   - `POST /comparacion/run` (si se decide) o un `CommandLineRunner` bajo perfil.
3. Validar que la tabla en Thymeleaf se renderiza.

---

## Entrega esperada
- Endpoint `/comparacion` (Thymeleaf) mostrando coincidencias.
- Endpoint `/api/comparacion` (JSON) opcional.
- DB con registros importados y resultados de similitud.


