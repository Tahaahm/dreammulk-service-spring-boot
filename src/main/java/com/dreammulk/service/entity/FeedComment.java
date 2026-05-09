package com.dreammulk.service.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "feed_comments")
@Data
@NoArgsConstructor
public class FeedComment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "feed_post_id")
    private FeedPost feedPost;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "user_type")
    private String userType; // "User" | "Agent" | "RealEstateOffice"

    // multilingual comment body: {"en":"...","ar":"...","ku":"..."}
    @Column(name = "body", columnDefinition = "JSON")
    private String body;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
