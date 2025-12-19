package com.example.booksearch.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.booksearch.model.Book;
import com.example.booksearch.service.BookService;
import com.example.booksearch.service.SearchService;

@RestController
@RequestMapping("/api/v1")
public class ApiController {

    private final BookService bookService;
    private final SearchService searchService;

    public ApiController(BookService bookService, SearchService searchService) {
        this.bookService = bookService;
        this.searchService = searchService;
    }

    @GetMapping("/books")
    public List<Book> getAllBooks(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return bookService.findAllBooks(org.springframework.data.domain.PageRequest.of(page, size)).getContent();
    }

    @GetMapping("/books/{id}")
    public Book getBookById(@PathVariable Long id) {
        return bookService.findBookById(id)
                .orElseThrow(() -> new RuntimeException("Book not found"));
    }

    @GetMapping("/search")
    public List<Book> searchBooks(@RequestParam String q) {
        return searchService.search(q);
    }

    @GetMapping("/search/suggest")
    public List<String> searchSuggestions(@RequestParam String q) {
        return searchService.suggestions(q, 10);
    }

    @GetMapping("/books/recent")
    public List<Book> getRecentBooks(@RequestParam(defaultValue = "10") int limit) {
        return bookService.getPublicRecentBooks(limit);
    }
}