package mx.ipn.mcpserver.service;

import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.ExceptionConverter;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfTemplate;
import com.lowagie.text.pdf.PdfWriter;
import mx.ipn.mcpserver.dto.CargaAcademicaDTO;
import mx.ipn.mcpserver.dto.EstudianteDTO;
import mx.ipn.mcpserver.dto.EvaluacionDTO;
import mx.ipn.mcpserver.dto.MateriaCargaAcademicaDTO;
import mx.ipn.mcpserver.dto.MateriaReporteDTO;
import mx.ipn.mcpserver.dto.ReporteExpedienteDTO;
import mx.ipn.mcpserver.exception.PersistenciaException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Dibuja el expediente academico en PDF (tamano carta) y lo devuelve en memoria. */
@Service
public class ExpedientePdfService {

    private static final String SISTEMA = "AsistenteMCP";
    private static final String INSTITUTO = "INSTITUTO POLITÉCNICO NACIONAL";
    private static final String ESCUELA = "ESCUELA SUPERIOR DE CÓMPUTO";
    private static final String LEYENDA = "Documento informativo sin validez oficial";
    private static final float ESPACIO_MINIMO_DE_SECCION = 130; //puntos

    private static final Color GUINDA = new Color(114, 6, 56); //guinda del logo del IPN
    private static final Color GUINDA_CLARO = new Color(244, 233, 238);
    private static final Color BORDE = new Color(205, 180, 190);

    private static final Font TITULO = new Font(Font.HELVETICA, 16, Font.BOLD, GUINDA);
    private static final Font SECCION = new Font(Font.HELVETICA, 11, Font.BOLD, GUINDA);
    private static final Font ENCABEZADO = new Font(Font.HELVETICA, 8, Font.BOLD, Color.WHITE);
    private static final Font NEGRITA = new Font(Font.HELVETICA, 8, Font.BOLD, Color.BLACK);
    private static final Font TEXTO = new Font(Font.HELVETICA, 8, Font.NORMAL, Color.BLACK);
    private static final Font NOTA = new Font(Font.HELVETICA, 7, Font.ITALIC, Color.DARK_GRAY);

    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    //Las fechas de evaluacion se guardan como medianoche UTC: se muestran sin convertir de zona
    private static final DateTimeFormatter FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(ZoneOffset.UTC);

    private final ZoneId zona;
    private final byte[] logoIpn = leerRecurso("reportes/logo-ipn.png");
    private final byte[] logoEscom = leerRecurso("reportes/logo-escom.png");

    public ExpedientePdfService(@Value("${reportes.zona-horaria:America/Mexico_City}") String zona) {
        this.zona = ZoneId.of(zona);
    }

    private static byte[] leerRecurso(String ruta) {
        try (InputStream entrada = new ClassPathResource(ruta).getInputStream()) {
            return entrada.readAllBytes();
        } catch (IOException ex) {
            throw new UncheckedIOException("No se pudo leer el recurso " + ruta, ex);
        }
    }

    public byte[] generar(ReporteExpedienteDTO datos) {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        Document documento = new Document(PageSize.LETTER, 40, 40, 118, 50);
        try {
            PdfWriter escritor = PdfWriter.getInstance(documento, salida);
            String generado = FECHA_HORA.format(ZonedDateTime.now(zona)) + " (" + zona.getId() + ")";
            //Cada logo se incrusta una sola vez aunque aparezca en todas las paginas
            escritor.setPageEvent(new EncabezadoYPie(generado, Image.getInstance(logoIpn),
                    Image.getInstance(logoEscom)));
            documento.addTitle("Expediente académico " + datos.getEstudiante().getBoleta());
            documento.addAuthor(SISTEMA);
            documento.addCreator(SISTEMA);
            documento.open();

            Paragraph titulo = new Paragraph("EXPEDIENTE ACADÉMICO", TITULO);
            titulo.setAlignment(Element.ALIGN_CENTER);
            documento.add(titulo);

            agregarEstudiante(documento, datos.getEstudiante());
            agregarResumen(documento, datos);
            saltarSiNoCabeElInicio(documento, escritor);
            agregarHistorial(documento, datos.getHistorial());
            saltarSiNoCabeElInicio(documento, escritor);
            agregarMateriasEnCurso(documento, datos.getMateriasEnCurso());

            documento.close();
        } catch (DocumentException | IOException | ExceptionConverter ex) {
            throw new PersistenciaException("ERROR_GENERACION_PDF", "No fue posible generar el documento PDF.", ex);
        }
        return salida.toByteArray();
    }

    private void agregarEstudiante(Document documento, EstudianteDTO estudiante) throws DocumentException {
        documento.add(seccion("Datos del estudiante"));
        PdfPTable tabla = tabla(22, 78);
        dato(tabla, "Nombre", estudiante.getNombre());
        dato(tabla, "Boleta", estudiante.getBoleta());
        dato(tabla, "Programa académico", estudiante.getProgramaAcademico());
        dato(tabla, "Correo", estudiante.getCorreo());
        dato(tabla, "Teléfono", estudiante.getTelefono());
        documento.add(tabla);
    }

    private void agregarResumen(Document documento, ReporteExpedienteDTO datos) throws DocumentException {
        documento.add(seccion("Resumen académico"));
        PdfPTable tabla = tabla(34, 33, 33);
        encabezados(tabla, "Promedio informativo", "Materias aprobadas", "Créditos aprobados");
        centrada(tabla, datos.getPromedio() == null ? "No disponible" : datos.getPromedio().toPlainString());
        centrada(tabla, String.valueOf(datos.getMateriasAprobadas()));
        centrada(tabla, String.valueOf(datos.getCreditosAprobados()));
        documento.add(tabla);
        documento.add(new Paragraph("Promedio informativo calculado por " + SISTEMA + ": promedio simple del "
                + "último intento de cada materia cerrada del historial, incluidas las reprobadas.", NOTA));
    }

    private void agregarHistorial(Document documento, List<MateriaReporteDTO> historial) throws DocumentException {
        documento.add(seccion("Historial de materias y calificaciones"));
        if (historial.isEmpty()) {
            documento.add(new Paragraph("Sin historial académico registrado.", TEXTO));
            return;
        }
        Map<String, List<MateriaReporteDTO>> porPeriodo = historial.stream()
                .collect(Collectors.groupingBy(MateriaReporteDTO::getPeriodo, LinkedHashMap::new, Collectors.toList()));

        for (Map.Entry<String, List<MateriaReporteDTO>> periodo : porPeriodo.entrySet()) {
            PdfPTable tabla = tabla(10, 26, 11, 20, 7, 7, 13, 6);
            Integer semestre = periodo.getValue().get(0).getSemestre();
            tituloDeTabla(tabla, "Periodo " + periodo.getKey() + (semestre == null ? "" : " · Semestre " + semestre));
            encabezados(tabla, "Clave", "Materia", "Grupo", "Profesor", "Créd.", "Calif.", "Estado", "Int.");
            tabla.setHeaderRows(2); //se repiten si el periodo continua en otra pagina
            for (MateriaReporteDTO materia : periodo.getValue()) {
                celda(tabla, materia.getClaveMateria());
                celda(tabla, materia.getMateria());
                celda(tabla, materia.getClaveGrupo());
                celda(tabla, materia.getProfesor());
                centrada(tabla, texto(materia.getCreditos()));
                centrada(tabla, texto(materia.getCalificacion()));
                celda(tabla, estado(materia));
                centrada(tabla, texto(materia.getIntento()));
            }
            documento.add(tabla);
        }
    }

    private void agregarMateriasEnCurso(Document documento, List<CargaAcademicaDTO> periodos) throws DocumentException {
        documento.add(seccion("Materias en curso"));
        if (periodos.stream().allMatch(periodo -> periodo.getMaterias().isEmpty())) {
            documento.add(new Paragraph("Sin materias en curso.", TEXTO));
            return;
        }
        for (CargaAcademicaDTO periodo : periodos) {
            PdfPTable tabla = tabla(11, 37, 12, 31, 9);
            tituloDeTabla(tabla, "Periodo " + periodo.getPeriodo());
            encabezados(tabla, "Clave", "Materia", "Grupo", "Profesor", "Créd.");
            tabla.setHeaderRows(2);
            for (MateriaCargaAcademicaDTO materia : periodo.getMaterias()) {
                celda(tabla, materia.getClaveMateria(), NEGRITA, GUINDA_CLARO);
                celda(tabla, materia.getMateria(), NEGRITA, GUINDA_CLARO);
                celda(tabla, materia.getClaveGrupo(), NEGRITA, GUINDA_CLARO);
                celda(tabla, materia.getProfesor(), NEGRITA, GUINDA_CLARO);
                celda(tabla, String.valueOf(materia.getCreditos()), NEGRITA, GUINDA_CLARO);
                agregarEvaluaciones(tabla, materia);
            }
            documento.add(tabla);
        }
    }

    private void agregarEvaluaciones(PdfPTable tabla, MateriaCargaAcademicaDTO materia) throws DocumentException {
        PdfPCell contenedor = new PdfPCell();
        contenedor.setColspan(5);
        contenedor.setBorderColor(BORDE);
        contenedor.setPadding(4);

        List<EvaluacionDTO> evaluaciones = materia.getEvaluaciones();
        if (evaluaciones == null || evaluaciones.isEmpty()) {
            contenedor.addElement(new Paragraph("Sin evaluaciones registradas.", NOTA));
        } else {
            PdfPTable detalle = tabla(38, 22, 13, 13, 14);
            detalle.setSpacingBefore(0);
            for (String titulo : List.of("Evaluación", "Tipo", "Calif.", "Pond.", "Fecha")) {
                celda(detalle, titulo, NEGRITA, null);
            }
            for (EvaluacionDTO evaluacion : evaluaciones) {
                celda(detalle, evaluacion.getNombre());
                celda(detalle, evaluacion.getTipo());
                centrada(detalle, texto(evaluacion.getCalificacion()));
                centrada(detalle, porcentaje(evaluacion.getPonderacion()));
                centrada(detalle, fecha(evaluacion.getFecha()));
            }
            contenedor.addElement(detalle);
        }
        if (materia.getCalificacionFinal() != null) {
            contenedor.addElement(new Paragraph("Calificación final: " + materia.getCalificacionFinal(), NEGRITA));
        }
        tabla.addCell(contenedor);
    }

    // ----- Elementos comunes -----

    //Evita que el titulo de una seccion quede solo al final de una pagina
    private void saltarSiNoCabeElInicio(Document documento, PdfWriter escritor) {
        if (escritor.getVerticalPosition(true) - documento.bottom() < ESPACIO_MINIMO_DE_SECCION) {
            documento.newPage();
        }
    }

    private Paragraph seccion(String nombre) {
        Paragraph parrafo = new Paragraph(nombre, SECCION);
        parrafo.setSpacingBefore(12);
        return parrafo;
    }

    private PdfPTable tabla(float... anchos) throws DocumentException {
        PdfPTable tabla = new PdfPTable(anchos.length);
        tabla.setWidthPercentage(100);
        tabla.setWidths(anchos);
        tabla.setSpacingBefore(6);
        return tabla;
    }

    private void tituloDeTabla(PdfPTable tabla, String titulo) {
        PdfPCell celda = nuevaCelda(titulo, NEGRITA, GUINDA_CLARO);
        celda.setColspan(tabla.getNumberOfColumns());
        tabla.addCell(celda);
    }

    private void encabezados(PdfPTable tabla, String... titulos) {
        for (String titulo : titulos) {
            PdfPCell celda = nuevaCelda(titulo, ENCABEZADO, GUINDA);
            celda.setHorizontalAlignment(Element.ALIGN_CENTER);
            tabla.addCell(celda);
        }
    }

    private void dato(PdfPTable tabla, String nombre, String valor) {
        celda(tabla, nombre, NEGRITA, GUINDA_CLARO);
        celda(tabla, valor);
    }

    private void celda(PdfPTable tabla, String valor) {
        celda(tabla, valor, TEXTO, null);
    }

    private void celda(PdfPTable tabla, String valor, Font fuente, Color fondo) {
        tabla.addCell(nuevaCelda(valor, fuente, fondo));
    }

    private void centrada(PdfPTable tabla, String valor) {
        PdfPCell celda = nuevaCelda(valor, TEXTO, null);
        celda.setHorizontalAlignment(Element.ALIGN_CENTER);
        tabla.addCell(celda);
    }

    private PdfPCell nuevaCelda(String valor, Font fuente, Color fondo) {
        PdfPCell celda = new PdfPCell(new Phrase(new Chunk(valor == null || valor.isBlank() ? "—" : valor, fuente)));
        celda.setPadding(4);
        celda.setBorderColor(BORDE);
        if (fondo != null) {
            celda.setBackgroundColor(fondo);
        }
        return celda;
    }

    private String texto(Object valor) {
        return valor == null ? "—" : valor.toString();
    }

    private String porcentaje(Double valor) {
        return valor == null ? "—" : valor + " %";
    }

    private String fecha(Instant valor) {
        return valor == null ? "—" : FECHA.format(valor);
    }

    private String estado(MateriaReporteDTO materia) {
        String estado = texto(materia.getEstado());
        return "RECURSAMIENTO".equals(materia.getTipoCurso()) ? estado + " (recursamiento)" : estado;
    }

    /** Encabezado institucional con los logos y pie con la leyenda y "Pagina X de Y". */
    private static class EncabezadoYPie extends PdfPageEventHelper {

        private final String generado;
        private final Image logoIpn;
        private final Image logoEscom;
        private PdfTemplate total; //el numero total de paginas solo se conoce al cerrar
        private BaseFont fuente;
        private BaseFont negrita;

        EncabezadoYPie(String generado, Image logoIpn, Image logoEscom) {
            this.generado = generado;
            this.logoIpn = logoIpn;
            this.logoEscom = logoEscom;
        }

        @Override
        public void onOpenDocument(PdfWriter escritor, Document documento) {
            try {
                fuente = BaseFont.createFont(BaseFont.HELVETICA, BaseFont.CP1252, BaseFont.NOT_EMBEDDED);
                negrita = BaseFont.createFont(BaseFont.HELVETICA_BOLD, BaseFont.CP1252, BaseFont.NOT_EMBEDDED);
            } catch (DocumentException | IOException ex) {
                throw new ExceptionConverter(ex);
            }
            total = escritor.getDirectContent().createTemplate(30, 12);
        }

        @Override
        public void onEndPage(PdfWriter escritor, Document documento) {
            PdfContentByte lienzo = escritor.getDirectContent();
            Rectangle pagina = documento.getPageSize();
            float izquierda = documento.left();
            float derecha = documento.right();

            float arriba = pagina.getTop() - 20;
            float centro = pagina.getWidth() / 2;
            logo(lienzo, logoIpn, izquierda, arriba, false);
            logo(lienzo, logoEscom, derecha, arriba, true);
            escribir(lienzo, negrita, INSTITUTO, 15, GUINDA, Element.ALIGN_CENTER, centro, arriba - 26);
            escribir(lienzo, negrita, ESCUELA, 11.5f, GUINDA, Element.ALIGN_CENTER, centro, arriba - 44);
            linea(lienzo, izquierda, derecha, arriba - 70);
            escribir(lienzo, fuente, "Sistema " + SISTEMA, 8, Color.DARK_GRAY, Element.ALIGN_LEFT,
                    izquierda, arriba - 82);
            escribir(lienzo, fuente, "Generado: " + generado, 8, Color.DARK_GRAY, Element.ALIGN_RIGHT,
                    derecha, arriba - 82);

            linea(lienzo, izquierda, derecha, 42);
            escribir(lienzo, fuente, LEYENDA, 8, Color.DARK_GRAY, Element.ALIGN_LEFT, izquierda, 30);
            float inicioTotal = derecha - 18;
            escribir(lienzo, fuente, "Página " + escritor.getPageNumber() + " de ", 8, Color.DARK_GRAY,
                    Element.ALIGN_RIGHT, inicioTotal, 30);
            lienzo.addTemplate(total, inicioTotal, 30);
        }

        @Override
        public void onCloseDocument(PdfWriter escritor, Document documento) {
            //Al cerrar, getPageNumber() ya apunta a la pagina siguiente a la ultima
            escribir(total, fuente, String.valueOf(escritor.getPageNumber() - 1), 8, Color.DARK_GRAY,
                    Element.ALIGN_LEFT, 0, 0);
        }

        //El logo cabe en un recuadro de 76x60, pegado al margen izquierdo o derecho
        private void logo(PdfContentByte lienzo, Image imagen, float margen, float arriba, boolean aLaDerecha) {
            imagen.scaleToFit(76, 60);
            float x = aLaDerecha ? margen - imagen.getScaledWidth() : margen;
            imagen.setAbsolutePosition(x, arriba - 32 - imagen.getScaledHeight() / 2);
            try {
                lienzo.addImage(imagen);
            } catch (DocumentException ex) {
                throw new ExceptionConverter(ex);
            }
        }

        private void escribir(PdfContentByte lienzo, BaseFont tipo, String texto, float tamano, Color color,
                              int alineacion, float x, float y) {
            lienzo.beginText();
            lienzo.setFontAndSize(tipo, tamano);
            lienzo.setColorFill(color);
            lienzo.showTextAligned(alineacion, texto, x, y, 0);
            lienzo.endText();
        }

        private void linea(PdfContentByte lienzo, float desde, float hasta, float y) {
            lienzo.setColorStroke(GUINDA);
            lienzo.setLineWidth(0.8f);
            lienzo.moveTo(desde, y);
            lienzo.lineTo(hasta, y);
            lienzo.stroke();
        }
    }
}
