
package com.myda.ledger;

import com.myda.ledger.entity.Document;
import com.myda.ledger.repository.DocumentRepository;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class LedgerApplication {

    public static void main(String[] args) {
        SpringApplication.run(LedgerApplication.class, args);
    }

    @Bean
    CommandLineRunner testPersistence(
            DocumentRepository repository) {

        return args -> {

            // Avoid inserting the same unique reference on every restart
            if (repository.findByExternalReference("MYDA-001").isEmpty()) {

                Document document = new Document(
                        "MYDA-001",
                        "PATIENT-001",
                        "blood-report.pdf",
                        "LAB_REPORT"
                );

                repository.save(document);

                System.out.println("Document saved successfully!");
            }

            System.out.println(
                    "Total documents: " + repository.count()
            );
        };
    }
}
