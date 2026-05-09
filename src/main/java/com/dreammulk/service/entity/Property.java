package com.dreammulk.service.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "properties")
@Data
@NoArgsConstructor
public class Property {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // multilingual: {"en":"...","ar":"...","ku":"..."}
    @Column(name = "title", columnDefinition = "JSON")
    private String title;

    @Column(name = "description", columnDefinition = "JSON")
    private String description;

    @Column(name = "price")
    private BigDecimal price;

    @Column(name = "currency")
    private String currency; // "USD" | "IQD"

    @Column(name = "property_type")
    private String propertyType; // house, apartment, land, villa, commercial

    @Column(name = "listing_type")
    private String listingType; // sale, rent

    @Column(name = "area")
    private Double area;

    @Column(name = "bedrooms")
    private Integer bedrooms;

    @Column(name = "bathrooms")
    private Integer bathrooms;

    @Column(name = "floor")
    private Integer floor;

    @Column(name = "city")
    private String city; // Erbil | Sulaymaniyah | Duhok | Kirkuk | Garmian

    @Column(name = "district")
    private String district;

    @Column(name = "latitude")
    private Double latitude;

    @Column(name = "longitude")
    private Double longitude;

    @Column(name = "owner_id")
    private Long ownerId;

    @Column(name = "owner_type")
    private String ownerType; // "Agent" | "RealEstateOffice"

    @Column(name = "published")
    private Boolean published = false;

    @Column(name = "featured")
    private Boolean featured = false;

    @Column(name = "views_count")
    private Integer viewsCount = 0;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "property", fetch = FetchType.LAZY)
    private List<PropertyImage> images;
}
