package com.dreammulk.service.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

// ─────────────────────────────────────────────────────────────────────────────
// FEED DTOs
// ─────────────────────────────────────────────────────────────────────────────

class FeedPostResponse {
    public Long id;
    public Long ownerId;
    public String ownerType;
    public String postType;
    public Map<String, String> content; // parsed from JSON {"en":"...","ar":"...","ku":"..."}
    public int likesCount;
    public int commentsCount;
    public int viewsCount;
    public List<String> imageUrls;
    public LocalDateTime createdAt;
}

class FeedCommentRequest {
    @NotNull public Long postId;
    @NotNull public Long userId;
    @NotBlank public String userType;
    @NotNull public Map<String, String> body; // {"en":"...","ar":"...","ku":"..."}
}

class FeedCommentResponse {
    public Long id;
    public Long postId;
    public Long userId;
    public String userType;
    public Map<String, String> body;
    public LocalDateTime createdAt;
}

class FeedLikeRequest {
    @NotNull public Long postId;
    @NotNull public Long userId;
    @NotBlank public String userType;
}

// ─────────────────────────────────────────────────────────────────────────────
// PROPERTY SEARCH DTOs
// ─────────────────────────────────────────────────────────────────────────────

class PropertySearchRequest {
    private String city;
    private String propertyType;
    private String listingType;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private Integer minBedrooms;
    private Integer minBathrooms;
    private Double minArea;
    private Double maxArea;
    private Boolean featured;
    private int page = 0;
    private int size = 20;
    private String sortBy = "createdAt"; // createdAt | price | views_count

    public String getCity() { return city; }
    public String getPropertyType() { return propertyType; }
    public String getListingType() { return listingType; }
    public BigDecimal getMinPrice() { return minPrice; }
    public BigDecimal getMaxPrice() { return maxPrice; }
    public Integer getMinBedrooms() { return minBedrooms; }
    public Integer getMinBathrooms() { return minBathrooms; }
    public Double getMinArea() { return minArea; }
    public Double getMaxArea() { return maxArea; }
    public Boolean getFeatured() { return featured; }
    public int getPage() { return page; }
    public int getSize() { return Math.min(size, 50); } // max 50 per page
    public String getSortBy() { return sortBy; }
}

class BoundingBoxRequest {
    @NotNull public Double minLat;
    @NotNull public Double maxLat;
    @NotNull public Double minLng;
    @NotNull public Double maxLng;
    public int page = 0;
    public int size = 50;
}

class PropertySummaryResponse {
    public Long id;
    public Map<String, String> title;
    public BigDecimal price;
    public String currency;
    public String propertyType;
    public String listingType;
    public String city;
    public String district;
    public Integer bedrooms;
    public Integer bathrooms;
    public Double area;
    public Double latitude;
    public Double longitude;
    public String thumbnailUrl; // first image
    public int viewsCount;
    public LocalDateTime createdAt;
}

// ─────────────────────────────────────────────────────────────────────────────
// IMPRESSION TRACKING DTOs
// ─────────────────────────────────────────────────────────────────────────────

class ImpressionRequest {
    @NotNull public Long propertyId;
    public Long userId;           // null for guests
    public String userType;       // "User" | "Agent" | "RealEstateOffice" | "guest"
    public String sessionId;      // Laravel session id for guests
    public String source;         // "feed" | "search" | "home" | "map" | "direct"
    public String ipAddress;
}

// ─────────────────────────────────────────────────────────────────────────────
// VERSION CHECK DTOs
// ─────────────────────────────────────────────────────────────────────────────

class VersionCheckRequest {
    @NotBlank public String currentVersion;  // e.g. "1.2.0"
    @NotBlank public String platform;        // "android" | "ios"
}

class VersionCheckResponse {
    public boolean forceUpdate;
    public boolean softUpdate;
    public String latestVersion;
    public Map<String, String> updateMessage; // {"en":"...","ar":"...","ku":"..."}
}

// ─────────────────────────────────────────────────────────────────────────────
// PAGINATED RESPONSE WRAPPER
// ─────────────────────────────────────────────────────────────────────────────

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
class PagedResponse<T> {
    private List<T> data;
    private int page;
    private int size;
    private long totalElements;
    private int totalPages;
    private boolean hasNext;
    private boolean hasPrevious;
}
