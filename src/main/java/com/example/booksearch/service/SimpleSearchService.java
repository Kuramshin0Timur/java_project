package com.example.booksearch.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.example.booksearch.model.Book;
import com.example.booksearch.repository.BookRepository;

@Service
public class SimpleSearchService {

    private final BookRepository bookRepository;

    public SimpleSearchService(BookRepository bookRepository) {
        this.bookRepository = bookRepository;
    }

    public List<Book> search(String query) {
        if (query == null || query.trim().isEmpty()) {
            return bookRepository.findAll();
        }

        String searchTerm = query.toLowerCase();
        List<Book> allBooks = bookRepository.findAll();

        return allBooks.stream()
                .filter(book -> matchesSearch(book, searchTerm))
                .toList();
    }

    private boolean matchesSearch(Book book, String searchTerm) {
        return (book.getTitle() != null && book.getTitle().toLowerCase().contains(searchTerm)) ||
                (book.getAuthor() != null && book.getAuthor().toLowerCase().contains(searchTerm)) ||
                (book.getContent() != null && book.getContent().toLowerCase().contains(searchTerm));
    }

    public List<Book> quickSearch(String query) {
        if (query == null || query.trim().isEmpty()) {
            return bookRepository.findAll();
        }

        return bookRepository.findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCase(query, query);
    }

    public List<Book> searchByTitle(String title) {
        return bookRepository.findByTitleContainingIgnoreCase(title);
    }

    public List<Book> searchByAuthor(String author) {
        return bookRepository.findByAuthorContainingIgnoreCase(author);
    }

    public List<Book> getRecentPublicBooks(int limit) {
        List<Book> publicBooks = bookRepository.findByIsPublicTrueOrderByUploadedAtDesc();
        return publicBooks.stream()
                .limit(limit)
                .toList();
    }
}