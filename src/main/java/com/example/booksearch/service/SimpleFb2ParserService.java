package com.example.booksearch.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Entities;
import org.jsoup.safety.Safelist;
import org.springframework.stereotype.Service;

@Service
public class SimpleFb2ParserService {

    private static final Pattern XML_ENCODING = Pattern.compile("<\\?xml[^>]+encoding=\"([^\"]+)\"",
            Pattern.CASE_INSENSITIVE);

    public ParsedBook parseRich(InputStream inputStream) throws IOException {
        byte[] bytes = readAllBytes(inputStream);
        Charset cs = guessCharset(bytes);
        String xmlContent = new String(bytes, cs);

        ParsedBook parsed = new ParsedBook();
        parsed.setTitle("Unknown Title");
        parsed.setAuthor("Unknown Author");

        Document doc;
        try {
            doc = Jsoup.parse(xmlContent, "", org.jsoup.parser.Parser.xmlParser());
        } catch (Exception e) {
            parsed.setPlainText(stripTags(xmlContent));
            parsed.setContentHtml("<p>Не удалось распарсить FB2 корректно.</p>");
            return parsed;
        }

        // --- Метаданные ---
        Element titleEl = doc.selectFirst("description title-info book-title");
        if (titleEl != null) {
            parsed.setTitle(titleEl.text());
        }

        String firstName = doc.selectFirst("description title-info author first-name") != null
                ? doc.selectFirst("description title-info author first-name").text()
                : "";
        String lastName = doc.selectFirst("description title-info author last-name") != null
                ? doc.selectFirst("description title-info author last-name").text()
                : "";

        String author = (firstName + " " + lastName).trim();
        if (!author.isBlank()) {
            parsed.setAuthor(author);
        }

        StringBuilder plain = new StringBuilder();
        StringBuilder html = new StringBuilder();

        Element body = doc.selectFirst("body");
        if (body != null) {
            int chapterIdx = 1;
            for (Element section : body.select("> section")) {
                String chapterTitle = extractSectionTitle(section, chapterIdx);
                String chapterHtml = sectionToHtml(section);

                parsed.addChapter(chapterTitle, chapterHtml);

                String text = section.text().trim();
                if (!text.isEmpty()) {
                    plain.append(text).append("\n\n");
                }

                html.append("<section class='chapter'>")
                        .append("<h2>")
                        .append(Entities.escape(chapterTitle))
                        .append("</h2>")
                        .append(chapterHtml)
                        .append("</section>");

                chapterIdx++;
            }
        }

        // Фолбэк — если главы не найдены
        if (parsed.getChapterTitles().isEmpty()) {
            String fallback = doc.select("body p").text().trim();
            if (!fallback.isBlank()) {
                parsed.addChapter("Текст",
                        "<p>" + Entities.escape(fallback) + "</p>");
                plain.append(fallback);
                html.append("<p>")
                        .append(Entities.escape(fallback))
                        .append("</p>");
            }
        }

        parsed.setPlainText(
                plain.toString().isBlank()
                        ? stripTags(xmlContent)
                        : plain.toString());

        parsed.setContentHtml(
                Jsoup.clean(html.toString(), Safelist.relaxed()));

        return parsed;
    }

    public BookMetadata parse(InputStream inputStream) throws Exception {
        ParsedBook rich = parseRich(inputStream);
        BookMetadata md = new BookMetadata();
        md.setTitle(rich.getTitle());
        md.setAuthor(rich.getAuthor());
        md.setContent(rich.getPlainText());
        return md;
    }

    private String extractSectionTitle(Element section, int idx) {
        Element titleEl = section.selectFirst("> title");
        if (titleEl == null) {
            titleEl = section.selectFirst("title");
        }
        if (titleEl != null) {
            String t = titleEl.text().trim();
            if (!t.isBlank()) {
                return t;
            }
        }
        return "Chapter " + idx;
    }

    private String sectionToHtml(Element section) {
        StringBuilder sb = new StringBuilder();
        for (Element p : section.select("> p")) {
            String txt = p.text().trim();
            if (!txt.isEmpty()) {
                sb.append("<p>")
                        .append(Entities.escape(txt))
                        .append("</p>");
            }
        }
        return sb.toString();
    }

    private byte[] readAllBytes(InputStream in) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int len;
        while ((len = in.read(buffer)) > 0) {
            baos.write(buffer, 0, len);
        }
        return baos.toByteArray();
    }

    private Charset guessCharset(byte[] bytes) {
        String head = new String(
                bytes,
                0,
                Math.min(bytes.length, 1024),
                StandardCharsets.ISO_8859_1);
        Matcher m = XML_ENCODING.matcher(head);
        if (m.find()) {
            try {
                return Charset.forName(m.group(1).trim());
            } catch (Exception ignored) {
            }
        }
        return StandardCharsets.UTF_8;
    }

    private String stripTags(String xml) {
        return xml
                .replaceAll("<[^>]+>", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    public static class BookMetadata {
        private String title;
        private String author;
        private String content;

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

        public String getContent() {
            return content;
        }

        public void setContent(String content) {
            this.content = content;
        }
    }
}
