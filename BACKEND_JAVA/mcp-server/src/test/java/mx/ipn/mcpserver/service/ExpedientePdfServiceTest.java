package mx.ipn.mcpserver.service;

import com.lowagie.text.pdf.PdfDictionary;
import com.lowagie.text.pdf.PdfName;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import mx.ipn.mcpserver.dto.CargaAcademicaDTO;
import mx.ipn.mcpserver.dto.EstudianteDTO;
import mx.ipn.mcpserver.dto.EvaluacionDTO;
import mx.ipn.mcpserver.dto.MateriaCargaAcademicaDTO;
import mx.ipn.mcpserver.dto.MateriaReporteDTO;
import mx.ipn.mcpserver.dto.ReporteExpedienteDTO;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Genera PDFs reales en memoria y revisa su texto. */
class ExpedientePdfServiceTest {

    private final ExpedientePdfService service = new ExpedientePdfService("America/Mexico_City");

    @Test
    void generaUnPdfConTodasLasSecciones() throws IOException {
        MateriaCargaAcademicaDTO conEvaluacion = new MateriaCargaAcademicaDTO(
                25, 9, "ISC301", "Sistemas Operativos", 8, "3CM1", "EMP043", "Docente Ñúñez", 40);
        EvaluacionDTO parcial = new EvaluacionDTO();
        parcial.setNombre("Primer parcial");
        parcial.setTipo("PARCIAL");
        parcial.setCalificacion(7.0);
        parcial.setPonderacion(30.0);
        parcial.setFecha(Instant.parse("2026-09-01T00:00:00Z"));
        conEvaluacion.setEvaluaciones(List.of(parcial));
        MateriaCargaAcademicaDTO sinEvaluacion = new MateriaCargaAcademicaDTO(
                27, 11, "ISC303", "Redes", 8, "3CM1", "EMP044", "Docente", 40);

        String texto = texto(service.generar(new ReporteExpedienteDTO(estudiante(),
                List.of(materia("2025-1", "Programación I", 9.6)),
                new BigDecimal("9.60"), 1, 8,
                List.of(new CargaAcademicaDTO(3, "2025000003", "Sofía", "2026-2",
                        List.of(conEvaluacion, sinEvaluacion))))));

        assertThat(texto).contains(sinEspacios("AsistenteMCP"), sinEspacios("EXPEDIENTE ACADÉMICO"),
                sinEspacios("Sofía Ramírez Torres"), "2025000003",
                sinEspacios("Ingeniería en Sistemas Computacionales"),
                sinEspacios("Promedio informativo calculado por AsistenteMCP"), "9.60",
                sinEspacios("Periodo 2025-1"), sinEspacios("Programación I"),
                sinEspacios("Periodo 2026-2"), sinEspacios("Primer parcial"), "01/09/2026",
                sinEspacios("Sin evaluaciones registradas."), sinEspacios("Docente Ñúñez"),
                sinEspacios("Documento informativo sin validez oficial"), sinEspacios("Página 1 de 1"),
                sinEspacios("Generado:"));
    }

    @Test
    void sinHistorialNiMateriasEnCursoLoIndica() throws IOException {
        String texto = texto(service.generar(new ReporteExpedienteDTO(
                estudiante(), List.of(), null, 0, 0, List.of())));

        assertThat(texto).contains(sinEspacios("Sin historial académico registrado."),
                sinEspacios("Sin materias en curso."), sinEspacios("No disponible"));
    }

    @Test
    void unPeriodoActivoSinMateriasSeTrataComoSinMateriasEnCurso() throws IOException {
        String texto = texto(service.generar(new ReporteExpedienteDTO(estudiante(), List.of(), null, 0, 0,
                List.of(new CargaAcademicaDTO(3, "2025000003", "Sofía", "2026-2", List.of())))));

        assertThat(texto).contains(sinEspacios("Sin materias en curso."));
    }

    @Test
    void numeraTodasLasPaginasDeUnHistorialLargo() throws IOException {
        List<MateriaReporteDTO> historial = new ArrayList<>();
        for (int i = 0; i < 120; i++) {
            historial.add(materia("20" + (10 + i / 6) + "-1", "Materia " + i, 8.0));
        }

        byte[] pdf = service.generar(new ReporteExpedienteDTO(
                estudiante(), historial, new BigDecimal("8.00"), 120, 960, List.of()));

        try (PdfReader lector = new PdfReader(pdf)) {
            int paginas = lector.getNumberOfPages();
            assertThat(paginas).isGreaterThan(1);
            PdfTextExtractor extractor = new PdfTextExtractor(lector);
            for (int pagina = 1; pagina <= paginas; pagina++) {
                assertThat(sinEspacios(extractor.getTextFromPage(pagina)))
                        .contains(sinEspacios("Página " + pagina + " de " + paginas),
                                sinEspacios("Documento informativo sin validez oficial"));
            }
        }
    }

    @Test
    void elEncabezadoLlevaElNombreInstitucionalYLosDosLogos() throws IOException {
        byte[] pdf = service.generar(new ReporteExpedienteDTO(estudiante(), List.of(), null, 0, 0, List.of()));

        assertThat(texto(pdf)).contains(sinEspacios("INSTITUTO POLITÉCNICO NACIONAL"),
                sinEspacios("ESCUELA SUPERIOR DE CÓMPUTO"), sinEspacios("Sistema AsistenteMCP"));
        try (PdfReader lector = new PdfReader(pdf)) {
            PdfDictionary objetos = lector.getPageN(1).getAsDict(PdfName.RESOURCES).getAsDict(PdfName.XOBJECT);
            long imagenes = objetos.getKeys().stream()
                    .map(nombre -> (PdfDictionary) PdfReader.getPdfObject(objetos.get(nombre)))
                    .filter(objeto -> PdfName.IMAGE.equals(objeto.get(PdfName.SUBTYPE)))
                    .count();
            assertThat(imagenes).isEqualTo(2);
        }
    }

    private String texto(byte[] pdf) throws IOException {
        assertThat(new String(pdf, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
        StringBuilder texto = new StringBuilder();
        try (PdfReader lector = new PdfReader(pdf)) {
            PdfTextExtractor extractor = new PdfTextExtractor(lector);
            for (int pagina = 1; pagina <= lector.getNumberOfPages(); pagina++) {
                texto.append(extractor.getTextFromPage(pagina));
            }
        }
        return sinEspacios(texto.toString());
    }

    //La extraccion de texto puede cambiar los espacios: se comparan sin ellos
    private static String sinEspacios(String texto) {
        return texto.replaceAll("[\\s\\u00A0]+", "");
    }

    private EstudianteDTO estudiante() {
        EstudianteDTO estudiante = new EstudianteDTO();
        estudiante.setId(3);
        estudiante.setBoleta("2025000003");
        estudiante.setNombre("Sofía Ramírez Torres");
        estudiante.setCorreo("sofia.ramirez@alumno.mx");
        estudiante.setTelefono("5510000003");
        estudiante.setProgramaAcademico("Ingeniería en Sistemas Computacionales");
        return estudiante;
    }

    private MateriaReporteDTO materia(String periodo, String nombre, Double calificacion) {
        return new MateriaReporteDTO(periodo, 1, 1, "ISC101", nombre, 8, "1CM1", "Carlos Ramírez",
                calificacion, "APROBADA", "ORDINARIO", 1);
    }
}
