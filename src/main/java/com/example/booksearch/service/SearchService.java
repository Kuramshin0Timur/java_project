package com.example.booksearch.service;

import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

import com.example.booksearch.model.Book;
import com.example.booksearch.repository.BookRepository;


@Service
public class SearchService {

    private final BookRepository bookRepository;

    private final Map<String, CacheEntry<List<String>>> suggestionsCache = new ConcurrentHashMap<>();
    private final Duration suggestionsTtl = Duration.ofSeconds(30);

    public SearchService(BookRepository bookRepository) {
        this.bookRepository = bookRepository;
    }

    public List<Book> search(String query) {
        if (query == null || query.trim().isEmpty()) {
            return bookRepository.findAll();
        }

        String q = normalizeQuery(query);

        if (q.length() < 3) {
            return bookRepository.quickSearchNative(q);
        }

        return bookRepository.fullTextSearch(q);
    }

    public List<Book> quickSearch(String query) {
        if (query == null || query.trim().isEmpty()) {
            return bookRepository.findAll();
        }
        return bookRepository.quickSearchNative(normalizeQuery(query));
    }

    public List<Book> searchByTitle(String title) {
        if (title == null || title.trim().isEmpty()) {
            return bookRepository.findAll();
        }
        return bookRepository.findByTitleContainingIgnoreCase(title);
    }

    public List<Book> searchByAuthor(String author) {
        if (author == null || author.trim().isEmpty()) {
            return bookRepository.findAll();
        }
        return bookRepository.findByAuthorContainingIgnoreCase(author);
    }

    public List<Book> getRecentPublicBooks(int limit) {
        List<Book> publicBooks = bookRepository.findByIsPublicTrueOrderByUploadedAtDesc();
        return publicBooks.stream().limit(limit).toList();
    }

    public List<String> suggestions(String q, int limit) {
        if (q == null || q.trim().isEmpty()) {
            return Collections.emptyList();
        }
        String key = normalizeQuery(q);

        CacheEntry<List<String>> cached = suggestionsCache.get(key);
        if (cached != null && !cached.isExpired()) {
            return cached.value;
        }

        List<String> results = bookRepository.quickSearchNative(key).stream()
                .map(Book::getTitle)
                .distinct()
                .limit(limit)
                .toList();

        suggestionsCache.put(key, new CacheEntry<>(results, suggestionsTtl));
        return results;
    }

    private String normalizeQuery(String q) {
        return q.trim().replaceAll("\\s+", " ");
    }

    private static final class CacheEntry<T> {
        private final T value;
        private final Instant expiresAt;

        private CacheEntry(T value, Duration ttl) {
            this.value = value;
            this.expiresAt = Instant.now().plus(ttl);
        }

        private boolean isExpired() {
            return Instant.now().isAfter(expiresAt);
        }
    }
}
