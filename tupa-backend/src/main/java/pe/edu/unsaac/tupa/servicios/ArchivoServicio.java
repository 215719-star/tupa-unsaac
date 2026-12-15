package pe.edu.unsaac.tupa.servicios;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import pe.edu.unsaac.tupa.excepciones.NoEncontradoException;

/** Guarda y lee los documentos adjuntos en una carpeta del servidor (propiedad tupa.uploads). */
@Service
public class ArchivoServicio {

    public static final List<String> EXTENSIONES = List.of("pdf", "doc", "docx", "xls", "xlsx", "zip", "rar");
    public static final long MAX_BYTES = 50L * 1024 * 1024;

    private final Path carpeta;

    public ArchivoServicio(@Value("${tupa.uploads:uploads}") String ruta) {
        this.carpeta = Paths.get(ruta).toAbsolutePath().normalize();
    }

    /** Nombre seguro: solo letras, números, punto, guion y guion bajo. */
    public static String limpiarNombre(String original) {
        String n = original == null ? "archivo" : original;
        int barra = Math.max(n.lastIndexOf('/'), n.lastIndexOf('\\'));
        if (barra >= 0) n = n.substring(barra + 1);
        n = n.replaceAll("[^A-Za-z0-9._-]", "_");
        if (n.length() > 80) n = n.substring(n.length() - 80);
        return n.isBlank() ? "archivo" : n;
    }

    public static String extension(String nombre) {
        int p = nombre == null ? -1 : nombre.lastIndexOf('.');
        return p < 0 ? "" : nombre.substring(p + 1).toLowerCase(Locale.ROOT);
    }

    /** Devuelve el mensaje de error del archivo o null si es válido (formato permitido y no vacío). */
    public static String validar(MultipartFile f) {
        if (f == null || f.isEmpty()) return "Falta adjuntar un archivo";
        String nombre = limpiarNombre(f.getOriginalFilename());
        if (!EXTENSIONES.contains(extension(nombre)))
            return "\"" + nombre + "\" no es un formato permitido (" + String.join(", ", EXTENSIONES) + ")";
        if (f.getSize() > MAX_BYTES) return "\"" + nombre + "\" supera el máximo de 50 MB";
        return null;
    }

    /** Guarda el archivo y devuelve el nombre con el que quedó en la carpeta. */
    public String guardar(MultipartFile f) {
        try {
            Files.createDirectories(carpeta);
            String guardado = UUID.randomUUID() + "_" + limpiarNombre(f.getOriginalFilename());
            try (InputStream in = f.getInputStream()) {
                Files.copy(in, carpeta.resolve(guardado), StandardCopyOption.REPLACE_EXISTING);
            }
            return guardado;
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo guardar el archivo", e);
        }
    }

    public byte[] leer(String guardado) {
        try {
            Path p = carpeta.resolve(guardado).normalize();
            if (!p.startsWith(carpeta) || !Files.exists(p)) throw new NoEncontradoException("El archivo ya no está disponible");
            return Files.readAllBytes(p);
        } catch (IOException e) {
            throw new NoEncontradoException("El archivo ya no está disponible");
        }
    }

    public void borrar(String guardado) {
        try {
            Path p = carpeta.resolve(guardado).normalize();
            if (p.startsWith(carpeta)) Files.deleteIfExists(p);
        } catch (IOException e) {
            // no es grave: el archivo queda huérfano
        }
    }
}
