package cl.duoc.barberia;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

// Se excluye el usuario en memoria que Spring Security crea por defecto: aqui se usa JWT.
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class BarberiaRhBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(BarberiaRhBackendApplication.class, args);
	}

}
