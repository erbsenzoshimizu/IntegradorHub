package br.com.erbs.integradorhub;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Ponto de entrada do IntegradorHub em Spring Boot.
 *
 * <p>Servico headless que processa arquivos XML de NFC-e e integra pedidos
 * e notas fiscais com o Senior Sapiens via SOAP. O ciclo de vida (startup,
 * shutdown gracioso, pool de conexoes) e gerenciado pelo Spring Boot.</p>
 */
@SpringBootApplication
@EnableScheduling
public class IntegradorApplication {

    public static void main(String[] args) {
        SpringApplication.run(IntegradorApplication.class, args);
    }
}
