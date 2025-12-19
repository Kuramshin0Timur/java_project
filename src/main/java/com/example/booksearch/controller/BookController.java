package com.example.booksearch.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import com.example.booksearch.model.Book;
import com.example.booksearch.service.BookService;
import com.example.booksearch.service.UserService;

@Controller
public class BookController {

    private final BookService bookService;
    private final UserService userService;

    public BookController(BookService bookService, UserService userService) {
        this.bookService = bookService;
        this.userService = userService;
    }

    @GetMapping("/")
    public String index(Model model,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {

        Pageable pageable = PageRequest.of(page, size);
        Page<Book> booksPage = bookService.findAllBooks(pageable);

        long totalBooks = bookService.countAllBooks();
        long totalUsers = userService.findAllUsers().size();
        var recentBooks = bookService.getRecentBooks(6);

        model.addAttribute("books", booksPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", booksPage.getTotalPages());
        model.addAttribute("totalBooks", totalBooks);
        model.addAttribute("totalUsers", totalUsers);
        model.addAttribute("recentBooks", recentBooks);

        return "index";
    }

    @GetMapping("/book/{slug}")
    public String viewBook(@PathVariable String slug, Model model) {
        Book book = bookService.findBookBySlug(slug);
        if (book == null) {
            return "redirect:/";
        }

        model.addAttribute("book", book);
        return "book-detail";
    }
}