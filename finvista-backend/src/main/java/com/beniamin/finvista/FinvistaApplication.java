package com.beniamin.finvista;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class FinvistaApplication {

	public static void main(String[] args) {
		SpringApplication.run(FinvistaApplication.class, args);
	}

}
