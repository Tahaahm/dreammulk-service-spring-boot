package com.dreammulk.service.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "feed_posts")
@Data
@NoArgsConstructor
public class FeedPost {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // owner can be a user, agent, or office
    @Column(name = "owner_id", nullable = false)
    private Long ownerId;

    @Column(name = "owner_type", nullable = false)
    private String ownerType; // "User" | "Agent" | "RealEstateOffice"

    // post type: general | question | pro_tip | market_update | milestone
    @Column(name = "post_type", nullable = false)
    private String postType;

    // multilingual content stored as JSON: {"en":"...","ar":"...","ku":"..."}
    @Column(name = "content", columnDefinition = "JSON")
    private String content;

    @Column(name = "likes_count")
    private Integer likesCount = 0;

    @Column(name = "comments_count")
    private Integer commentsCount = 0;

    @Column(name = "views_count")
    private Integer viewsCount = 0;

    @Column(name = "is_published")
    private Boolean isPublished = true;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // images linked to this post
    @OneToMany(mappedBy = "feedPost", fetch = FetchType.LAZY)
    private List<FeedPostImage> images;

    // comments on this post
    @OneToMany(mappedBy = "feedPost", fetch = FetchType.LAZY)
    private List<FeedComment> comments;
}
