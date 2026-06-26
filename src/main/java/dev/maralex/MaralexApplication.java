package dev.maralex;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class MaralexApplication {

	private static Initializer initializer;

	@Autowired
	public void setInitialLoader(Initializer initializer) {
		MaralexApplication.initializer = initializer;
	}

	public static void main(String[] args) {
		SpringApplication.run(MaralexApplication.class, args);
		initializer.initial();
	}

}
