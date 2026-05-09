package com.dreammulk.service.controller;

import com.dreammulk.service.service.SitemapService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Sitemap Controller — PUBLIC (no API key needed)
 *
 * Submit these URLs to Google Search Console:
 *
 * GET /api/v1/sitemap        → full XML sitemap (all published properties)
 * GET /api/v1/sitemap/index  → sitemap index file
 *
 * Add to nginx config to serve at /sitemap.xml:
 * location /sitemap.xml {
 *     proxy_pass http://localhost:9090/api/v1/sitemap;
 * }
 */
@RestController
@RequestMapping("/sitemap")
@RequiredArgsConstructor
public class SitemapController {

    private final SitemapService sitemapService;

    @GetMapping(produces = MediaType.APPLICATION_XML_VALUE)
    public ResponseEntity<String> getSitemap() {
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_XML)
            .body(sitemapService.generateSitemap());
    }

    @GetMapping(value = "/index", produces = MediaType.APPLICATION_XML_VALUE)
    public ResponseEntity<String> getSitemapIndex() {
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_XML)
            .body(sitemapService.generateSitemapIndex());
    }
}
