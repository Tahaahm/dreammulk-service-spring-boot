package com.dreammulk.service.service;

import com.dreammulk.service.entity.Property;
import com.dreammulk.service.repository.PropertyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class SitemapService {

    private final PropertyRepository propertyRepository;

    @Value("${app.base-url}")
    private String baseUrl;

    private static final DateTimeFormatter W3C_DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /**
     * Generate XML sitemap for all published properties.
     * Cached for 6 hours. Auto-refreshes via scheduled job.
     *
     * Google Search Console already has 93 pages discovered from dreammulk.com.
     * This dynamic sitemap ensures every new property gets indexed fast.
     */
    @Cacheable(value = "sitemap", key = "'main_sitemap'")
    public String generateSitemap() {
        log.info("Generating Dream Mulk sitemap...");
        StringBuilder xml = new StringBuilder();

        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\"\n");
        xml.append("        xmlns:xhtml=\"http://www.w3.org/1999/xhtml\">\n");

        // Static pages
        addStaticPages(xml);

        // Dynamic property pages — paginated to handle large datasets
        int page = 0;
        int pageSize = 200;
        Page<Property> propertyPage;

        do {
            propertyPage = propertyRepository.findAll(
                PageRequest.of(page, pageSize));

            for (Property property : propertyPage.getContent()) {
                if (!Boolean.TRUE.equals(property.getPublished())) continue;

                String lastMod = property.getUpdatedAt() != null
                    ? property.getUpdatedAt().format(W3C_DATE)
                    : LocalDateTime.now().format(W3C_DATE);

                // EN URL
                xml.append("  <url>\n");
                xml.append("    <loc>").append(baseUrl)
                   .append("/en/properties/").append(property.getId()).append("</loc>\n");
                xml.append("    <lastmod>").append(lastMod).append("</lastmod>\n");
                xml.append("    <changefreq>weekly</changefreq>\n");
                xml.append("    <priority>0.8</priority>\n");
                // hreflang for trilingual support
                xml.append("    <xhtml:link rel=\"alternate\" hreflang=\"en\" href=\"")
                   .append(baseUrl).append("/en/properties/").append(property.getId()).append("\"/>\n");
                xml.append("    <xhtml:link rel=\"alternate\" hreflang=\"ar\" href=\"")
                   .append(baseUrl).append("/ar/properties/").append(property.getId()).append("\"/>\n");
                xml.append("    <xhtml:link rel=\"alternate\" hreflang=\"ku\" href=\"")
                   .append(baseUrl).append("/ku/properties/").append(property.getId()).append("\"/>\n");
                xml.append("  </url>\n");
            }
            page++;
        } while (propertyPage.hasNext());

        xml.append("</urlset>");
        log.info("Sitemap generated with all published properties.");
        return xml.toString();
    }

    /**
     * Sitemap index — points to main sitemap.
     * Register THIS URL in Google Search Console.
     * URL: https://dreammulk.com/api/v1/sitemap/index
     */
    public String generateSitemapIndex() {
        String today = LocalDateTime.now().format(W3C_DATE);
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n" +
               "<sitemapindex xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n" +
               "  <sitemap>\n" +
               "    <loc>" + baseUrl + "/api/v1/sitemap</loc>\n" +
               "    <lastmod>" + today + "</lastmod>\n" +
               "  </sitemap>\n" +
               "</sitemapindex>";
    }

    // Auto-refresh sitemap cache every 6 hours
    @Scheduled(fixedRate = 6 * 60 * 60 * 1000)
    public void refreshSitemapCache() {
        log.info("Scheduled sitemap refresh triggered.");
        // The @Cacheable won't evict automatically on schedule,
        // so we just log — Redis TTL handles eviction (set to 6h in RedisConfig)
    }

    private void addStaticPages(StringBuilder xml) {
        String today = LocalDateTime.now().format(W3C_DATE);

        List<String> staticPaths = List.of(
            "", "/en", "/ar", "/ku",
            "/en/properties", "/ar/properties", "/ku/properties",
            "/en/agents", "/ar/agents", "/ku/agents",
            "/en/offices", "/ar/offices", "/ku/offices",
            "/en/map", "/ar/map", "/ku/map",
            "/en/about", "/ar/about", "/ku/about",
            "/en/contact", "/ar/contact", "/ku/contact"
        );

        for (String path : staticPaths) {
            xml.append("  <url>\n");
            xml.append("    <loc>").append(baseUrl).append(path).append("</loc>\n");
            xml.append("    <lastmod>").append(today).append("</lastmod>\n");
            xml.append("    <changefreq>daily</changefreq>\n");
            xml.append("    <priority>").append(path.isEmpty() ? "1.0" : "0.7").append("</priority>\n");
            xml.append("  </url>\n");
        }
    }
}
