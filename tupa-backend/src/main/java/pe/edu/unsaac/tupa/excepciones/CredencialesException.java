package pe.edu.unsaac.tupa.excepciones;

public class CredencialesException extends RuntimeException {
    public CredencialesException() { super("Código o contraseña incorrectos"); }
    public CredencialesException(String mensaje) { super(mensaje); }
}
