package com.example.booksearch.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.booksearch.model.Book;
import com.example.booksearch.model.ReadingProgress;
import com.example.booksearch.model.User;

public interface ReadingProgressRepository extends JpaRepository<ReadingProgress, Long> {
    Optional<ReadingProgress> findByUserAndBook(User user, Book book);

    List<ReadingProgress> findByUserOrderByLastReadAtDesc(User user);
}