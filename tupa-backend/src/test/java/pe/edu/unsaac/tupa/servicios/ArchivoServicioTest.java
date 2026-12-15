package pe.edu.unsaac.tupa.servicios;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

// RF-04: formato y tamaño de los archivos
class ArchivoServicioTest {

    private MockMultipartFile archivo(String nombre, byte[] datos) {
        return new MockMultipartFile("archivo", nombre, "application/octet-stream", datos);
    }

    @Test
    @DisplayName("acepta pdf, doc, docx, xls, xlsx, zip y rar (también en mayúsculas)")
    void aceptaFormatosPermitidos() {
        for (String nombre : new String[] { "a.pdf", "a.DOC", "a.docx", "a.xls", "a.xlsx", "a.zip", "a.RAR" })
            assertThat(ArchivoServicio.validar(archivo(nombre, new byte[] { 1 }))).as(nombre).isNull();
    }

    @Test
    @DisplayName("rechaza formatos no permitidos")
    void rechazaFormatos() {
        assertThat(ArchivoServicio.validar(archivo("virus.exe", new byte[] { 1 }))).contains("no es un formato permitido");
        assertThat(ArchivoServicio.validar(archivo("foto.png", new byte[] { 1 }))).contains("no es un formato permitido");
    }

    @Test
    @DisplayName("rechaza archivos vacíos o ausentes")
    void rechazaVacios() {
        assertThat(ArchivoServicio.validar(archivo("a.pdf", new byte[0]))).isNotNull();
        assertThat(ArchivoServicio.validar(null)).isNotNull();
    }

    @Test
    @DisplayName("limpia el nombre: quita rutas y símbolos")
    void limpiaNombre() {
        assertThat(ArchivoServicio.limpiarNombre("C:\\docs\\Mi solicitud (1).pdf")).isEqualTo("Mi_solicitud__1_.pdf");
        assertThat(ArchivoServicio.limpiarNombre("../../etc/passwd.pdf")).isEqualTo("passwd.pdf");
    }

    @Test
    @DisplayName("obtiene la extensión en minúsculas")
    void extension() {
        assertThat(ArchivoServicio.extension("Informe.PDF")).isEqualTo("pdf");
        assertThat(ArchivoServicio.extension("sinextension")).isEmpty();
    }
}
