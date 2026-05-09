package com.dreammulk.service.controller;

import com.dreammulk.service.dto.PropertySearchRequestFilter;
import com.dreammulk.service.service.ImpressionService;
import com.dreammulk.service.service.PropertySearchService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Property Search Controller
 *
 * GET  /api/v1/properties/search             → dynamic search with filters
 * GET  /api/v1/properties/featured           → featured properties
 * GET  /api/v1/properties/city/{city}        → properties by city
 * GET  /api/v1/properties/map/bbox           → bounding box (draw-to-search)
 * GET  /api/v1/properties/{id}               → single property detail
 * POST /api/v1/properties/{id}/impression    → track a view
 * GET  /api/v1/properties/{id}/stats         → impression stats
 * GET  /api/v1/properties/trending           → top viewed last 30 days
 */
@RestController
@RequestMapping("/properties")
@RequiredArgsConstructor
public class PropertyController {

    private final PropertySearchService propertySearchService;
    private final ImpressionService impressionService;

    // ── Dynamic search ────────────────────────────────────────────────────────

    @GetMapping("/search")
    public ResponseEntity<Map<String, Object>> search(
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String propertyType,
            @RequestParam(required = false) String listingType,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) Integer minBedrooms,
            @RequestParam(required = false) Integer minBathrooms,
            @RequestParam(required = false) Double minArea,
            @RequestParam(required = false) Double maxArea,
            @RequestParam(required = false) Boolean featured,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy) {

        PropertySearchRequestFilter filter = new PropertySearchRequestFilter();
        filter.setCity(city);
        filter.setPropertyType(propertyType);
        filter.setListingType(listingType);
        filter.setMinPrice(minPrice);
        filter.setMaxPrice(maxPrice);
        filter.setMinBedrooms(minBedrooms);
        filter.setMinBathrooms(minBathrooms);
        filter.setMinArea(minArea);
        filter.setMaxArea(maxArea);
        filter.setFeatured(featured);
        filter.setPage(page);
        filter.setSize(size);
        filter.setSortBy(sortBy);

        return ResponseEntity.ok(propertySearchService.search(filter));
    }

    // ── Featured ──────────────────────────────────────────────────────────────

    @GetMapping("/featured")
    public ResponseEntity<Map<String, Object>> getFeatured(
            @RequestParam(defaultValue = "0") int page) {
        return ResponseEntity.ok(propertySearchService.getFeatured(page));
    }

    // ── By city ───────────────────────────────────────────────────────────────

    @GetMapping("/city/{city}")
    public ResponseEntity<Map<String, Object>> getByCity(
            @PathVariable String city,
            @RequestParam(defaultValue = "0") int page) {
        return ResponseEntity.ok(propertySearchService.getByCity(city, page));
    }

    // ── Bounding box (MapLibre draw-to-search) ────────────────────────────────

    @GetMapping("/map/bbox")
    public ResponseEntity<Map<String, Object>> searchByBoundingBox(
            @RequestParam Double minLat,
            @RequestParam Double maxLat,
            @RequestParam Double minLng,
            @RequestParam Double maxLng,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(
            propertySearchService.searchByBoundingBox(minLat, maxLat, minLng, maxLng, page, size));
    }

    // ── Single property ───────────────────────────────────────────────────────

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(propertySearchService.getById(id));
    }

    // ── Impression tracking ───────────────────────────────────────────────────

    @PostMapping("/{id}/impression")
    public ResponseEntity<Map<String, Object>> trackImpression(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, Object> body,
            HttpServletRequest request) {

        Long userId       = body != null && body.get("userId") != null
            ? Long.parseLong(body.get("userId").toString()) : null;
        String userType   = body != null ? (String) body.get("userType") : "guest";
        String sessionId  = body != null ? (String) body.get("sessionId") : null;
        String source     = body != null ? (String) body.get("source") : "direct";
        String ip         = request.getRemoteAddr();

        // Fire and forget — async
        impressionService.trackPropertyView(id, userId, userType, sessionId, source, ip);

        return ResponseEntity.ok(Map.of("tracked", true, "propertyId", id));
    }

    // ── Stats ─────────────────────────────────────────────────────────────────

    @GetMapping("/{id}/stats")
    public ResponseEntity<Map<String, Object>> getStats(@PathVariable Long id) {
        return ResponseEntity.ok(impressionService.getPropertyStats(id));
    }

    // ── Trending ──────────────────────────────────────────────────────────────

    @GetMapping("/trending")
    public ResponseEntity<List<Map<String, Object>>> getTrending(
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(impressionService.getTopViewedProperties(limit));
    }
}
