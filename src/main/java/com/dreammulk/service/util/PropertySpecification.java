package com.dreammulk.service.util;

import com.dreammulk.service.dto.PropertySearchRequestFilter;
import com.dreammulk.service.entity.Property;
import jakarta.persistence.criteria.*;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/**
 * Dynamic property search filter using JPA Specifications.
 * Every filter is optional — only applied when the value is present.
 * This replaces messy if/else string-concatenated queries.
 */
public class PropertySpecification implements Specification<Property> {

    private final PropertySearchRequestFilter filter;

    public PropertySpecification(PropertySearchRequestFilter filter) {
        this.filter = filter;
    }

    @Override
    public Predicate toPredicate(Root<Property> root,
                                  CriteriaQuery<?> query,
                                  CriteriaBuilder cb) {

        List<Predicate> predicates = new ArrayList<>();

        // Always filter published only
        predicates.add(cb.isTrue(root.get("published")));

        // City filter (case-insensitive)
        if (filter.getCity() != null && !filter.getCity().isBlank()) {
            predicates.add(cb.equal(
                cb.lower(root.get("city")),
                filter.getCity().toLowerCase()
            ));
        }

        // Property type: house | apartment | land | villa | commercial
        if (filter.getPropertyType() != null && !filter.getPropertyType().isBlank()) {
            predicates.add(cb.equal(root.get("propertyType"), filter.getPropertyType()));
        }

        // Listing type: sale | rent
        if (filter.getListingType() != null && !filter.getListingType().isBlank()) {
            predicates.add(cb.equal(root.get("listingType"), filter.getListingType()));
        }

        // Price range
        if (filter.getMinPrice() != null) {
            predicates.add(cb.greaterThanOrEqualTo(root.get("price"), filter.getMinPrice()));
        }
        if (filter.getMaxPrice() != null) {
            predicates.add(cb.lessThanOrEqualTo(root.get("price"), filter.getMaxPrice()));
        }

        // Bedrooms
        if (filter.getMinBedrooms() != null) {
            predicates.add(cb.greaterThanOrEqualTo(root.get("bedrooms"), filter.getMinBedrooms()));
        }

        // Bathrooms
        if (filter.getMinBathrooms() != null) {
            predicates.add(cb.greaterThanOrEqualTo(root.get("bathrooms"), filter.getMinBathrooms()));
        }

        // Area range
        if (filter.getMinArea() != null) {
            predicates.add(cb.greaterThanOrEqualTo(root.get("area"), filter.getMinArea()));
        }
        if (filter.getMaxArea() != null) {
            predicates.add(cb.lessThanOrEqualTo(root.get("area"), filter.getMaxArea()));
        }

        // Featured only
        if (Boolean.TRUE.equals(filter.getFeatured())) {
            predicates.add(cb.isTrue(root.get("featured")));
        }

        // Avoid duplicate rows when joining images
        query.distinct(true);

        return cb.and(predicates.toArray(new Predicate[0]));
    }
}
