package com.dreammulk.service.service;

import com.dreammulk.service.entity.FeedComment;
import com.dreammulk.service.entity.FeedPost;
import com.dreammulk.service.exception.ResourceNotFoundException;
import com.dreammulk.service.repository.FeedCommentRepository;
import com.dreammulk.service.repository.FeedPostRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class FeedService {

    private final FeedPostRepository feedPostRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final ObjectMapper objectMapper;

    // ── Feed page ─────────────────────────────────────────────────────────────

    @Cacheable(value = "feed-posts", key = "'feed_page_' + #page + '_' + #size + '_' + #postType")
    public Map<String, Object> getFeed(int page, int size, String postType) {
        PageRequest pageable = PageRequest.of(page, Math.min(size, 30));
        Page<FeedPost> result;

        if (postType != null && !postType.isBlank()) {
            result = feedPostRepository.findByPostType(postType, pageable);
        } else {
            result = feedPostRepository.findPublishedFeedWithImages(pageable);
        }

        return buildPagedResponse(result.getContent().stream()
            .map(this::toFeedResponse)
            .collect(Collectors.toList()),
            result);
    }

    @Cacheable(value = "feed-posts", key = "'owner_' + #ownerId + '_' + #ownerType + '_' + #page")
    public Map<String, Object> getFeedByOwner(Long ownerId, String ownerType, int page) {
        PageRequest pageable = PageRequest.of(page, 20);
        Page<FeedPost> result = feedPostRepository.findByOwner(ownerId, ownerType, pageable);

        return buildPagedResponse(result.getContent().stream()
            .map(this::toFeedResponse)
            .collect(Collectors.toList()),
            result);
    }

    // ── Comments ──────────────────────────────────────────────────────────────

    public Map<String, Object> getComments(Long postId, int page) {
        if (!feedPostRepository.existsById(postId)) {
            throw new ResourceNotFoundException("Post not found: " + postId);
        }
        PageRequest pageable = PageRequest.of(page, 20);
        Page<FeedComment> result = feedCommentRepository.findByPostId(postId, pageable);

        return buildPagedResponse(result.getContent().stream()
            .map(this::toCommentResponse)
            .collect(Collectors.toList()),
            result);
    }

    @Transactional
    @CacheEvict(value = "feed-posts", allEntries = true)
    public Map<String, Object> addComment(Long postId, Long userId, String userType,
                                           Map<String, String> body) {
        FeedPost post = feedPostRepository.findById(postId)
            .orElseThrow(() -> new ResourceNotFoundException("Post not found: " + postId));

        FeedComment comment = new FeedComment();
        comment.setFeedPost(post);
        comment.setUserId(userId);
        comment.setUserType(userType);
        comment.setCreatedAt(LocalDateTime.now());
        comment.setUpdatedAt(LocalDateTime.now());

        try {
            comment.setBody(objectMapper.writeValueAsString(body));
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize comment body", e);
        }

        FeedComment saved = feedCommentRepository.save(comment);

        // Increment comments count atomically
        feedPostRepository.incrementCommentsCount(postId);

        return toCommentResponse(saved);
    }

    // ── Likes ─────────────────────────────────────────────────────────────────

    @Transactional
    @CacheEvict(value = "feed-posts", allEntries = true)
    public Map<String, Object> likePost(Long postId, boolean like) {
        if (!feedPostRepository.existsById(postId)) {
            throw new ResourceNotFoundException("Post not found: " + postId);
        }
        if (like) {
            feedPostRepository.incrementLikes(postId);
        } else {
            feedPostRepository.decrementLikes(postId);
        }
        return Map.of("postId", postId, "liked", like, "success", true);
    }

    // ── View tracking (async — doesn't block the response) ───────────────────

    @Async
    @Transactional
    public void trackView(Long postId) {
        try {
            feedPostRepository.incrementViews(postId);
        } catch (Exception e) {
            log.warn("Failed to track view for post {}: {}", postId, e.getMessage());
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private Map<String, Object> toFeedResponse(FeedPost post) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", post.getId());
        map.put("ownerId", post.getOwnerId());
        map.put("ownerType", post.getOwnerType());
        map.put("postType", post.getPostType());
        map.put("content", parseMultilingual(post.getContent()));
        map.put("likesCount", post.getLikesCount());
        map.put("commentsCount", post.getCommentsCount());
        map.put("viewsCount", post.getViewsCount());
        map.put("imageUrls", post.getImages() == null ? List.of() :
            post.getImages().stream()
                .sorted((a, b) -> Integer.compare(a.getSortOrder(), b.getSortOrder()))
                .map(img -> img.getImageUrl())
                .collect(Collectors.toList()));
        map.put("createdAt", post.getCreatedAt());
        return map;
    }

    private Map<String, Object> toCommentResponse(FeedComment comment) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", comment.getId());
        map.put("postId", comment.getFeedPost() != null ? comment.getFeedPost().getId() : null);
        map.put("userId", comment.getUserId());
        map.put("userType", comment.getUserType());
        map.put("body", parseMultilingual(comment.getBody()));
        map.put("createdAt", comment.getCreatedAt());
        return map;
    }

    // Parse multilingual JSON string → Map {"en":"...","ar":"...","ku":"..."}
    private Map<String, String> parseMultilingual(String json) {
        if (json == null) return Map.of();
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, String>>() {});
        } catch (Exception e) {
            // fallback: return as plain english
            return Map.of("en", json, "ar", json, "ku", json);
        }
    }

    private Map<String, Object> buildPagedResponse(List<?> data, Page<?> page) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("data", data);
        response.put("page", page.getNumber());
        response.put("size", page.getSize());
        response.put("totalElements", page.getTotalElements());
        response.put("totalPages", page.getTotalPages());
        response.put("hasNext", page.hasNext());
        response.put("hasPrevious", page.hasPrevious());
        return response;
    }
}
