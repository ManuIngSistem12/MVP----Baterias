package autobaterias.demo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class AutoBateriasAplicacion {

    public static void main(String[] args) {
        SpringApplication.run(AutoBateriasAplicacion.class, args);
    }
}
