package com.example.booksearch.config;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.annotation.Transactional;


@Configuration
public class SearchIndexInitializer {

    @PersistenceContext
    private EntityManager entityManager;

    @Bean
    public CommandLineRunner ensureFullTextIndex() {
        return args -> {
            try {
                createIndexIfNotExists();
            } catch (Exception e) {
                System.out.println("⚠ Не удалось создать FTS индекс: " + e.getMessage());
            }
        };
    }

    @Transactional
    protected void createIndexIfNotExists() {
        entityManager.createNativeQuery(
                "CREATE INDEX IF NOT EXISTS idx_books_fts_gin ON books " +
                        "USING GIN (to_tsvector('simple', coalesce(title,'') || ' ' || coalesce(author,'') || ' ' || coalesce(content,'')))")
                .executeUpdate();
    }
}
