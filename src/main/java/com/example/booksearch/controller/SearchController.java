package com.example.booksearch.controller;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.example.booksearch.model.Book;
import com.example.booksearch.service.SearchService;

@Controller
public class SearchController {

    private final SearchService searchService;

    public SearchController(SearchService searchService) {
        this.searchService = searchService;
    }

    @GetMapping("/search")
    public String search(@RequestParam(required = false) String q,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String author,
            Model model) {

        List<Book> results;

        if (q != null && !q.trim().isEmpty()) {
            // Полнотекстовый поиск
            results = searchService.search(q);
            model.addAttribute("query", q);
        } else if (title != null && !title.trim().isEmpty()) {
            // Поиск по заголовку
            results = searchService.searchByTitle(title);
            model.addAttribute("query", title);
        } else if (author != null && !author.trim().isEmpty()) {
            // Поиск по автору
            results = searchService.searchByAuthor(author);
            model.addAttribute("query", author);
        } else {
            // Если нет параметров поиска, показываем все книги
            results = searchService.search("");
            model.addAttribute("query", "");
        }

        model.addAttribute("results", results);
        model.addAttribute("totalResults", results.size());

        return "search/results";
    }
}