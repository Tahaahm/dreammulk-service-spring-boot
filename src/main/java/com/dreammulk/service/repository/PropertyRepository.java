package com.dreammulk.service.repository;

import com.dreammulk.service.entity.Property;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;

@Repository
public interface PropertyRepository extends JpaRepository<Property, Long>,
        JpaSpecificationExecutor<Property> {

    // Full property search with all filters — uses JpaSpecification for dynamic queries
    // See PropertySpecification.java

    // Featured properties with images
    @Query("SELECT DISTINCT p FROM Property p " +
           "LEFT JOIN FETCH p.images " +
           "WHERE p.published = true AND p.featured = true " +
           "ORDER BY p.createdAt DESC")
    Page<Property> findFeaturedWithImages(Pageable pageable);

    // Properties by city
    @Query("SELECT DISTINCT p FROM Property p " +
           "LEFT JOIN FETCH p.images " +
           "WHERE p.published = true AND LOWER(p.city) = LOWER(:city) " +
           "ORDER BY p.createdAt DESC")
    Page<Property> findByCityWithImages(@Param("city") String city, Pageable pageable);

    // Map bounding box search — for MapLibre draw-to-search
    @Query("SELECT p FROM Property p " +
           "WHERE p.published = true " +
           "AND p.latitude BETWEEN :minLat AND :maxLat " +
           "AND p.longitude BETWEEN :minLng AND :maxLng")
    Page<Property> findWithinBoundingBox(
        @Param("minLat") Double minLat,
        @Param("maxLat") Double maxLat,
        @Param("minLng") Double minLng,
        @Param("maxLng") Double maxLng,
        Pageable pageable);

    // Increment views
    @Modifying
    @Query("UPDATE Property p SET p.viewsCount = p.viewsCount + 1 WHERE p.id = :id")
    void incrementViews(@Param("id") Long id);

    // Sitemap — get all published property IDs and update timestamps
    @Query("SELECT p.id FROM Property p WHERE p.published = true ORDER BY p.updatedAt DESC")
    Page<Long> findAllPublishedIds(Pageable pageable);
}
