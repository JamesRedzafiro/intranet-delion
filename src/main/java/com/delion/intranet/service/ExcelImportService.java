package com.delion.intranet.service;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.delion.intranet.client.AiSurveillanceClient;
import com.delion.intranet.dto.AiPredictionResponseDTO;
import com.delion.intranet.dto.MarcaDTO;
import com.delion.intranet.model.AlertaOposicion;
import com.delion.intranet.model.Marca;
import com.delion.intranet.model.MarcaCliente;
import com.delion.intranet.repository.AlertaOposicionRepository;
import com.delion.intranet.repository.MarcaClienteRepository;
import com.delion.intranet.repository.MarcaRepository;

@Service
public class ExcelImportService {

    private static final Logger log = LoggerFactory.getLogger(ExcelImportService.class);

    @Autowired
    private MarcaRepository marcaRepository;

    @Autowired(required = false)
    private AiSurveillanceClient aiSurveillanceClient;

    @Autowired
    private MarcaClienteRepository marcaClienteRepository;

    @Autowired
    private AlertaOposicionRepository alertaOposicionRepository;

    /**
     * Procesa un archivo Excel (.xls o .xlsx) de la Gaceta de INDECOPI
     * y retorna la lista de DTOs normalizados.
     */
    public List<MarcaDTO> procesarExcelGaceta(File archivoExcel) throws Exception {
        List<MarcaDTO> marcasExtraidas = new ArrayList<>();

        try (InputStream is = new FileInputStream(archivoExcel);
             Workbook workbook = archivoExcel.getName().toLowerCase().endsWith(".xlsx") 
                     ? new XSSFWorkbook(is) 
                     : new HSSFWorkbook(is)) {

            Sheet sheet = workbook.getSheetAt(0);
            Iterator<Row> rowIterator = sheet.iterator();

            if (!rowIterator.hasNext()) {
                log.warn("El archivo Excel {} está vacío.", archivoExcel.getName());
                return marcasExtraidas;
            }

            // Fila 0: Encabezados
            Row headerRow = rowIterator.next();
            int colExpediente = -1, colNombre = -1, colTitular = -1, colClase = -1, colFecha = -1;

            for (Cell cell : headerRow) {
                String val = getCellValueAsString(cell).toUpperCase().trim();
                if (val.contains("EXPEDIENTE") || val.contains("EXP")) colExpediente = cell.getColumnIndex();
                else if (val.contains("DENOMINACI") || val.contains("SIGNO") || val.contains("MARCA") || val.contains("NOMBRE")) colNombre = cell.getColumnIndex();
                else if (val.contains("SOLICITANTE") || val.contains("TITULAR")) colTitular = cell.getColumnIndex();
                else if (val.contains("CLASE") || val.contains("NIZA")) colClase = cell.getColumnIndex();
                else if (val.contains("FECHA") || val.contains("PUBLICAC")) colFecha = cell.getColumnIndex();
            }

            if (colNombre == -1 && headerRow.getPhysicalNumberOfCells() >= 4) {
                colExpediente = 0;
                colNombre = 1;
                colClase = 2;
                colTitular = 3;
            }

            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");

            while (rowIterator.hasNext()) {
                Row row = rowIterator.next();
                if (row == null) continue;

                String expediente = colExpediente != -1 ? getCellValueAsString(row.getCell(colExpediente)) : "";
                String nombre = colNombre != -1 ? getCellValueAsString(row.getCell(colNombre)) : "";
                String titular = colTitular != -1 ? getCellValueAsString(row.getCell(colTitular)) : "";
                String clase = colClase != -1 ? getCellValueAsString(row.getCell(colClase)) : "";
                String fecha = colFecha != -1 ? getCellValueAsString(row.getCell(colFecha)) : "";

                if (nombre.isBlank() && expediente.isBlank()) {
                    continue;
                }

                String claseLimpia = clase.replaceAll("[^0-9]", "");
                if (claseLimpia.length() == 1) claseLimpia = "0" + claseLimpia;

                MarcaDTO dto = MarcaDTO.builder()
                        .expediente(expediente.trim())
                        .nombre(nombre.trim().toUpperCase())
                        .titular(titular.trim().toUpperCase())
                        .clase(claseLimpia)
                        .fecha(fecha.trim())
                        .build();

                marcasExtraidas.add(dto);

                try {
                    Marca entidad = new Marca();
                    entidad.setExpediente(dto.getExpediente());
                    entidad.setNombre(dto.getNombre());
                    entidad.setTitular(dto.getTitular());
                    entidad.setClase(dto.getClase());
                    
                    if (!dto.getFecha().isBlank()) {
                        try {
                            entidad.setFecha(LocalDate.parse(dto.getFecha(), formatter));
                        } catch (Exception ignored) {
                            entidad.setFecha(LocalDate.now());
                        }
                    } else {
                        entidad.setFecha(LocalDate.now());
                    }
                    marcaRepository.save(entidad);
                } catch (Exception e) {
                    log.error("Error al persistir marca {}: {}", dto.getNombre(), e.getMessage());
                }
            }
        }

        log.info("Se procesaron e importaron {} marcas desde {}", marcasExtraidas.size(), archivoExcel.getName());

        // Vigilancia inteligente automatizada contra marcas de clientes del estudio
        ejecutarVigilanciaCarteraClientes(marcasExtraidas);

        return marcasExtraidas;
    }

    /**
     * Ejecuta el cotejo predictivo con el microservicio de IA para todas las marcas
     * recién importadas contra la cartera activa de clientes del estudio Delion.
     */
    public int ejecutarVigilanciaCarteraClientes(List<MarcaDTO> nuevasMarcas) {
        if (aiSurveillanceClient == null || nuevasMarcas == null || nuevasMarcas.isEmpty()) {
            return 0;
        }

        List<MarcaCliente> clientesActivos = marcaClienteRepository.findByActivoTrue();
        if (clientesActivos.isEmpty()) {
            log.info("No hay marcas de clientes activas para cotejar en vigilancia.");
            return 0;
        }

        int alertasGeneradas = 0;
        for (MarcaDTO nueva : nuevasMarcas) {
            try {
                List<AiPredictionResponseDTO> predicciones = aiSurveillanceClient.predecirContraCarteraClientes(
                        nueva.getNombre(), nueva.getClase(), clientesActivos
                );

                for (AiPredictionResponseDTO pred : predicciones) {
                    if (pred.getConfusionProbability() != null && pred.getConfusionProbability() >= 60.0) {
                        MarcaCliente mc = clientesActivos.stream()
                                .filter(c -> c.getNombre().equalsIgnoreCase(pred.getBrandProtected()))
                                .findFirst().orElse(null);

                        AlertaOposicion alerta = AlertaOposicion.builder()
                                .marcaSolicitada(nueva.getNombre())
                                .claseSolicitada(nueva.getClase())
                                .expedienteSolicitado(nueva.getExpediente())
                                .titularSolicitado(nueva.getTitular())
                                .marcaCliente(mc)
                                .probabilidadConfusion(pred.getConfusionProbability())
                                .veredictoProyectado(pred.getPredictedVerdict())
                                .recomendacionLegal(pred.getLegalRecommendation())
                                .informeXai(pred.getXaiReport())
                                .fechaAlerta(LocalDate.now())
                                .fechaLimiteOposicion(LocalDate.now().plusDays(30))
                                .estado("PENDIENTE")
                                .build();

                        alertaOposicionRepository.save(alerta);
                        alertasGeneradas++;
                        log.warn("⚠️ ALERTA DE VIGILANCIA: '{}' amenaza a '{}' (Probabilidad confusión: {}%)",
                                nueva.getNombre(), pred.getBrandProtected(), pred.getConfusionProbability());
                    }
                }
            } catch (Exception e) {
                log.warn("Aviso durante cotejo de vigilancia para '{}': {}", nueva.getNombre(), e.getMessage());
            }
        }

        log.info("Vigilancia completada: Se generaron {} alertas de oposición preventiva.", alertasGeneradas);
        return alertasGeneradas;
    }

    private String getCellValueAsString(Cell cell) {
        if (cell == null) return "";
        if (cell.getCellType() == CellType.STRING) {
            return cell.getStringCellValue().trim();
        } else if (cell.getCellType() == CellType.NUMERIC) {
            return String.valueOf((long) cell.getNumericCellValue());
        } else if (cell.getCellType() == CellType.BOOLEAN) {
            return String.valueOf(cell.getBooleanCellValue());
        }
        return "";
    }
}