package com.myda.ledger.seeder;

import com.myda.ledger.entity.Document;
import com.myda.ledger.repository.DocumentRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Seeds demo data when the "demo" profile is explicitly active.
 * Kept separate from main application startup so production and tests
 * are not polluted with sample records or unintended queries.
 */
@Component
@Profile("demo")
public class DemoDataSeeder implements CommandLineRunner {

    private final DocumentRepository repository;

    public DemoDataSeeder(DocumentRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        if (repository.findByExternalReference("MYDA-001").isEmpty()) {
            Document document = new Document(
                    "MYDA-001",
                    "PATIENT-001",
                    "blood-report.pdf",
                    "LAB_REPORT"
            );
            repository.save(document);
            System.out.println("Demo document saved successfully!");
        }
        System.out.println("Total documents: " + repository.count());
    }
}
