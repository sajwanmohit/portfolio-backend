
package com.mohit.portfolio_backend;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@Slf4j
@SpringBootApplication
public class PortfolioBackendApplication {

	public static void main(String[] args) {

		log.info("Starting Portfolio Backend Application");

		SpringApplication.run(PortfolioBackendApplication.class, args);

	}

}
