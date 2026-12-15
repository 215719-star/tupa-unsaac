package pe.edu.unsaac.tupa.excepciones;

public class ConflictoException extends RuntimeException {
    public ConflictoException() { super("Operación no permitida"); }
    public ConflictoException(String mensaje) { super(mensaje); }
}
