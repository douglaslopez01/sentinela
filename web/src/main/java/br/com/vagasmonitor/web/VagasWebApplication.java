package br.com.vagasmonitor.web;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Versão site do Vagas Monitor: roda num servidor (ex.: Oracle Cloud) e é
 * acessada pelo navegador, de qualquer lugar, com login e senha.
 */
@SpringBootApplication
@EnableScheduling
@ConfigurationPropertiesScan
public class VagasWebApplication {

    public static void main(String[] args) {
        SpringApplication.run(VagasWebApplication.class, args);
    }
}
