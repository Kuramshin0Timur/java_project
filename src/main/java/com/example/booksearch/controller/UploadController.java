package com.example.booksearch.controller;

import java.io.IOException;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import com.example.booksearch.model.Book;
import com.example.booksearch.service.BookService;

@Controller
public class UploadController {

    private final BookService bookService;

    public UploadController(BookService bookService) {
        this.bookService = bookService;
    }

    @GetMapping("/upload")
    @PreAuthorize("isAuthenticated()")
    public String showUploadForm() {
        return "upload";
    }

    @PostMapping("/upload")
    @PreAuthorize("isAuthenticated()")
    public String handleFileUpload(@RequestParam("file") MultipartFile file,
            Model model) {
        if (file.isEmpty()) {
            model.addAttribute("error", "Please select a file to upload");
            return "upload";
        }

        try {
            Book book = bookService.uploadAndParse(file);
            model.addAttribute("success",
                    "Book '" + book.getTitle() + "' uploaded successfully!");
            model.addAttribute("book", book);
            return "upload-success";
        } catch (IOException e) {
            model.addAttribute("error", "Failed to upload book: " + e.getMessage());
            return "upload";
        }
    }
}