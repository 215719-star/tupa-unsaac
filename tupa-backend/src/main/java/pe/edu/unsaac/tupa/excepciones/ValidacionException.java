package pe.edu.unsaac.tupa.excepciones;

import java.util.List;

/** Errores de validación de los datos recibidos (HTTP 400). */
public class ValidacionException extends RuntimeException {
    private final List<String> errores;

    public ValidacionException(List<String> errores) {
        super(String.join("; ", errores));
        this.errores = errores;
    }

    public ValidacionException(String error) {
        this(List.of(error));
    }

    public List<String> getErrores() { return errores; }
}
