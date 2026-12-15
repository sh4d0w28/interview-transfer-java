package com.example.bank;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.ClassPathResource;

// Already done: you should not need to change this file.
@SpringBootApplication
public class Application {

  public static void main(String[] args) {
    SpringApplication.run(Application.class, args);
  }

  @Bean
  Bank bank(ObjectMapper json) throws IOException {
    try (InputStream in = new ClassPathResource("accounts.json").getInputStream()) {
      Map<String, Long> initial = json.readValue(in, new TypeReference<>() {});
      return new Bank(initial);
    }
  }
}
