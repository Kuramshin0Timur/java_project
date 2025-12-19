package com.example.booksearch.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "books")
public class Book {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String author;

    @Column(unique = true, nullable = false)
    private String slug;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String content;

    /**
     * HTML для ридера (санитизированный, без скриптов).
     * Используется для SSR-рендеринга и навигации по главам.
     */
    @Lob
    @Column(name = "content_html", columnDefinition = "TEXT")
    private String contentHtml;

    /**
     * Список заголовков глав, сериализованный в одну строку.
     * Формат: каждая глава на новой строке.
     */
    @Lob
    @Column(name = "chapter_titles", columnDefinition = "TEXT")
    private String chapterTitles;


    @Lob
    @Column(name = "chapter_html", columnDefinition = "TEXT")
    private String chapterHtml;

    @Column(name = "file_name")
    private String fileName;

    @Column(name = "file_size")
    private Long fileSize;

    @Column(name = "file_type")
    private String fileType;

    @Column(name = "uploaded_at")
    private LocalDateTime uploadedAt;

    @Column(name = "is_public")
    private boolean isPublic = true;

    @PrePersist
    protected void onCreate() {
        uploadedAt = LocalDateTime.now();
    }

    public Book() {
    }

    public Book(String title, String author, String content, String slug) {
        this.title = title;
        this.author = author;
        this.content = content;
        this.slug = slug;
        this.uploadedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getContentHtml() {
        return contentHtml;
    }

    public void setContentHtml(String contentHtml) {
        this.contentHtml = contentHtml;
    }

    public String getChapterTitles() {
        return chapterTitles;
    }

    public void setChapterTitles(String chapterTitles) {
        this.chapterTitles = chapterTitles;
    }

    public String getChapterHtml() {
        return chapterHtml;
    }

    public void setChapterHtml(String chapterHtml) {
        this.chapterHtml = chapterHtml;
    }

    public int getChapterCount() {
        if (chapterTitles == null || chapterTitles.isBlank()) {
            return 0;
        }
        return (int) chapterTitles.lines().count();
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public Long getFileSize() {
        return fileSize;
    }

    public void setFileSize(Long fileSize) {
        this.fileSize = fileSize;
    }

    public String getFileType() {
        return fileType;
    }

    public void setFileType(String fileType) {
        this.fileType = fileType;
    }

    public LocalDateTime getUploadedAt() {
        return uploadedAt;
    }

    public void setUploadedAt(LocalDateTime uploadedAt) {
        this.uploadedAt = uploadedAt;
    }

    public boolean isPublic() {
        return isPublic;
    }

    public void setPublic(boolean isPublic) {
        this.isPublic = isPublic;
    }
}