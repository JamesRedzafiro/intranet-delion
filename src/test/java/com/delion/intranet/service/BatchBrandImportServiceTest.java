package com.delion.intranet.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.delion.intranet.model.MarcaCliente;
import com.delion.intranet.repository.MarcaClienteRepository;

@ExtendWith(MockitoExtension.class)
class BatchBrandImportServiceTest {

    @Mock
    private MarcaClienteRepository marcaClienteRepository;

    private BatchBrandImportService batchService;

    @BeforeEach
    void setUp() {
        batchService = new BatchBrandImportService(marcaClienteRepository);
    }

    @Test
    void debeImportarLoteCsvConMultiplesMarcasYClasesNiza() throws Exception {
        when(marcaClienteRepository.findByNombreIgnoreCaseAndClaseAndTitularIgnoreCase(anyString(), anyString(), anyString()))
                .thenReturn(Optional.empty());
        when(marcaClienteRepository.save(any(MarcaCliente.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        String csv = """
                MARCA,EMPRESA,RUC,CLASE,EXPEDIENTE,FECHA_REGISTRO,EMAIL
                GLORIA,Leche Gloria S.A.,20100190797,"29, 30",542198,2018-05-10,legal@gloria.com.pe
                BONLE,Leche Gloria S.A.,20100190797,29,612480,2020-03-15,legal@gloria.com.pe
                """;

        Map<String, Object> res = batchService.importarArchivoLote(
                "cartera_gloria.csv",
                csv.getBytes(StandardCharsets.UTF_8),
                null, null, null
        );

        assertEquals(3, res.get("insertadas"));
        @SuppressWarnings("unchecked")
        List<MarcaCliente> marcas = (List<MarcaCliente>) res.get("marcas");
        assertEquals(3, marcas.size());
        assertEquals("GLORIA", marcas.get(0).getNombre());
        assertEquals("29", marcas.get(0).getClase());
        assertEquals(LocalDate.of(2018, 5, 10), marcas.get(0).getFechaRegistro());
        assertEquals(LocalDate.of(2028, 5, 10), marcas.get(0).getFechaVencimiento());
        assertEquals("30", marcas.get(1).getClase());
    }

    @Test
    void debeImportarLoteJsonJerarquicoPorEmpresa() throws Exception {
        when(marcaClienteRepository.findByNombreIgnoreCaseAndClaseAndTitularIgnoreCase(anyString(), anyString(), anyString()))
                .thenReturn(Optional.empty());
        when(marcaClienteRepository.save(any(MarcaCliente.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        String json = """
                {
                  "empresa": "Alicorp S.A.A.",
                  "ruc": "20100055237",
                  "email": "marcas@alicorp.com.pe",
                  "marcas": [
                    { "nombre": "ALACENA", "clase": "29", "fechaRegistro": "2019-06-01" },
                    { "nombre": "DON VITTORIO", "clase": "30", "fechaRegistro": "2021-01-20" },
                    { "nombre": "BOLIVAR", "clase": "03", "fechaRegistro": "2017-11-15" }
                  ]
                }
                """;

        Map<String, Object> res = batchService.importarArchivoLote(
                "alicorp.json",
                json.getBytes(StandardCharsets.UTF_8),
                null, null, null
        );

        assertEquals(3, res.get("insertadas"));
        @SuppressWarnings("unchecked")
        List<MarcaCliente> marcas = (List<MarcaCliente>) res.get("marcas");
        assertEquals("Alicorp S.A.A.", marcas.get(0).getTitular());
        assertEquals("20100055237", marcas.get(0).getRucEmpresa());
        assertEquals(LocalDate.of(2029, 6, 1), marcas.get(0).getFechaVencimiento());
    }

    @Test
    void debeImportarLoteXmlMultiMarca() throws Exception {
        when(marcaClienteRepository.findByNombreIgnoreCaseAndClaseAndTitularIgnoreCase(anyString(), anyString(), anyString()))
                .thenReturn(Optional.empty());
        when(marcaClienteRepository.save(any(MarcaCliente.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        String xml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <cartera>
                  <empresa nombre="Laboratorios Vitalis S.A." ruc="20514892104">
                    <marca>
                      <nombre>VITALIS</nombre>
                      <clase>05</clase>
                      <fechaRegistro>2018-03-20</fechaRegistro>
                    </marca>
                    <marca>
                      <nombre>DERMAVITAL</nombre>
                      <clase>03</clase>
                      <fechaRegistro>2017-01-15</fechaRegistro>
                    </marca>
                  </empresa>
                </cartera>
                """;

        Map<String, Object> res = batchService.importarArchivoLote(
                "vitalis.xml",
                xml.getBytes(StandardCharsets.UTF_8),
                null, null, null
        );

        assertEquals(2, res.get("insertadas"));
        @SuppressWarnings("unchecked")
        List<MarcaCliente> marcas = (List<MarcaCliente>) res.get("marcas");
        assertEquals("Laboratorios Vitalis S.A.", marcas.get(0).getTitular());
        assertEquals("05", marcas.get(0).getClase());
        assertEquals("03", marcas.get(1).getClase());
    }

    @Test
    void debeImportarLoteExcelXlsx() throws Exception {
        when(marcaClienteRepository.findByNombreIgnoreCaseAndClaseAndTitularIgnoreCase(anyString(), anyString(), anyString()))
                .thenReturn(Optional.empty());
        when(marcaClienteRepository.save(any(MarcaCliente.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        byte[] xlsxBytes;
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Cartera");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("DENOMINACION");
            header.createCell(1).setCellValue("TITULAR");
            header.createCell(2).setCellValue("CLASE NIZA");
            header.createCell(3).setCellValue("FECHA REGISTRO");

            Row r1 = sheet.createRow(1);
            r1.createCell(0).setCellValue("INKAFARMA");
            r1.createCell(1).setCellValue("Eckerd Perú S.A.");
            r1.createCell(2).setCellValue("35");
            r1.createCell(3).setCellValue("2019-04-18");

            Row r2 = sheet.createRow(2);
            r2.createCell(0).setCellValue("MIFARMA");
            r2.createCell(1).setCellValue("Eckerd Perú S.A.");
            r2.createCell(2).setCellValue("35");
            r2.createCell(3).setCellValue("2018-11-05");

            wb.write(bos);
            xlsxBytes = bos.toByteArray();
        }

        Map<String, Object> res = batchService.importarArchivoLote("eckerd.xlsx", xlsxBytes, null, null, null);
        assertNotNull(res);
        assertEquals(2, res.get("insertadas"));
    }
}
