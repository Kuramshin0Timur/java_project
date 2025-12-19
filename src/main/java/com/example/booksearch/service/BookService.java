package com.example.booksearch.service;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.example.booksearch.model.Book;
import com.example.booksearch.repository.BookRepository;
import com.example.booksearch.util.SlugUtil;

@Service
public class BookService {

    private final BookRepository repository;
    private final SimpleEpubParserService epubParser;
    private final SimpleFb2ParserService fb2Parser;

    public BookService(BookRepository repository,
            SimpleEpubParserService epubParser,
            SimpleFb2ParserService fb2Parser) {
        this.repository = repository;
        this.epubParser = epubParser;
        this.fb2Parser = fb2Parser;
    }

    @Transactional
    public Book saveBook(Book book) {
        if (book.getSlug() == null || book.getSlug().isEmpty()) {
            book.setSlug(ensureUniqueSlug(SlugUtil.slugify(book.getTitle()), book.getId()));
        }
        if (book.getUploadedAt() == null) {
            book.setUploadedAt(LocalDateTime.now());
        }
        return repository.save(book);
    }

    @Transactional
    public Book uploadAndParse(MultipartFile file) throws IOException {
        String filename = file.getOriginalFilename();
        if (filename == null) {
            throw new IllegalArgumentException("File has no name");
        }

        String extension = getFileExtension(filename).toLowerCase();
        Book book;

        try {
            if (extension.equals("epub")) {
                ParsedBook parsed = epubParser.parseRich(file.getInputStream());
                book = new Book(
                        parsed.getTitle(),
                        parsed.getAuthor(),
                        parsed.getPlainText(),
                        ensureUniqueSlug(SlugUtil.slugify(parsed.getTitle()), null));
                book.setFileType("EPUB");
                book.setContentHtml(parsed.getContentHtml());
                book.setChapterTitles(String.join("\n", parsed.getChapterTitles()));
                book.setChapterHtml(String.join(SimpleEpubParserService.chapterDelimiter(), parsed.getChapterHtml()));
            } else if (extension.equals("fb2")) {
                ParsedBook parsed = fb2Parser.parseRich(file.getInputStream());
                book = new Book(
                        parsed.getTitle(),
                        parsed.getAuthor(),
                        parsed.getPlainText(),
                        ensureUniqueSlug(SlugUtil.slugify(parsed.getTitle()), null));
                book.setFileType("FB2");
                book.setContentHtml(parsed.getContentHtml());
                book.setChapterTitles(String.join("\n", parsed.getChapterTitles()));
                book.setChapterHtml(String.join(SimpleEpubParserService.chapterDelimiter(), parsed.getChapterHtml()));
            } else {
                String title = getFileNameWithoutExtension(filename);
                book = new Book(
                        title,
                        "Unknown Author",
                        "Content not available for this file type. Please upload EPUB or FB2 files.",
                        ensureUniqueSlug(SlugUtil.slugify(title), null));
                book.setFileType(extension.toUpperCase());
            }

            book.setFileName(filename);
            book.setFileSize(file.getSize());

            return repository.save(book);

        } catch (Exception e) {
            throw new IOException("Failed to parse book file: " + e.getMessage(), e);
        }
    }

    public Page<Book> findAllBooks(Pageable pageable) {
        return repository.findAll(pageable);
    }

    public List<Book> findAllBooks() {
        return repository.findAll();
    }

    public Optional<Book> findBookById(Long id) {
        return repository.findById(id);
    }

    public Book findBookBySlug(String slug) {
        return repository.findBySlug(slug);
    }

    @Transactional
    public void deleteBook(Long id) {
        repository.deleteById(id);
    }

    @Transactional
    public Book updateBook(Long id, Book bookDetails) {
        Book book = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Book not found with id: " + id));

        if (bookDetails.getTitle() != null && !bookDetails.getTitle().isEmpty()) {
            book.setTitle(bookDetails.getTitle());
            book.setSlug(ensureUniqueSlug(SlugUtil.slugify(bookDetails.getTitle()), book.getId()));
        }

        if (bookDetails.getAuthor() != null && !bookDetails.getAuthor().isEmpty()) {
            book.setAuthor(bookDetails.getAuthor());
        }

        if (bookDetails.getContent() != null) {
            book.setContent(bookDetails.getContent());
        }

        if (bookDetails.getFileName() != null) {
            book.setFileName(bookDetails.getFileName());
        }

        book.setPublic(bookDetails.isPublic());

        return repository.save(book);
    }

    private String ensureUniqueSlug(String baseSlug, Long currentBookId) {
        String base = (baseSlug == null || baseSlug.isBlank()) ? "untitled" : baseSlug;
        String slug = base;
        int counter = 2;
        while (true) {
            Book existing = repository.findBySlug(slug);
            if (existing == null) {
                return slug;
            }
            if (currentBookId != null && existing.getId() != null && existing.getId().equals(currentBookId)) {
                return slug;
            }
            slug = base + "-" + counter;
            counter++;
        }
    }

    public List<Book> searchBooks(String query) {
        if (query == null || query.trim().isEmpty()) {
            return repository.findAll();
        }

        String searchTerm = query.toLowerCase();
        List<Book> allBooks = repository.findAll();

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
            return repository.findAll();
        }

        return repository.findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCase(query, query);
    }

    public List<Book> searchByTitle(String title) {
        if (title == null || title.trim().isEmpty()) {
            return repository.findAll();
        }
        return repository.findByTitleContainingIgnoreCase(title);
    }

    public List<Book> searchByAuthor(String author) {
        if (author == null || author.trim().isEmpty()) {
            return repository.findAll();
        }
        return repository.findByAuthorContainingIgnoreCase(author);
    }

    public List<Book> getRecentBooks(int limit) {
        Pageable pageable = PageRequest.of(0, limit);
        return repository.findAll(pageable).getContent();
    }

    public List<Book> getPublicRecentBooks(int limit) {
        Pageable pageable = PageRequest.of(0, limit);
        List<Book> allBooks = repository.findAll(pageable).getContent();
        return allBooks.stream()
                .filter(Book::isPublic)
                .toList();
    }

    public long countAllBooks() {
        return repository.count();
    }

    public long countPublicBooks() {
        List<Book> allBooks = repository.findAll();
        return allBooks.stream()
                .filter(Book::isPublic)
                .count();
    }

    private String getFileExtension(String filename) {
        if (filename == null)
            return "";
        int lastDot = filename.lastIndexOf('.');
        if (lastDot == -1)
            return "";
        return filename.substring(lastDot + 1);
    }

    private String getFileNameWithoutExtension(String filename) {
        if (filename == null)
            return "Untitled";
        int lastDot = filename.lastIndexOf('.');
        if (lastDot == -1)
            return filename;
        return filename.substring(0, lastDot);
    }
}