package com.example.booksearch.util;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

public class SlugUtil {

    private static final Pattern NONLATIN = Pattern.compile("[^\\w-]");
    private static final Pattern WHITESPACE = Pattern.compile("[\\s]");
    private static final Pattern EDGES_DASHES = Pattern.compile("(^-|-$)");

    public static String slugify(String input) {
        if (input == null || input.trim().isEmpty()) {
            return "untitled";
        }

        // Простейшая транслитерация кириллицы -> латиница (без внешних зависимостей)
        String transliterated = transliterateCyrillic(input);

        String normalized = Normalizer.normalize(transliterated, Normalizer.Form.NFD);
        normalized = normalized.replaceAll("[^\\p{ASCII}]", "");
        normalized = WHITESPACE.matcher(normalized).replaceAll("-");
        normalized = NONLATIN.matcher(normalized).replaceAll("");
        normalized = EDGES_DASHES.matcher(normalized).replaceAll("");

        String slug = normalized.toLowerCase(Locale.ENGLISH);
        if (slug.isBlank()) {
            // Фолбэк, если после нормализации всё исчезло
            slug = "book-" + Integer.toHexString(input.hashCode());
        }
        return slug;
    }

    private static String transliterateCyrillic(String input) {
        StringBuilder sb = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); i++) {
            char ch = input.charAt(i);
            sb.append(mapCyrillic(ch));
        }
        return sb.toString();
    }

    private static String mapCyrillic(char ch) {
        return switch (ch) {
            case 'А', 'а' -> "a";
            case 'Б', 'б' -> "b";
            case 'В', 'в' -> "v";
            case 'Г', 'г' -> "g";
            case 'Д', 'д' -> "d";
            case 'Е', 'е' -> "e";
            case 'Ё', 'ё' -> "e";
            case 'Ж', 'ж' -> "zh";
            case 'З', 'з' -> "z";
            case 'И', 'и' -> "i";
            case 'Й', 'й' -> "i";
            case 'К', 'к' -> "k";
            case 'Л', 'л' -> "l";
            case 'М', 'м' -> "m";
            case 'Н', 'н' -> "n";
            case 'О', 'о' -> "o";
            case 'П', 'п' -> "p";
            case 'Р', 'р' -> "r";
            case 'С', 'с' -> "s";
            case 'Т', 'т' -> "t";
            case 'У', 'у' -> "u";
            case 'Ф', 'ф' -> "f";
            case 'Х', 'х' -> "h";
            case 'Ц', 'ц' -> "ts";
            case 'Ч', 'ч' -> "ch";
            case 'Ш', 'ш' -> "sh";
            case 'Щ', 'щ' -> "sch";
            case 'Ъ', 'ъ' -> "";
            case 'Ы', 'ы' -> "y";
            case 'Ь', 'ь' -> "";
            case 'Э', 'э' -> "e";
            case 'Ю', 'ю' -> "yu";
            case 'Я', 'я' -> "ya";
            default -> String.valueOf(ch);
        };
    }
}