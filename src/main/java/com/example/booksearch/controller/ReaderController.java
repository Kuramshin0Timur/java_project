package com.example.booksearch.controller;

import java.util.ArrayList;
import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.example.booksearch.model.Book;
import com.example.booksearch.model.ReadingProgress;
import com.example.booksearch.model.User;
import com.example.booksearch.service.BookService;
import com.example.booksearch.service.ReadingProgressService;
import com.example.booksearch.service.SimpleEpubParserService;
import com.example.booksearch.service.UserService;

@Controller
@RequestMapping("/reader")
public class ReaderController {

    private final BookService bookService;
    private final ReadingProgressService readingProgressService;
    private final UserService userService;

    public ReaderController(
            BookService bookService,
            ReadingProgressService readingProgressService,
            UserService userService) {
        this.bookService = bookService;
        this.readingProgressService = readingProgressService;
        this.userService = userService;
    }

    /**
     * Основная страница чтения книги
     */
    @GetMapping("/{slug}")
    public String readBook(
            @PathVariable String slug,
            @AuthenticationPrincipal UserDetails principal,
            @RequestParam(required = false) Integer page,
            Model model) {
        Book book = bookService.findBookBySlug(slug);
        if (book == null) {
            return "redirect:/";
        }

        User user = null;
        if (principal != null) {
            user = userService.findByUsername(principal.getUsername()).orElse(null);
        }

        ReadingProgress progress = null;
        if (user != null) {
            progress = readingProgressService.getOrCreateProgress(user, book);
        }

        List<Chapter> chapters = buildChapters(book);
        int totalPages = Math.max(1, chapters.size());

        int currentPage;
        if (page != null) {
            currentPage = page;
        } else if (progress != null && progress.getCurrentPage() > 0) {
            currentPage = progress.getCurrentPage();
        } else {
            currentPage = 1;
        }

        if (currentPage < 1)
            currentPage = 1;
        if (currentPage > totalPages)
            currentPage = totalPages;

        model.addAttribute("title", book.getTitle() + " — чтение");
        model.addAttribute("book", book);
        model.addAttribute("progress", progress);
        model.addAttribute("currentPage", currentPage);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("pageContent", chapters.get(currentPage - 1).html);
        model.addAttribute("chapters", chapters);

        return "reader";
    }

    /**
     * Сохранение прогресса чтения (AJAX)
     */
    @PostMapping("/progress/{bookId}")
    @ResponseBody
    public String saveProgress(
            @PathVariable Long bookId,
            @RequestParam int page,
            @AuthenticationPrincipal UserDetails principal) {
        if (principal == null) {
            return "{\"status\":\"unauthorized\"}";
        }

        User user = userService.findByUsername(principal.getUsername()).orElse(null);
        if (user == null) {
            return "{\"status\":\"unauthorized\"}";
        }

        Book book = bookService.findBookById(bookId)
                .orElseThrow(() -> new RuntimeException("Book not found"));

        ReadingProgress progress = readingProgressService.updateProgress(user, book, page);

        return String.format(
                "{\"status\":\"success\",\"percentage\":%.1f}",
                progress.getPercentage());
    }

    /**
     * Страница "Продолжить чтение"
     */
    @GetMapping("/continue")
    public String continueReading(
            @AuthenticationPrincipal UserDetails principal,
            Model model) {
        if (principal == null) {
            return "redirect:/login";
        }

        User user = userService.findByUsername(principal.getUsername()).orElse(null);
        if (user == null) {
            return "redirect:/login";
        }

        List<ReadingProgress> recent = readingProgressService.getRecentProgress(user, 12);

        model.addAttribute("title", "Продолжить чтение");
        model.addAttribute("recentBooks", recent);

        return "continue";
    }

    /**
     * Построение глав/страниц книги
     */
    private List<Chapter> buildChapters(Book book) {
        List<Chapter> chapters = new ArrayList<>();

        String titlesRaw = book.getChapterTitles();
        String htmlRaw = book.getChapterHtml();

        if (titlesRaw != null && !titlesRaw.isBlank()
                && htmlRaw != null && !htmlRaw.isBlank()) {

            List<String> titles = titlesRaw.lines().toList();
            String[] htmlParts = htmlRaw.split(
                    java.util.regex.Pattern.quote(
                            SimpleEpubParserService.chapterDelimiter()),
                    -1);

            int count = Math.min(titles.size(), htmlParts.length);
            for (int i = 0; i < count; i++) {
                String title = titles.get(i).isBlank()
                        ? "Глава " + (i + 1)
                        : titles.get(i);

                String html = htmlParts[i] == null ? "" : htmlParts[i];
                if (html.isBlank()) {
                    html = "<p class=\"muted\">Пустая глава</p>";
                }

                chapters.add(new Chapter(title, html));
            }
        }

        if (chapters.isEmpty()) {
            String text = book.getContent();
            if (text == null)
                text = "";

            int pageSize = 1400;
            List<String> pages = splitIntoPages(text, pageSize);

            for (int i = 0; i < pages.size(); i++) {
                chapters.add(
                        new Chapter(
                                "Страница " + (i + 1),
                                "<pre class=\"excerpt\">" +
                                        escapeHtml(pages.get(i)) +
                                        "</pre>"));
            }

            if (chapters.isEmpty()) {
                chapters.add(
                        new Chapter(
                                "Страница 1",
                                "<p class=\"muted\">Нет содержимого.</p>"));
            }
        }

        return chapters;
    }

    private List<String> splitIntoPages(String text, int pageSize) {
        List<String> pages = new ArrayList<>();
        int len = text.length();

        for (int i = 0; i < len; i += pageSize) {
            pages.add(text.substring(i, Math.min(len, i + pageSize)));
        }
        return pages;
    }

    private String escapeHtml(String s) {
        return s
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#x27;");
    }

    /**
     * DTO главы для шаблона
     */
    public static class Chapter {
        public final String title;
        public final String html;

        public Chapter(String title, String html) {
            this.title = title;
            this.html = html;
        }
    }
}
