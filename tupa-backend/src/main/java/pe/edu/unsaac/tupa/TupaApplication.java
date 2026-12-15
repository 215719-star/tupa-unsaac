package pe.edu.unsaac.tupa;

import java.util.TimeZone;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class TupaApplication {
    public static void main(String[] args) {
        // Las fechas se guardan en hora de Perú aunque el servidor (Docker, nube) esté en UTC
        TimeZone.setDefault(TimeZone.getTimeZone("America/Lima"));
        SpringApplication.run(TupaApplication.class, args);
    }
}
