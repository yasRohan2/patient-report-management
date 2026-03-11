package com.patientreport;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class PatientReportApplication {
    public static void main(String[] args) {
        SpringApplication.run(PatientReportApplication.class, args);
    }
}
