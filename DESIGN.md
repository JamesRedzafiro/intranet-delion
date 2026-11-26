# Estudio Delion — Sistema de Diseño & Especificación Visual (DESIGN.md)

> **Documento Normativo de Identidad Visual, Arquitectura UX y Sistema de Tokens**  
> **Proyecto:** Intranet Delion & AI Surveillance Platform  
> **Área:** Propiedad Intelectual, Litigios y Vigilancia Tecnológica Marcaria (INDECOPI)  
> **Vigencia:** 2024–2026

---

## 1. Filosofía de Diseño: *Crafted & Anti-AI Cliché*

La interfaz de la Intranet Delion no debe lucir como un software genérico generado por IA (tarjetas simétricas flotantes con sombras púrpuras, bordes excesivamente redondeados ni paletas predeterminadas de Tailwind).

El diseño refleja la **autoridad de una firma jurídica fundada en 1984**, combinada con la **densidad quirúrgica de una terminal de alta precisión** (estilo *Bloomberg / Linear* adaptado a litigios de propiedad intelectual).

### Principios Fundamentales
1. **Densidad y Escaneo Rápido:** Información tabular compacta, números tabulares (`tabular-nums`) y jerarquías visuales claras que permitan auditar 100 expedientes sin fatiga visual.
2. **Tipografía Intencional:**
   * **Editorial / Prestigio Jurídico:** *Instrument Serif* para encabezados institucionales.
   * **Lectura Operativa:** *Plus Jakarta Sans* para interfaz general, etiquetas y modales.
   * **Datos Forenses:** *JetBrains Mono* para números de expediente, porcentajes, clases Niza y códigos legales.
3. **Líneas Capilares (*Hairlines*):** Separación mediante bordes sutiles de 1px (`rgba(255,255,255,0.08)` en oscuro, `#E2E8F0` en claro), evitando sombras difusas pesadas.
4. **Radio de Borde Quirúrgico:** Bordes ligeramente redondeados de `2px` a `4px` para botones y tarjetas; nunca bordes estilo píldora desmedidos que restan seriedad profesional.

---

## 2. Tokens del Sistema

### A. Paleta de Colores

#### 1. Modo Oscuro (Terminal / Nocturno)
* **`--bg-terminal`:** `#080B11` (Negro obsidiana profundo, fondo principal).
* **`--surface-terminal`:** `#0E131F` (Superficie de tablas, paneles y tarjetas).
* **`--elevated-terminal`:** `#141B2D` (Fondos de encabezados, hovers y modales).
* **`--border-terminal`:** `rgba(255, 255, 255, 0.08)` (Hairline estándar).
* **`--border-subtle`:** `rgba(255, 255, 255, 0.04)` (Divisores secundarios).

#### 2. Modo Claro (Alabastro / Diurno)
* **`--bg-light`:** `#F8FAFC` (Alabastro neutro, descanso visual).
* **`--surface-light`:** `#FFFFFF` (Blanco puro para tarjetas y tablas).
* **`--border-light`:** `#E2E8F0` (Gris tenue estándar).
* **`--border-light-subtle`:** `#F1F5F9` (Divisores internos).

#### 3. Identidad Institucional Delion
* **`--delion-gold`:** `#C59A45` (Oro institucional primario, acento de acciones clave).
* **`--delion-gold-hover`:** `#D8AE58` (Estado hover de acciones doradas).
* **`--delion-gold-muted`:** `rgba(197, 154, 69, 0.15)` (Chips y badges destacados).
* **`--delion-navy`:** `#061224` (Azul marino solemne, contraste principal).
* **`--delion-navy-soft`:** `#0E1E38` (Variante intermedia para tarjetas).

#### 4. Semáforo Semántico de Riesgo Marcarlo
* **Crítico ($\ge 90\%$ de conflicto):**
  * Color: `#E11D48` (Rose 600) | Fondo chip: `rgba(225, 29, 72, 0.10)` | Borde: `rgba(225, 29, 72, 0.25)`.
  * Significado: Identidad o cuasi-identidad fonética/gráfica en clases idénticas o altamente conexas. Oposición obligatoria.
* **Alto ($70\% - 89\%$ de conflicto):**
  * Color: `#D97706` (Amber 600) | Fondo chip: `rgba(217, 119, 6, 0.10)` | Borde: `rgba(217, 119, 6, 0.25)`.
  * Significado: Similitud sustancial con riesgo de asociación o dilución marcaria. Oposición recomendada.
* **Medio ($40\% - 69\%$ de conflicto):**
  * Color: `#0284C7` (Sky 600) | Fondo chip: `rgba(2, 132, 199, 0.10)` | Borde: `rgba(2, 132, 199, 0.25)`.
  * Significado: Conexidad secundaria o signos mixtos con elementos diferenciadores. Requiere dictamen legal.
* **Bajo / Seguro ($< 40\%$ de conflicto):**
  * Color: `#059669` (Emerald 600) | Fondo chip: `rgba(5, 150, 105, 0.10)` | Borde: `rgba(5, 150, 105, 0.25)`.
  * Significado: Coexistencia pacífica viable sin riesgo de confusión.

---

## 3. Escala Tipográfica

| Nivel | Fuente | Tamaño | Peso | Uso |
| :--- | :--- | :--- | :--- | :--- |
| **Display H1** | *Instrument Serif* | 36px–44px | 400 | Título principal de la plataforma |
| **Section H2** | *Instrument Serif* | 24px–28px | 400 | Títulos de vistas y cabeceras de modales |
| **Subtitle H3** | *Plus Jakarta Sans* | 16px–18px | 600 | Títulos de secciones secundarias |
| **Body Standard** | *Plus Jakarta Sans* | 13px–14px | 400/500 | Párrafos, modales, descripciones legales |
| **Data Dense** | *JetBrains Mono* | 11px–12px | 500/600 | Filas de tabla, expedientes, botones compactos |
| **Micro Labels** | *JetBrains Mono* | 9px–10px | 600 (UPPERCASE) | Badges de riesgo, categorías, indicadores de estado |

---

## 4. Matriz de Estados Obligatorios (*State Completeness*)

Cada vista o componente interactivo debe cubrir los siguientes 5 estados:

1. **Estado Normal (*Default*):** Datos poblados con orden cronológico y por criticidad de riesgo.
2. **Estado Vacío (*Empty State*):**
   * Cuando un filtro o búsqueda da 0 resultados: Mensaje claro *"No se encontraron expedientes coincidentes"*, con botón para limpiar filtros (`Restablecer búsqueda`).
   * Cuando no hay gacetas procesadas: Contenedor con icono sobrio y zona de arrastre para cargar el `.xls` o `.pdf` de INDECOPI.
3. **Estado de Carga (*Loading State*):**
   * Barras de progreso discretas de 2px o micro-skeletons pulsantes en las filas; nunca spinners gigantescos que bloquean la pantalla.
   * Telemetría activa: tiempo transcurrido y marcas analizadas por segundo.
4. **Estado de Error / Degradado (*Error State*):**
   * Indicador sutil de advertencia en la barra de telemetría si la conexión con FastAPI o Spring Boot falla, permitiendo trabajar con datos cacheados.
   * Mensajes de error contextuales con código de respuesta y botón de reintento en un clic.
5. **Estado de Éxito / Feedback Inmediato (*Affordance*):**
   * Toda acción (copiar escrito de oposición, descartar alerta, iniciar cotejo) produce confirmación visual en menos de 100 ms (toast sutil o cambio de micro-icono).
   * Cero uso de `window.alert()` o ventanas emergentes nativas del navegador.

---

## 5. Criterios de Adaptabilidad Móvil (*Responsive < 640px*)

1. **Transformación de Tabla:**
   * La tabla de 7 columnas se transforma en un listado de **tarjetas de expediente compactas**.
   * Cada tarjeta destaca: Nombre de la marca opositora vs solicitada, badge de riesgo, clase Niza y botón desplegable de acciones.
2. **Buscador y Filtros:**
   * La barra de filtros por riesgo se vuelve scrollable horizontalmente con soporte táctil.
3. **Modales de Oposición y Dictamen XAI:**
   * Se adaptan a pantalla completa con botón de cierre fijo y botones de acción anclados en la base (*sticky bottom bar*).
