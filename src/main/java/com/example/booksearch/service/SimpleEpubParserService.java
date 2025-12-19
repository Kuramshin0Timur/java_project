package com.example.booksearch.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Entities;
import org.jsoup.safety.Safelist;
import org.springframework.stereotype.Service;

@Service
public class SimpleEpubParserService {

    private static final String CHAPTER_DELIM = "\n<!--CHAPTER_DELIM-->\n";

    private static final Pattern META_CHARSET = Pattern.compile("<meta[^>]+charset=\"?([A-Za-z0-9_\\-]+)\"?",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern XML_ENCODING = Pattern.compile("<\\?xml[^>]+encoding=\"([^\"]+)\"",
            Pattern.CASE_INSENSITIVE);

    public ParsedBook parseRich(InputStream inputStream) throws IOException {
        ParsedBook parsed = new ParsedBook();
        parsed.setTitle("Unknown Title");
        parsed.setAuthor("Unknown Author");

        StringBuilder plain = new StringBuilder();
        StringBuilder allHtml = new StringBuilder();

        try (ZipInputStream zis = new ZipInputStream(inputStream)) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                String name = entry.getName().toLowerCase();

                // OPF metadata
                if (name.endsWith(".opf") || name.contains("content.opf")) {
                    byte[] opfBytes = readZipEntryBytes(zis);
                    String opfContent = decode(opfBytes, StandardCharsets.UTF_8);
                    parseMetadata(opfContent, parsed);
                }

                // XHTML / HTML chapters
                if (name.endsWith(".html") || name.endsWith(".xhtml") || name.endsWith(".htm")) {
                    byte[] htmlBytes = readZipEntryBytes(zis);
                    String html = decode(htmlBytes, guessCharset(htmlBytes));

                    Document doc = Jsoup.parse(html);
                    String chapterTitle = extractChapterTitle(doc, parsed.getChapterTitles().size() + 1);
                    String sanitized = sanitizeForReader(doc);

                    parsed.addChapter(chapterTitle, sanitized);

                    String text = doc.text().trim();
                    if (!text.isEmpty()) {
                        plain.append(text).append("\n\n");
                    }

                    allHtml.append("<section class='chapter'>")
                            .append("<h2>")
                            .append(Entities.escape(chapterTitle))
                            .append("</h2>")
                            .append(sanitized)
                            .append("</section>")
                            .append(CHAPTER_DELIM);
                }

                zis.closeEntry();
            }
        }

        // Fallback title
        if ((parsed.getTitle() == null
                || parsed.getTitle().isBlank()
                || "Unknown Title".equals(parsed.getTitle()))
                && plain.length() > 0) {

            String first = plain.toString().split("\\n\\n")[0];
            parsed.setTitle(
                    first.length() > 120 ? first.substring(0, 120) + "..." : first);
        }

        parsed.setPlainText(plain.toString());
        parsed.setContentHtml(allHtml.toString());
        return parsed;
    }

    public BookMetadata parse(InputStream inputStream) throws IOException {
        ParsedBook rich = parseRich(inputStream);
        BookMetadata md = new BookMetadata();
        md.setTitle(rich.getTitle());
        md.setAuthor(rich.getAuthor());
        md.setContent(rich.getPlainText());
        return md;
    }

    public static String chapterDelimiter() {
        return CHAPTER_DELIM;
    }

    private byte[] readZipEntryBytes(ZipInputStream zis) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int len;
        while ((len = zis.read(buffer)) > 0) {
            baos.write(buffer, 0, len);
        }
        return baos.toByteArray();
    }

    private Charset guessCharset(byte[] bytes) {
        String head = new String(bytes, 0, Math.min(bytes.length, 4096), StandardCharsets.ISO_8859_1);

        Matcher m1 = META_CHARSET.matcher(head);
        if (m1.find()) {
            return safeCharset(m1.group(1));
        }

        Matcher m2 = XML_ENCODING.matcher(head);
        if (m2.find()) {
            return safeCharset(m2.group(1));
        }

        return StandardCharsets.UTF_8;
    }

    private Charset safeCharset(String name) {
        try {
            return Charset.forName(name.trim());
        } catch (Exception e) {
            return StandardCharsets.UTF_8;
        }
    }

    private String decode(byte[] bytes, Charset charset) {
        try {
            return new String(bytes, charset);
        } catch (Exception e) {
            return new String(bytes, StandardCharsets.UTF_8);
        }
    }

    private void parseMetadata(String opfContent, ParsedBook parsed) {
        try {
            Document doc = Jsoup.parse(opfContent, "", org.jsoup.parser.Parser.xmlParser());

            var titles = doc.select("title, dc|title");
            if (!titles.isEmpty()) {
                parsed.setTitle(titles.first().text());
            }

            var creators = doc.select("creator, dc|creator");
            if (!creators.isEmpty()) {
                parsed.setAuthor(creators.first().text());
            }
        } catch (Exception ignored) {
        }
    }

    private String extractChapterTitle(Document doc, int idx) {
        String title = doc.title();
        if (title == null || title.isBlank()) {
            var heading = doc.selectFirst("h1, h2");
            if (heading != null) {
                title = heading.text();
            }
        }
        if (title == null || title.isBlank()) {
            title = "Chapter " + idx;
        }
        return title;
    }

    private String sanitizeForReader(Document doc) {
        String bodyHtml = doc.body() != null ? doc.body().html() : doc.html();
        return Jsoup.clean(bodyHtml, Safelist.relaxed());
    }

    public List<String> extractChapters(InputStream inputStream) throws IOException {
        ParsedBook rich = parseRich(inputStream);
        return rich.getChapterTitles();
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
