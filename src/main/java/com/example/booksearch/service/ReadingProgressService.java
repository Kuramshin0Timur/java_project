package com.example.booksearch.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.booksearch.model.Book;
import com.example.booksearch.model.ReadingProgress;
import com.example.booksearch.model.User;
import com.example.booksearch.repository.ReadingProgressRepository;

@Service
public class ReadingProgressService {

    private final ReadingProgressRepository repository;

    public ReadingProgressService(ReadingProgressRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public ReadingProgress getOrCreateProgress(User user, Book book) {
        Optional<ReadingProgress> existing = repository.findByUserAndBook(user, book);

        return existing.orElseGet(() -> {
            ReadingProgress progress = new ReadingProgress();
            progress.setUser(user);
            progress.setBook(book);
            progress.setCurrentPage(1);
            progress.setTotalPages(calculateTotalPages(book));
            progress.setPercentage(0.0);
            return repository.save(progress);
        });
    }

    @Transactional
    public ReadingProgress updateProgress(User user, Book book, int currentPage) {
        ReadingProgress progress = getOrCreateProgress(user, book);
        progress.setCurrentPage(currentPage);

        if (progress.getTotalPages() > 0) {
            progress.setPercentage((currentPage * 100.0) / progress.getTotalPages());
        }

        return repository.save(progress);
    }

    public List<ReadingProgress> getRecentProgress(User user, int limit) {
        return repository.findByUserOrderByLastReadAtDesc(user)
                .stream()
                .limit(limit)
                .toList();
    }

    private int calculateTotalPages(Book book) {
        if (book == null) {
            return 1;
        }
        int chapters = book.getChapterCount();
        if (chapters > 0) {
            return chapters;
        }
        String content = book.getContent();
        if (content == null || content.isEmpty()) {
            return 1;
        }
        // Фолбэк: приблизительно 1000 символов на страницу
        return Math.max(1, (int) Math.ceil(content.length() / 1000.0));
    }
}