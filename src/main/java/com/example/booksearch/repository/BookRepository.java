package com.example.booksearch.repository;

import com.example.booksearch.model.Book;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface BookRepository extends JpaRepository<Book, Long> {
    Book findBySlug(String slug);

    Page<Book> findAll(Pageable pageable);

    List<Book> findByTitleContainingIgnoreCase(String title);

    List<Book> findByAuthorContainingIgnoreCase(String author);

    List<Book> findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCase(String title, String author);

    List<Book> findByIsPublicTrue();

    List<Book> findByIsPublicTrueOrderByUploadedAtDesc();

    /**
     * Полнотекстовый поиск на стороне PostgreSQL.
     * Используется конфигурация "simple" (универсальная, без привязки к языку).
     *
     * Примечание: для производительности рекомендуется (опционально) создать индекс на выражение
     * to_tsvector('simple', ...). См. SearchIndexInitializer.
     */
    @Query(value = "SELECT * FROM books " +
            "WHERE to_tsvector('simple', coalesce(title,'') || ' ' || coalesce(author,'') || ' ' || coalesce(content,'')) " +
            "@@ plainto_tsquery('simple', :q) " +
            "ORDER BY ts_rank(to_tsvector('simple', coalesce(title,'') || ' ' || coalesce(author,'') || ' ' || coalesce(content,'')), " +
            "plainto_tsquery('simple', :q)) DESC, uploaded_at DESC",
            nativeQuery = true)
    List<Book> fullTextSearch(@Param("q") String q);

    @Query(value = "SELECT * FROM books " +
            "WHERE lower(title) LIKE lower(concat('%', :q, '%')) " +
            "   OR lower(author) LIKE lower(concat('%', :q, '%')) " +
            "ORDER BY uploaded_at DESC",
            nativeQuery = true)
    List<Book> quickSearchNative(@Param("q") String q);
}