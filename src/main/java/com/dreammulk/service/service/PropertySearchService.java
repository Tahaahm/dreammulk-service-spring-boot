package com.dreammulk.service.service;

import com.dreammulk.service.dto.PropertySearchRequestFilter;
import com.dreammulk.service.entity.Property;
import com.dreammulk.service.exception.ResourceNotFoundException;
import com.dreammulk.service.repository.PropertyRepository;
import com.dreammulk.service.util.PropertySpecification;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PropertySearchService {

    private final PropertyRepository propertyRepository;
    private final ObjectMapper objectMapper;

    // ── Dynamic search ────────────────────────────────────────────────────────

    @Cacheable(value = "property-search", key = "#filter.toString()")
    public Map<String, Object> search(PropertySearchRequestFilter filter) {
        Sort sort = buildSort(filter.getSortBy());
        PageRequest pageable = PageRequest.of(filter.getPage(), filter.getSize(), sort);

        PropertySpecification spec = new PropertySpecification(filter);
        Page<Property> result = propertyRepository.findAll(spec, pageable);

        return buildPagedResponse(
            result.getContent().stream()
                .map(this::toPropertySummary)
                .collect(Collectors.toList()),
            result
        );
    }

    // ── Bounding box search (map draw-to-search) ─────────────────────────────

    public Map<String, Object> searchByBoundingBox(Double minLat, Double maxLat,
                                                     Double minLng, Double maxLng,
                                                     int page, int size) {
        PageRequest pageable = PageRequest.of(page, Math.min(size, 100),
            Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<Property> result = propertyRepository.findWithinBoundingBox(
            minLat, maxLat, minLng, maxLng, pageable);

        return buildPagedResponse(
            result.getContent().stream()
                .map(this::toPropertySummary)
                .collect(Collectors.toList()),
            result
        );
    }

    // ── Featured properties ───────────────────────────────────────────────────

    @Cacheable(value = "property-search", key = "'featured_' + #page")
    public Map<String, Object> getFeatured(int page) {
        PageRequest pageable = PageRequest.of(page, 20);
        Page<Property> result = propertyRepository.findFeaturedWithImages(pageable);

        return buildPagedResponse(
            result.getContent().stream()
                .map(this::toPropertySummary)
                .collect(Collectors.toList()),
            result
        );
    }

    // ── Properties by city ────────────────────────────────────────────────────

    @Cacheable(value = "property-search", key = "'city_' + #city + '_' + #page")
    public Map<String, Object> getByCity(String city, int page) {
        PageRequest pageable = PageRequest.of(page, 20,
            Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Property> result = propertyRepository.findByCityWithImages(city, pageable);

        return buildPagedResponse(
            result.getContent().stream()
                .map(this::toPropertySummary)
                .collect(Collectors.toList()),
            result
        );
    }

    // ── Single property ───────────────────────────────────────────────────────

    public Map<String, Object> getById(Long id) {
        Property p = propertyRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Property not found: " + id));
        return toPropertyDetail(p);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private Sort buildSort(String sortBy) {
        return switch (sortBy) {
            case "price_asc"  -> Sort.by(Sort.Direction.ASC, "price");
            case "price_desc" -> Sort.by(Sort.Direction.DESC, "price");
            case "views"      -> Sort.by(Sort.Direction.DESC, "viewsCount");
            default           -> Sort.by(Sort.Direction.DESC, "createdAt");
        };
    }

    private Map<String, Object> toPropertySummary(Property p) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", p.getId());
        map.put("title", parseMultilingual(p.getTitle()));
        map.put("price", p.getPrice());
        map.put("currency", p.getCurrency());
        map.put("propertyType", p.getPropertyType());
        map.put("listingType", p.getListingType());
        map.put("city", p.getCity());
        map.put("district", p.getDistrict());
        map.put("bedrooms", p.getBedrooms());
        map.put("bathrooms", p.getBathrooms());
        map.put("area", p.getArea());
        map.put("latitude", p.getLatitude());
        map.put("longitude", p.getLongitude());
        map.put("thumbnailUrl", p.getImages() != null && !p.getImages().isEmpty()
            ? p.getImages().get(0).getImageUrl() : null);
        map.put("viewsCount", p.getViewsCount());
        map.put("createdAt", p.getCreatedAt());
        return map;
    }

    private Map<String, Object> toPropertyDetail(Property p) {
        Map<String, Object> map = toPropertySummary(p);
        map.put("description", parseMultilingual(p.getDescription()));
        map.put("floor", p.getFloor());
        map.put("featured", p.getFeatured());
        map.put("ownerId", p.getOwnerId());
        map.put("ownerType", p.getOwnerType());
        map.put("imageUrls", p.getImages() == null ? List.of() :
            p.getImages().stream()
                .sorted((a, b) -> Integer.compare(a.getSortOrder(), b.getSortOrder()))
                .map(img -> img.getImageUrl())
                .collect(Collectors.toList()));
        return map;
    }

    private Map<String, String> parseMultilingual(String json) {
        if (json == null) return Map.of();
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, String>>() {});
        } catch (Exception e) {
            return Map.of("en", json, "ar", json, "ku", json);
        }
    }

    private Map<String, Object> buildPagedResponse(List<?> data, Page<?> page) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("data", data);
        response.put("page", page.getNumber());
        response.put("size", page.getSize());
        response.put("totalElements", page.getTotalElements());
        response.put("totalPages", page.getTotalPages());
        response.put("hasNext", page.hasNext());
        response.put("hasPrevious", page.hasPrevious());
        return response;
    }
}
