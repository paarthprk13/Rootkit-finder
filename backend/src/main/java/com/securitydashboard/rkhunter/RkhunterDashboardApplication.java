package com.securitydashboard.rkhunter;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class RkhunterDashboardApplication {
  public static void main(String[] args) {
    SpringApplication.run(RkhunterDashboardApplication.class, args);
  }
}

