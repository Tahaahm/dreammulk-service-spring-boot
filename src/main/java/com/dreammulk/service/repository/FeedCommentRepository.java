package com.dreammulk.service.repository;

import com.dreammulk.service.entity.FeedComment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface FeedCommentRepository extends JpaRepository<FeedComment, Long> {

    // Get comments for a post — newest first, paginated
    @Query("SELECT c FROM FeedComment c " +
           "WHERE c.feedPost.id = :postId " +
           "ORDER BY c.createdAt DESC")
    Page<FeedComment> findByPostId(@Param("postId") Long postId, Pageable pageable);

    // Count comments for a post
    long countByFeedPostId(Long postId);
}
