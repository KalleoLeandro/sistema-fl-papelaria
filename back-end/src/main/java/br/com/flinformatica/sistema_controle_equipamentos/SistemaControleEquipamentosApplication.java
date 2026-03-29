package br.com.flinformatica.sistema_controle_equipamentos;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SistemaControleEquipamentosApplication {

	/**
	 * Executa o metodo main.
	 * @param args valor do parametro args.
	 */
	public static void main(String[] args) {
		SpringApplication.run(SistemaControleEquipamentosApplication.class, args);
	}

}

