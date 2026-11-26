package com.delion.intranet.service;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import com.delion.intranet.model.MarcaCliente;
import com.delion.intranet.repository.MarcaClienteRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Servicio para la importación masiva en lotes (Excel, CSV, JSON, XML) de carteras
 * de marcas denominativas protegidas por empresa (Relación 1 Empresa : N Marcas).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BatchBrandImportService {

    private final MarcaClienteRepository marcaClienteRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final List<DateTimeFormatter> DATE_FORMATTERS = List.of(
            DateTimeFormatter.ofPattern("yyyy-MM-dd"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy"),
            DateTimeFormatter.ofPattern("dd-MM-yyyy"),
            DateTimeFormatter.ofPattern("yyyy/MM/dd")
    );

    /**
     * Procesa e importa un lote de marcas desde bytes de un archivo (.xlsx, .xls, .csv, .json, .xml).
     */
    @Transactional
    public Map<String, Object> importarArchivoLote(
            String nombreArchivo,
            byte[] contenido,
            String empresaPorDefecto,
            String rucPorDefecto,
            String emailPorDefecto) throws Exception {

        String lowerName = nombreArchivo != null ? nombreArchivo.toLowerCase().trim() : "lote.csv";
        List<MarcaCliente> candidatos;
        String origenCarga;

        if (lowerName.endsWith(".xlsx") || lowerName.endsWith(".xls")) {
            origenCarga = "LOTE_EXCEL";
            candidatos = parsearExcel(contenido, lowerName.endsWith(".xlsx"), empresaPorDefecto, rucPorDefecto, emailPorDefecto, origenCarga);
        } else if (lowerName.endsWith(".json")) {
            origenCarga = "LOTE_JSON";
            candidatos = parsearJson(contenido, empresaPorDefecto, rucPorDefecto, emailPorDefecto, origenCarga);
        } else if (lowerName.endsWith(".xml")) {
            origenCarga = "LOTE_XML";
            candidatos = parsearXml(contenido, empresaPorDefecto, rucPorDefecto, emailPorDefecto, origenCarga);
        } else {
            origenCarga = "LOTE_CSV";
            candidatos = parsearCsv(contenido, empresaPorDefecto, rucPorDefecto, emailPorDefecto, origenCarga);
        }

        int insertadas = 0;
        int actualizadas = 0;
        int omitidas = 0;
        List<MarcaCliente> procesadas = new ArrayList<>();

        for (MarcaCliente candidato : candidatos) {
            if (candidato.getNombre() == null || candidato.getNombre().isBlank()) {
                omitidas++;
                continue;
            }
            if (candidato.getTitular() == null || candidato.getTitular().isBlank()) {
                candidato.setTitular(empresaPorDefecto != null && !empresaPorDefecto.isBlank()
                        ? empresaPorDefecto.trim()
                        : "Empresa Titular Directa");
            }
            if (candidato.getClase() == null || candidato.getClase().isBlank()) {
                candidato.setClase("35");
            }

            Optional<MarcaCliente> existenteOpt = marcaClienteRepository
                    .findByNombreIgnoreCaseAndClaseAndTitularIgnoreCase(
                            candidato.getNombre(),
                            candidato.getClase(),
                            candidato.getTitular()
                    );

            if (existenteOpt.isPresent()) {
                MarcaCliente existente = existenteOpt.get();
                if (candidato.getExpediente() != null && !candidato.getExpediente().isBlank()) {
                    existente.setExpediente(candidato.getExpediente());
                }
                if (candidato.getCertificado() != null && !candidato.getCertificado().isBlank()) {
                    existente.setCertificado(candidato.getCertificado());
                }
                if (candidato.getFechaRegistro() != null) {
                    existente.setFechaRegistro(candidato.getFechaRegistro());
                }
                if (candidato.getFechaVencimiento() != null) {
                    existente.setFechaVencimiento(candidato.getFechaVencimiento());
                }
                if (candidato.getEmailContacto() != null && !candidato.getEmailContacto().isBlank()) {
                    existente.setEmailContacto(candidato.getEmailContacto());
                }
                if (candidato.getRucEmpresa() != null && !candidato.getRucEmpresa().isBlank()) {
                    existente.setRucEmpresa(candidato.getRucEmpresa());
                }
                existente.setActivo(true);
                procesadas.add(marcaClienteRepository.save(existente));
                actualizadas++;
            } else {
                procesadas.add(marcaClienteRepository.save(candidato));
                insertadas++;
            }
        }

        Map<String, Object> resultado = new HashMap<>();
        resultado.put("archivo", nombreArchivo);
        resultado.put("origenCarga", origenCarga);
        resultado.put("totalLeidas", candidatos.size());
        resultado.put("insertadas", insertadas);
        resultado.put("actualizadas", actualizadas);
        resultado.put("omitidas", omitidas);
        resultado.put("marcas", procesadas);

        log.info("Lote '{}' procesado ({}): {} insertadas, {} actualizadas, {} omitidas.",
                nombreArchivo, origenCarga, insertadas, actualizadas, omitidas);
        return resultado;
    }

    /**
     * 1. Parser Excel (.xlsx / .xls)
     */
    public List<MarcaCliente> parsearExcel(
            byte[] contenido,
            boolean isXlsx,
            String empresaDefault,
            String rucDefault,
            String emailDefault,
            String origen) throws Exception {

        List<MarcaCliente> resultado = new ArrayList<>();
        try (InputStream is = new ByteArrayInputStream(contenido);
             Workbook workbook = isXlsx ? new XSSFWorkbook(is) : new HSSFWorkbook(is)) {

            Sheet sheet = workbook.getSheetAt(0);
            Iterator<Row> rowIt = sheet.iterator();
            if (!rowIt.hasNext()) return resultado;

            Row headerRow = rowIt.next();
            int colMarca = -1, colEmpresa = -1, colRuc = -1, colClase = -1;
            int colExp = -1, colCert = -1, colFechaReg = -1, colFechaVenc = -1, colEmail = -1;

            for (Cell cell : headerRow) {
                String h = obtenerValorCelda(cell).toUpperCase().trim();
                if (h.contains("MARCA") || h.contains("DENOMINACI") || h.contains("SIGNO") || h.equals("NOMBRE")) colMarca = cell.getColumnIndex();
                else if (h.contains("EMPRESA") || h.contains("TITULAR") || h.contains("RAZON") || h.contains("CLIENTE")) colEmpresa = cell.getColumnIndex();
                else if (h.contains("RUC") || h.contains("TAX") || h.contains("NIT")) colRuc = cell.getColumnIndex();
                else if (h.contains("CLASE") || h.contains("NIZA")) colClase = cell.getColumnIndex();
                else if (h.contains("EXPEDIENTE") || h.contains("EXP")) colExp = cell.getColumnIndex();
                else if (h.contains("CERTIFICADO") || h.contains("CERT") || h.contains("TITULO")) colCert = cell.getColumnIndex();
                else if (h.contains("VENCIMIENTO") || h.contains("RENOVAC") || h.contains("CADUC")) colFechaVenc = cell.getColumnIndex();
                else if (h.contains("FECHA") || h.contains("REGISTRO")) colFechaReg = cell.getColumnIndex();
                else if (h.contains("EMAIL") || h.contains("CORREO") || h.contains("CONTACTO")) colEmail = cell.getColumnIndex();
            }

            if (colMarca == -1) {
                colMarca = 0;
                colEmpresa = headerRow.getLastCellNum() > 1 ? 1 : -1;
                colClase = headerRow.getLastCellNum() > 2 ? 2 : -1;
            }

            while (rowIt.hasNext()) {
                Row row = rowIt.next();
                if (row == null) continue;

                String nombre = colMarca != -1 ? obtenerValorCelda(row.getCell(colMarca)) : "";
                if (nombre.isBlank()) continue;

                String titular = colEmpresa != -1 ? obtenerValorCelda(row.getCell(colEmpresa)) : empresaDefault;
                String ruc = colRuc != -1 ? obtenerValorCelda(row.getCell(colRuc)) : rucDefault;
                String clasesRaw = colClase != -1 ? obtenerValorCelda(row.getCell(colClase)) : "35";
                String exp = colExp != -1 ? obtenerValorCelda(row.getCell(colExp)) : "";
                String cert = colCert != -1 ? obtenerValorCelda(row.getCell(colCert)) : "";
                String fechaRegStr = colFechaReg != -1 ? obtenerValorCelda(row.getCell(colFechaReg)) : "";
                String fechaVencStr = colFechaVenc != -1 ? obtenerValorCelda(row.getCell(colFechaVenc)) : "";
                String email = colEmail != -1 ? obtenerValorCelda(row.getCell(colEmail)) : emailDefault;

                resultado.addAll(expandirPorClasesNiza(
                        nombre, titular, ruc, clasesRaw, exp, cert, fechaRegStr, fechaVencStr, email, origen
                ));
            }
        }
        return resultado;
    }

    /**
     * 2. Parser CSV (.csv con coma o punto y coma)
     */
    public List<MarcaCliente> parsearCsv(
            byte[] contenido,
            String empresaDefault,
            String rucDefault,
            String emailDefault,
            String origen) throws Exception {

        List<MarcaCliente> resultado = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new ByteArrayInputStream(contenido), StandardCharsets.UTF_8))) {

            String headerLine = reader.readLine();
            if (headerLine == null || headerLine.isBlank()) return resultado;

            // Limpiar BOM UTF-8 si existe
            headerLine = headerLine.replace("\uFEFF", "").trim();
            String delimiter = headerLine.contains(";") && !headerLine.contains(",") ? ";" : ",";
            if (headerLine.split(";").length > headerLine.split(",").length) {
                delimiter = ";";
            }

            String[] headers = partirLineaCsv(headerLine, delimiter);
            int colMarca = -1, colEmpresa = -1, colRuc = -1, colClase = -1;
            int colExp = -1, colCert = -1, colFechaReg = -1, colFechaVenc = -1, colEmail = -1;

            for (int i = 0; i < headers.length; i++) {
                String h = headers[i].toUpperCase().trim();
                if (h.contains("MARCA") || h.contains("DENOMINACI") || h.contains("SIGNO") || h.equals("NOMBRE")) colMarca = i;
                else if (h.contains("EMPRESA") || h.contains("TITULAR") || h.contains("RAZON") || h.contains("CLIENTE")) colEmpresa = i;
                else if (h.contains("RUC") || h.contains("TAX") || h.contains("NIT")) colRuc = i;
                else if (h.contains("CLASE") || h.contains("NIZA")) colClase = i;
                else if (h.contains("EXPEDIENTE") || h.contains("EXP")) colExp = i;
                else if (h.contains("CERTIFICADO") || h.contains("CERT") || h.contains("TITULO")) colCert = i;
                else if (h.contains("VENCIMIENTO") || h.contains("RENOVAC") || h.contains("CADUC")) colFechaVenc = i;
                else if (h.contains("FECHA") || h.contains("REGISTRO")) colFechaReg = i;
                else if (h.contains("EMAIL") || h.contains("CORREO") || h.contains("CONTACTO")) colEmail = i;
            }

            boolean primeraFilaEsDatos = false;
            if (colMarca == -1) {
                colMarca = 0;
                colEmpresa = headers.length > 1 ? 1 : -1;
                colClase = headers.length > 2 ? 2 : -1;
                primeraFilaEsDatos = true;
            }

            if (primeraFilaEsDatos) {
                procesarFilaCsv(headers, colMarca, colEmpresa, colRuc, colClase, colExp, colCert, colFechaReg, colFechaVenc, colEmail,
                        empresaDefault, rucDefault, emailDefault, origen, resultado);
            }

            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;
                String[] cols = partirLineaCsv(line, delimiter);
                procesarFilaCsv(cols, colMarca, colEmpresa, colRuc, colClase, colExp, colCert, colFechaReg, colFechaVenc, colEmail,
                        empresaDefault, rucDefault, emailDefault, origen, resultado);
            }
        }
        return resultado;
    }

    private void procesarFilaCsv(
            String[] cols,
            int colMarca, int colEmpresa, int colRuc, int colClase,
            int colExp, int colCert, int colFechaReg, int colFechaVenc, int colEmail,
            String empresaDefault, String rucDefault, String emailDefault, String origen,
            List<MarcaCliente> acumulador) {

        String nombre = obtenerCol(cols, colMarca);
        if (nombre.isBlank()) return;

        String titular = colEmpresa != -1 ? obtenerCol(cols, colEmpresa) : empresaDefault;
        String ruc = colRuc != -1 ? obtenerCol(cols, colRuc) : rucDefault;
        String clase = colClase != -1 ? obtenerCol(cols, colClase) : "35";
        String exp = colExp != -1 ? obtenerCol(cols, colExp) : "";
        String cert = colCert != -1 ? obtenerCol(cols, colCert) : "";
        String fechaReg = colFechaReg != -1 ? obtenerCol(cols, colFechaReg) : "";
        String fechaVenc = colFechaVenc != -1 ? obtenerCol(cols, colFechaVenc) : "";
        String email = colEmail != -1 ? obtenerCol(cols, colEmail) : emailDefault;

        acumulador.addAll(expandirPorClasesNiza(
                nombre, titular, ruc, clase, exp, cert, fechaReg, fechaVenc, email, origen
        ));
    }

    /**
     * 3. Parser JSON (.json plano o jerárquico por empresa)
     */
    public List<MarcaCliente> parsearJson(
            byte[] contenido,
            String empresaDefault,
            String rucDefault,
            String emailDefault,
            String origen) throws Exception {

        List<MarcaCliente> resultado = new ArrayList<>();
        JsonNode root = objectMapper.readTree(contenido);

        if (root.isArray()) {
            for (JsonNode node : root) {
                extraerNodoJson(node, empresaDefault, rucDefault, emailDefault, origen, resultado);
            }
        } else if (root.isObject()) {
            String empRoot = leerTextoJson(root, "empresa", "titular", "razonSocial", "company");
            String rucRoot = leerTextoJson(root, "ruc", "rucEmpresa", "taxId");
            String emailRoot = leerTextoJson(root, "email", "emailContacto", "correo");

            String empFinal = !empRoot.isBlank() ? empRoot : empresaDefault;
            String rucFinal = !rucRoot.isBlank() ? rucRoot : rucDefault;
            String emailFinal = !emailRoot.isBlank() ? emailRoot : emailDefault;

            if (root.has("marcas") && root.get("marcas").isArray()) {
                for (JsonNode mNode : root.get("marcas")) {
                    extraerNodoJson(mNode, empFinal, rucFinal, emailFinal, origen, resultado);
                }
            } else if (root.has("empresas") && root.get("empresas").isArray()) {
                for (JsonNode empNode : root.get("empresas")) {
                    extraerNodoJson(empNode, empFinal, rucFinal, emailFinal, origen, resultado);
                }
            } else {
                extraerNodoJson(root, empFinal, rucFinal, emailFinal, origen, resultado);
            }
        }
        return resultado;
    }

    private void extraerNodoJson(
            JsonNode node,
            String empresaDefault,
            String rucDefault,
            String emailDefault,
            String origen,
            List<MarcaCliente> acumulador) {

        String empNode = leerTextoJson(node, "titular", "empresa", "razonSocial", "company");
        String rucNode = leerTextoJson(node, "rucEmpresa", "ruc", "taxId");
        String emailNode = leerTextoJson(node, "emailContacto", "email", "correo");

        String titular = !empNode.isBlank() ? empNode : empresaDefault;
        String ruc = !rucNode.isBlank() ? rucNode : rucDefault;
        String email = !emailNode.isBlank() ? emailNode : emailDefault;

        // Soportar estructura donde un objeto empresa tiene un array "marcas": ["MARCA1", {"nombre": "MARCA2", ...}]
        if (node.has("marcas") && node.get("marcas").isArray()) {
            for (JsonNode sub : node.get("marcas")) {
                if (sub.isTextual()) {
                    acumulador.addAll(expandirPorClasesNiza(
                            sub.asText(), titular, ruc, "35", "", "", "", "", email, origen
                    ));
                } else {
                    extraerNodoJson(sub, titular, ruc, email, origen, acumulador);
                }
            }
            return;
        }

        String nombre = leerTextoJson(node, "nombre", "marca", "denominacion", "signo", "brand");
        if (nombre.isBlank()) return;

        String clase = leerTextoJson(node, "clase", "claseNiza", "clases", "class");
        String exp = leerTextoJson(node, "expediente", "nroExpediente");
        String cert = leerTextoJson(node, "certificado", "nroCertificado", "titulo");
        String fechaReg = leerTextoJson(node, "fechaRegistro", "fecha", "registrationDate");
        String fechaVenc = leerTextoJson(node, "fechaVencimiento", "vencimiento", "expirationDate");

        acumulador.addAll(expandirPorClasesNiza(
                nombre, titular, ruc, clase, exp, cert, fechaReg, fechaVenc, email, origen
        ));
    }

    /**
     * 4. Parser XML (.xml)
     */
    public List<MarcaCliente> parsearXml(
            byte[] contenido,
            String empresaDefault,
            String rucDefault,
            String emailDefault,
            String origen) throws Exception {

        List<MarcaCliente> resultado = new ArrayList<>();
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        DocumentBuilder builder = factory.newDocumentBuilder();

        try (InputStream is = new ByteArrayInputStream(contenido)) {
            Document doc = builder.parse(is);
            doc.getDocumentElement().normalize();

            NodeList marcaNodes = doc.getElementsByTagName("marca");
            if (marcaNodes.getLength() == 0) {
                marcaNodes = doc.getElementsByTagName("brand");
            }
            if (marcaNodes.getLength() == 0) {
                marcaNodes = doc.getElementsByTagName("item");
            }

            for (int i = 0; i < marcaNodes.getLength(); i++) {
                Node node = marcaNodes.item(i);
                if (node.getNodeType() != Node.ELEMENT_NODE) continue;
                Element el = (Element) node;

                // Revisar si el nodo padre es <empresa nombre="..." ruc="...">
                String parentEmpresa = empresaDefault;
                String parentRuc = rucDefault;
                String parentEmail = emailDefault;
                if (el.getParentNode() != null && el.getParentNode().getNodeType() == Node.ELEMENT_NODE) {
                    Element parent = (Element) el.getParentNode();
                    if (parent.hasAttribute("nombre") || parent.hasAttribute("titular")) {
                        parentEmpresa = !parent.getAttribute("nombre").isBlank()
                                ? parent.getAttribute("nombre")
                                : parent.getAttribute("titular");
                    }
                    if (parent.hasAttribute("ruc")) {
                        parentRuc = parent.getAttribute("ruc");
                    }
                }

                String nombre = leerTextoXml(el, "nombre", "denominacion", "marca", "signo");
                if (nombre.isBlank() && el.hasAttribute("nombre")) {
                    nombre = el.getAttribute("nombre");
                }
                if (nombre.isBlank()) continue;

                String titular = leerTextoXml(el, "titular", "empresa", "razonSocial");
                if (titular.isBlank()) titular = parentEmpresa;

                String ruc = leerTextoXml(el, "ruc", "rucEmpresa");
                if (ruc.isBlank()) ruc = parentRuc;

                String clase = leerTextoXml(el, "clase", "claseNiza", "clases");
                if (clase.isBlank() && el.hasAttribute("clase")) clase = el.getAttribute("clase");

                String exp = leerTextoXml(el, "expediente", "nroExpediente");
                String cert = leerTextoXml(el, "certificado", "titulo");
                String fechaReg = leerTextoXml(el, "fechaRegistro", "fecha");
                String fechaVenc = leerTextoXml(el, "fechaVencimiento", "vencimiento");
                String email = leerTextoXml(el, "email", "emailContacto", "correo");
                if (email.isBlank()) email = parentEmail;

                resultado.addAll(expandirPorClasesNiza(
                        nombre, titular, ruc, clase, exp, cert, fechaReg, fechaVenc, email, origen
                ));
            }
        }
        return resultado;
    }

    /**
     * Expande una marca en N registros si el usuario especificó varias Clases Niza (ej. "05, 35" o "05/29")
     * y calcula automáticamente la Fecha de Vencimiento Decenal (Fecha de Registro + 10 años).
     */
    private List<MarcaCliente> expandirPorClasesNiza(
            String nombreRaw,
            String titularRaw,
            String rucRaw,
            String clasesRaw,
            String expRaw,
            String certRaw,
            String fechaRegRaw,
            String fechaVencRaw,
            String emailRaw,
            String origenCarga) {

        List<MarcaCliente> lista = new ArrayList<>();
        String nombreLimpio = nombreRaw != null ? nombreRaw.trim().toUpperCase() : "";
        if (nombreLimpio.isBlank()) return lista;

        String titularLimpio = (titularRaw != null && !titularRaw.isBlank())
                ? titularRaw.trim()
                : "Empresa Titular Directa";

        LocalDate fechaReg = parsearFecha(fechaRegRaw);
        if (fechaReg == null) {
            fechaReg = LocalDate.now();
        }
        LocalDate fechaVenc = parsearFecha(fechaVencRaw);
        if (fechaVenc == null) {
            // Vigencia legal de registro marcario en INDECOPI (Decisión 486 CAN): 10 años
            fechaVenc = fechaReg.plusYears(10);
        }

        String[] partesClase = (clasesRaw != null && !clasesRaw.isBlank())
                ? clasesRaw.split("[,;/|]+")
                : new String[]{"35"};

        for (String c : partesClase) {
            String digitos = c.replaceAll("[^0-9]", "");
            if (digitos.isBlank()) digitos = "35";
            if (digitos.length() == 1) digitos = "0" + digitos;
            if (digitos.length() > 2) digitos = digitos.substring(0, 2);

            MarcaCliente mc = MarcaCliente.builder()
                    .nombre(nombreLimpio)
                    .titular(titularLimpio)
                    .rucEmpresa(rucRaw != null ? rucRaw.trim() : null)
                    .clase(digitos)
                    .expediente(expRaw != null && !expRaw.isBlank() ? expRaw.trim() : "EXP-" + Math.abs(nombreLimpio.hashCode() % 900000 + 100000))
                    .certificado(certRaw != null && !certRaw.isBlank() ? certRaw.trim() : "CERT-" + Math.abs((nombreLimpio + digitos).hashCode() % 900000 + 100000))
                    .fechaRegistro(fechaReg)
                    .fechaVencimiento(fechaVenc)
                    .emailContacto(emailRaw != null && !emailRaw.isBlank() ? emailRaw.trim() : "legal@empresa.pe")
                    .tipoSigno("DENOMINATIVA")
                    .origenCarga(origenCarga != null ? origenCarga : "MANUAL")
                    .activo(true)
                    .build();

            lista.add(mc);
        }

        return lista;
    }

    private LocalDate parsearFecha(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String clean = raw.trim();
        if (clean.length() > 10) clean = clean.substring(0, 10);
        for (DateTimeFormatter fmt : DATE_FORMATTERS) {
            try {
                return LocalDate.parse(clean, fmt);
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private String obtenerValorCelda(Cell cell) {
        if (cell == null) return "";
        if (cell.getCellType() == CellType.STRING) {
            return cell.getStringCellValue().trim();
        } else if (cell.getCellType() == CellType.NUMERIC) {
            if (DateUtil.isCellDateFormatted(cell)) {
                return cell.getLocalDateTimeCellValue().toLocalDate().toString();
            }
            return String.valueOf((long) cell.getNumericCellValue());
        } else if (cell.getCellType() == CellType.BOOLEAN) {
            return String.valueOf(cell.getBooleanCellValue());
        }
        return "";
    }

    private String[] partirLineaCsv(String line, String delimiter) {
        String regex = delimiter.equals(";")
                ? ";(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)"
                : ",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)";
        String[] parts = line.split(regex, -1);
        for (int i = 0; i < parts.length; i++) {
            parts[i] = parts[i].trim().replaceAll("^\"|\"$", "");
        }
        return parts;
    }

    private String obtenerCol(String[] cols, int idx) {
        if (idx < 0 || idx >= cols.length || cols[idx] == null) return "";
        return cols[idx].trim();
    }

    private String leerTextoJson(JsonNode node, String... keys) {
        if (node == null) return "";
        for (String k : keys) {
            if (node.has(k) && !node.get(k).isNull()) {
                return node.get(k).asText().trim();
            }
        }
        return "";
    }

    private String leerTextoXml(Element el, String... tags) {
        for (String tag : tags) {
            NodeList nl = el.getElementsByTagName(tag);
            if (nl.getLength() > 0 && nl.item(0).getTextContent() != null) {
                String val = nl.item(0).getTextContent().trim();
                if (!val.isBlank()) return val;
            }
        }
        return "";
    }
}
