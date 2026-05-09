package com.dreammulk.service.repository;

import com.dreammulk.service.entity.FeedPost;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface FeedPostRepository extends JpaRepository<FeedPost, Long> {

    // Feed page — newest first, with images loaded (avoids N+1)
    @Query("SELECT DISTINCT p FROM FeedPost p " +
           "LEFT JOIN FETCH p.images " +
           "WHERE p.isPublished = true " +
           "ORDER BY p.createdAt DESC")
    Page<FeedPost> findPublishedFeedWithImages(Pageable pageable);

    // Feed filtered by post type
    @Query("SELECT DISTINCT p FROM FeedPost p " +
           "LEFT JOIN FETCH p.images " +
           "WHERE p.isPublished = true AND p.postType = :postType " +
           "ORDER BY p.createdAt DESC")
    Page<FeedPost> findByPostType(@Param("postType") String postType, Pageable pageable);

    // Feed by owner (agent/office profile page)
    @Query("SELECT DISTINCT p FROM FeedPost p " +
           "LEFT JOIN FETCH p.images " +
           "WHERE p.isPublished = true AND p.ownerId = :ownerId AND p.ownerType = :ownerType " +
           "ORDER BY p.createdAt DESC")
    Page<FeedPost> findByOwner(@Param("ownerId") Long ownerId,
                                @Param("ownerType") String ownerType,
                                Pageable pageable);

    // Increment likes atomically — no race condition
    @Modifying
    @Query("UPDATE FeedPost p SET p.likesCount = p.likesCount + 1 WHERE p.id = :id")
    void incrementLikes(@Param("id") Long id);

    @Modifying
    @Query("UPDATE FeedPost p SET p.likesCount = GREATEST(p.likesCount - 1, 0) WHERE p.id = :id")
    void decrementLikes(@Param("id") Long id);

    // Increment comments count atomically
    @Modifying
    @Query("UPDATE FeedPost p SET p.commentsCount = p.commentsCount + 1 WHERE p.id = :id")
    void incrementCommentsCount(@Param("id") Long id);

    // Increment views
    @Modifying
    @Query("UPDATE FeedPost p SET p.viewsCount = p.viewsCount + 1 WHERE p.id = :id")
    void incrementViews(@Param("id") Long id);
}
