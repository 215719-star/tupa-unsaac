package pe.edu.unsaac.tupa.excepciones;

public class NoEncontradoException extends RuntimeException {
    public NoEncontradoException() { super("Recurso no encontrado"); }
    public NoEncontradoException(String mensaje) { super(mensaje); }
}
