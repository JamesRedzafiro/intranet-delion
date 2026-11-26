package com.delion.intranet.controller;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.delion.intranet.model.MarcaCliente;
import com.delion.intranet.repository.AlertaOposicionRepository;
import com.delion.intranet.repository.MarcaClienteRepository;
import com.delion.intranet.service.BatchBrandImportService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Controlador REST para la administración de Empresas y Cartera de Marcas Denominativas
 * en el SaaS de Vigilancia Marcaria (Soporte Multi-Empresa y Carga Masiva en Lotes).
 */
@Slf4j
@RestController
@RequestMapping("/api/cartera")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class CarteraMarcasController {

    private final MarcaClienteRepository marcaClienteRepository;
    private final AlertaOposicionRepository alertaOposicionRepository;
    private final BatchBrandImportService batchBrandImportService;

    /**
     * Lista todas las marcas protegidas, permitiendo filtrar por empresa titular o texto libre.
     */
    @GetMapping("/marcas")
    public ResponseEntity<List<MarcaCliente>> listarMarcas(
            @RequestParam(required = false) String empresa,
            @RequestParam(required = false) String q) {

        List<MarcaCliente> marcas;
        if (empresa != null && !empresa.isBlank() && !"TODAS".equalsIgnoreCase(empresa)) {
            marcas = marcaClienteRepository.findByTitularIgnoreCaseOrderByNombreAsc(empresa.trim());
        } else {
            marcas = marcaClienteRepository.findAllByOrderByTitularAscNombreAsc();
        }

        if (q != null && !q.isBlank()) {
            String query = q.trim().toLowerCase();
            marcas = marcas.stream()
                    .filter(m -> (m.getNombre() != null && m.getNombre().toLowerCase().contains(query))
                            || (m.getTitular() != null && m.getTitular().toLowerCase().contains(query))
                            || (m.getClase() != null && m.getClase().toLowerCase().contains(query))
                            || (m.getExpediente() != null && m.getExpediente().toLowerCase().contains(query))
                            || (m.getRucEmpresa() != null && m.getRucEmpresa().toLowerCase().contains(query)))
                    .toList();
        }

        return ResponseEntity.ok(marcas);
    }

    /**
     * Retorna el listado agrupado de empresas protegidas y el resumen de sus marcas denominativas (1:N).
     */
    @GetMapping("/empresas")
    public ResponseEntity<List<Map<String, Object>>> listarEmpresas() {
        List<MarcaCliente> todas = marcaClienteRepository.findAllByOrderByTitularAscNombreAsc();
        Map<String, List<MarcaCliente>> porEmpresa = todas.stream()
                .collect(Collectors.groupingBy(
                        m -> m.getTitular() != null ? m.getTitular() : "Sin Titular",
                        LinkedHashMap::new,
                        Collectors.toList()
                ));

        LocalDate limiteRenovacion = LocalDate.now().plusMonths(12);
        List<Map<String, Object>> respuesta = new ArrayList<>();

        for (Map.Entry<String, List<MarcaCliente>> entry : porEmpresa.entrySet()) {
            List<MarcaCliente> lista = entry.getValue();
            MarcaCliente ref = lista.get(0);

            Set<String> clases = lista.stream()
                    .map(MarcaCliente::getClase)
                    .filter(c -> c != null && !c.isBlank())
                    .collect(Collectors.toCollection(TreeSet::new));

            long porRenovar = lista.stream()
                    .filter(m -> {
                        LocalDate venc = m.getFechaVencimiento() != null
                                ? m.getFechaVencimiento()
                                : (m.getFechaRegistro() != null ? m.getFechaRegistro().plusYears(10) : null);
                        return venc != null && !venc.isAfter(limiteRenovacion);
                    })
                    .count();

            Map<String, Object> emp = new HashMap<>();
            emp.put("titular", entry.getKey());
            emp.put("rucEmpresa", ref.getRucEmpresa() != null ? ref.getRucEmpresa() : "20100000001");
            emp.put("emailContacto", ref.getEmailContacto() != null ? ref.getEmailContacto() : "legal@empresa.pe");
            emp.put("totalMarcas", lista.size());
            emp.put("clasesNiza", clases);
            emp.put("marcasPorRenovar", porRenovar);
            emp.put("marcasDenominativas", lista.stream().map(MarcaCliente::getNombre).distinct().toList());
            respuesta.add(emp);
        }

        return ResponseEntity.ok(respuesta);
    }

    /**
     * Calcula KPIs estratégicos basados en las Clases Niza y Fechas de Registro/Vencimiento.
     */
    @GetMapping("/kpis")
    public ResponseEntity<Map<String, Object>> obtenerKpisCartera(
            @RequestParam(required = false) String empresa) {

        List<MarcaCliente> marcas = (empresa != null && !empresa.isBlank() && !"TODAS".equalsIgnoreCase(empresa))
                ? marcaClienteRepository.findByTitularIgnoreCaseOrderByNombreAsc(empresa.trim())
                : marcaClienteRepository.findAll();

        long totalMarcas = marcas.size();
        long totalEmpresas = marcas.stream()
                .map(m -> m.getTitular() != null ? m.getTitular().toUpperCase().trim() : "EMPRESA")
                .distinct()
                .count();

        Map<String, Long> conteoPorClase = marcas.stream()
                .filter(m -> m.getClase() != null && !m.getClase().isBlank())
                .collect(Collectors.groupingBy(MarcaCliente::getClase, Collectors.counting()));

        LocalDate hoy = LocalDate.now();
        LocalDate proximoAnio = hoy.plusMonths(12);

        long proximasAVencer = 0;
        long vencidas = 0;
        double sumaAniosAntiguedad = 0;
        int conFecha = 0;

        for (MarcaCliente m : marcas) {
            LocalDate reg = m.getFechaRegistro();
            LocalDate venc = m.getFechaVencimiento() != null
                    ? m.getFechaVencimiento()
                    : (reg != null ? reg.plusYears(10) : null);

            if (reg != null) {
                double anios = Math.max(0, ChronoUnit.DAYS.between(reg, hoy) / 365.25);
                sumaAniosAntiguedad += anios;
                conFecha++;
            }
            if (venc != null) {
                if (venc.isBefore(hoy)) {
                    vencidas++;
                } else if (!venc.isAfter(proximoAnio)) {
                    proximasAVencer++;
                }
            }
        }

        double antiguedadPromedio = conFecha > 0 ? Math.round((sumaAniosAntiguedad / conFecha) * 10.0) / 10.0 : 0.0;

        Map<String, Object> kpis = new HashMap<>();
        kpis.put("totalMarcas", totalMarcas);
        kpis.put("totalEmpresas", totalEmpresas);
        kpis.put("clasesCubiertas", conteoPorClase.size());
        kpis.put("distribucionClases", conteoPorClase);
        kpis.put("marcasProximasAVencer12m", proximasAVencer);
        kpis.put("marcasVencidas", vencidas);
        kpis.put("antiguedadPromedioAnios", antiguedadPromedio);

        return ResponseEntity.ok(kpis);
    }

    /**
     * Alta de una o múltiples marcas denominativas para una empresa.
     * Si el campo 'nombre' incluye varias marcas separadas por coma o salto de línea, las registra todas.
     */
    @PostMapping("/marcas")
    @Transactional
    public ResponseEntity<List<MarcaCliente>> registrarMarcas(@RequestBody Map<String, String> payload) {
        String nombresRaw = payload.getOrDefault("nombre", "");
        String titular = payload.getOrDefault("titular", "Empresa Titular Directa").trim();
        String rucEmpresa = payload.getOrDefault("rucEmpresa", "").trim();
        String clasesRaw = payload.getOrDefault("clase", "35").trim();
        String expediente = payload.getOrDefault("expediente", "").trim();
        String certificado = payload.getOrDefault("certificado", "").trim();
        String emailContacto = payload.getOrDefault("emailContacto", "legal@empresa.pe").trim();
        String fechaRegStr = payload.getOrDefault("fechaRegistro", "");
        String fechaVencStr = payload.getOrDefault("fechaVencimiento", "");

        if (nombresRaw.isBlank()) {
            return ResponseEntity.badRequest().build();
        }

        LocalDate fechaReg = LocalDate.now();
        if (!fechaRegStr.isBlank()) {
            try {
                fechaReg = LocalDate.parse(fechaRegStr.trim());
            } catch (Exception ignored) {
            }
        }

        LocalDate fechaVenc = fechaReg.plusYears(10);
        if (!fechaVencStr.isBlank()) {
            try {
                fechaVenc = LocalDate.parse(fechaVencStr.trim());
            } catch (Exception ignored) {
            }
        }

        String[] denominaciones = nombresRaw.split("[,;\\r\\n]+");
        String[] clases = clasesRaw.split("[,;/|]+");
        List<MarcaCliente> guardadas = new ArrayList<>();

        for (String denom : denominaciones) {
            String nombreLimpio = denom.trim().toUpperCase();
            if (nombreLimpio.isBlank()) continue;

            for (String cl : clases) {
                String claseLimpia = cl.replaceAll("[^0-9]", "");
                if (claseLimpia.isBlank()) claseLimpia = "35";
                if (claseLimpia.length() == 1) claseLimpia = "0" + claseLimpia;
                if (claseLimpia.length() > 2) claseLimpia = claseLimpia.substring(0, 2);

                Optional<MarcaCliente> existente = marcaClienteRepository
                        .findByNombreIgnoreCaseAndClaseAndTitularIgnoreCase(nombreLimpio, claseLimpia, titular);

                if (existente.isPresent()) {
                    MarcaCliente mc = existente.get();
                    mc.setActivo(true);
                    mc.setFechaRegistro(fechaReg);
                    mc.setFechaVencimiento(fechaVenc);
                    if (!rucEmpresa.isBlank()) mc.setRucEmpresa(rucEmpresa);
                    if (!emailContacto.isBlank()) mc.setEmailContacto(emailContacto);
                    if (!expediente.isBlank()) mc.setExpediente(expediente);
                    if (!certificado.isBlank()) mc.setCertificado(certificado);
                    guardadas.add(marcaClienteRepository.save(mc));
                } else {
                    MarcaCliente nueva = MarcaCliente.builder()
                            .nombre(nombreLimpio)
                            .titular(titular)
                            .rucEmpresa(rucEmpresa.isBlank() ? null : rucEmpresa)
                            .clase(claseLimpia)
                            .expediente(expediente.isBlank() ? "EXP-" + Math.abs(nombreLimpio.hashCode() % 900000 + 100000) : expediente)
                            .certificado(certificado.isBlank() ? "CERT-" + Math.abs((nombreLimpio + claseLimpia).hashCode() % 900000 + 100000) : certificado)
                            .fechaRegistro(fechaReg)
                            .fechaVencimiento(fechaVenc)
                            .emailContacto(emailContacto)
                            .tipoSigno("DENOMINATIVA")
                            .origenCarga("MANUAL")
                            .activo(true)
                            .build();
                    guardadas.add(marcaClienteRepository.save(nueva));
                }
            }
        }

        log.info("Registradas {} marcas denominativas para la empresa '{}'", guardadas.size(), titular);
        return ResponseEntity.ok(guardadas);
    }

    /**
     * Endpoint de importación masiva en lote soportando archivos Excel (.xlsx/.xls), CSV, JSON y XML.
     */
    @PostMapping("/importar-lote")
    public ResponseEntity<Map<String, Object>> importarLoteArchivo(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "empresaPorDefecto", required = false) String empresaPorDefecto,
            @RequestParam(value = "rucPorDefecto", required = false) String rucPorDefecto,
            @RequestParam(value = "emailPorDefecto", required = false) String emailPorDefecto) {

        try {
            Map<String, Object> resultado = batchBrandImportService.importarArchivoLote(
                    file.getOriginalFilename(),
                    file.getBytes(),
                    empresaPorDefecto,
                    rucPorDefecto,
                    emailPorDefecto
            );
            return ResponseEntity.ok(resultado);
        } catch (Exception e) {
            log.error("Error al procesar lote de marcas {}: {}", file.getOriginalFilename(), e.getMessage());
            Map<String, Object> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }

    /**
     * Elimina una marca protegida individual de una empresa.
     */
    @DeleteMapping("/marcas/{id}")
    @Transactional
    public ResponseEntity<Map<String, Object>> eliminarMarca(@PathVariable Long id) {
        return marcaClienteRepository.findById(id).map(m -> {
            alertaOposicionRepository.deleteByMarcaClienteId(id);
            marcaClienteRepository.deleteById(id);
            Map<String, Object> res = new HashMap<>();
            res.put("eliminada", id);
            res.put("nombre", m.getNombre());
            res.put("titular", m.getTitular());
            return ResponseEntity.ok(res);
        }).orElse(ResponseEntity.notFound().build());
    }

    /**
     * Elimina un lote de marcas seleccionadas por el administrador.
     */
    @PostMapping("/marcas/eliminar-lote")
    @Transactional
    public ResponseEntity<Map<String, Object>> eliminarMarcasEnLote(@RequestBody List<Long> ids) {
        int eliminadas = 0;
        if (ids != null) {
            for (Long id : ids) {
                if (id != null && marcaClienteRepository.existsById(id)) {
                    alertaOposicionRepository.deleteByMarcaClienteId(id);
                    marcaClienteRepository.deleteById(id);
                    eliminadas++;
                }
            }
        }
        Map<String, Object> res = new HashMap<>();
        res.put("eliminadas", eliminadas);
        return ResponseEntity.ok(res);
    }

    /**
     * Elimina todas las marcas asociadas a una empresa titular.
     */
    @DeleteMapping("/empresas")
    @Transactional
    public ResponseEntity<Map<String, Object>> eliminarEmpresaCompleta(@RequestParam String titular) {
        List<MarcaCliente> marcas = marcaClienteRepository.findByTitularIgnoreCaseOrderByNombreAsc(titular);
        for (MarcaCliente m : marcas) {
            alertaOposicionRepository.deleteByMarcaClienteId(m.getId());
        }
        marcaClienteRepository.deleteAll(marcas);

        Map<String, Object> res = new HashMap<>();
        res.put("empresaEliminada", titular);
        res.put("marcasEliminadas", marcas.size());
        return ResponseEntity.ok(res);
    }
}
