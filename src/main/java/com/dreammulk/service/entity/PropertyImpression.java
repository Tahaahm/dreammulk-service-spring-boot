package com.dreammulk.service.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "property_impressions")
@Data
@NoArgsConstructor
public class PropertyImpression {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "property_id", nullable = false)
    private Long propertyId;

    // null = guest
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "user_type")
    private String userType; // "User" | "Agent" | "RealEstateOffice" | "guest"

    // guest session ID from Laravel session()->getId()
    @Column(name = "session_id")
    private String sessionId;

    @Column(name = "source")
    private String source; // "feed" | "search" | "home" | "map" | "direct"

    @Column(name = "ip_address")
    private String ipAddress;

    @Column(name = "created_at")
    private LocalDateTime createdAt;
}
