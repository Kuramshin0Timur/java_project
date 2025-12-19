package com.example.booksearch.controller;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice(annotations = Controller.class)
public class SeoControllerAdvice {

    @ModelAttribute("canonicalUrl")
    public String canonicalUrl(HttpServletRequest request) {
        StringBuilder sb = new StringBuilder();
        String scheme = request.getHeader("X-Forwarded-Proto");
        if (scheme == null) {
            scheme = request.getScheme();
        }
        sb.append(scheme).append("://").append(request.getServerName());

        int port = request.getServerPort();
        if (("http".equalsIgnoreCase(scheme) && port != 80) || ("https".equalsIgnoreCase(scheme) && port != 443)) {
            sb.append(":").append(port);
        }

        sb.append(request.getRequestURI());
        return sb.toString();
    }
}
