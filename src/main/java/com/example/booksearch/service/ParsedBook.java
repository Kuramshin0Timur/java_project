package com.example.booksearch.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;


public class ParsedBook {

    private String title;
    private String author;

    private String plainText;
    private String contentHtml;

    private final List<String> chapterTitles = new ArrayList<>();
    private final List<String> chapterHtml = new ArrayList<>();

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

    public String getPlainText() {
        return plainText;
    }

    public void setPlainText(String plainText) {
        this.plainText = plainText;
    }

    public String getContentHtml() {
        return contentHtml;
    }

    public void setContentHtml(String contentHtml) {
        this.contentHtml = contentHtml;
    }

    public List<String> getChapterTitles() {
        return Collections.unmodifiableList(chapterTitles);
    }

    public List<String> getChapterHtml() {
        return Collections.unmodifiableList(chapterHtml);
    }

    public void addChapter(String title, String html) {
        this.chapterTitles.add(title);
        this.chapterHtml.add(html);
    }
}
