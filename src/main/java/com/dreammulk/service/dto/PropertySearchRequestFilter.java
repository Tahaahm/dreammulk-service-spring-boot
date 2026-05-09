package com.dreammulk.service.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class PropertySearchRequestFilter {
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
    private String sortBy = "createdAt";

    public int getSize() { return Math.min(size, 50); }
}
