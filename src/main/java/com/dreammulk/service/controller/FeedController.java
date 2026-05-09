package com.dreammulk.service.controller;

import com.dreammulk.service.service.FeedService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Feed Controller
 *
 * All endpoints require header: X-API-Key: dm-internal-service-key-change-this
 *
 * GET  /api/v1/feed                          → paginated feed
 * GET  /api/v1/feed?postType=question        → filtered by type
 * GET  /api/v1/feed/owner/{ownerId}          → posts by agent/office
 * GET  /api/v1/feed/{postId}/comments        → comments on a post
 * POST /api/v1/feed/{postId}/comments        → add a comment
 * POST /api/v1/feed/{postId}/like            → like a post
 * POST /api/v1/feed/{postId}/unlike          → unlike a post
 * POST /api/v1/feed/{postId}/view            → track a view (async)
 */
@RestController
@RequestMapping("/feed")
@RequiredArgsConstructor
public class FeedController {

    private final FeedService feedService;

    // ── Feed page ─────────────────────────────────────────────────────────────

    @GetMapping
    public ResponseEntity<Map<String, Object>> getFeed(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String postType) {
        return ResponseEntity.ok(feedService.getFeed(page, size, postType));
    }

    // ── Feed by owner (agent or office profile) ───────────────────────────────

    @GetMapping("/owner/{ownerId}")
    public ResponseEntity<Map<String, Object>> getFeedByOwner(
            @PathVariable Long ownerId,
            @RequestParam String ownerType,
            @RequestParam(defaultValue = "0") int page) {
        return ResponseEntity.ok(feedService.getFeedByOwner(ownerId, ownerType, page));
    }

    // ── Comments ──────────────────────────────────────────────────────────────

    @GetMapping("/{postId}/comments")
    public ResponseEntity<Map<String, Object>> getComments(
            @PathVariable Long postId,
            @RequestParam(defaultValue = "0") int page) {
        return ResponseEntity.ok(feedService.getComments(postId, page));
    }

    @PostMapping("/{postId}/comments")
    public ResponseEntity<Map<String, Object>> addComment(
            @PathVariable Long postId,
            @RequestBody Map<String, Object> body) {

        Long userId       = Long.parseLong(body.get("userId").toString());
        String userType   = body.get("userType").toString();
        @SuppressWarnings("unchecked")
        Map<String, String> commentBody = (Map<String, String>) body.get("body");

        return ResponseEntity.ok(feedService.addComment(postId, userId, userType, commentBody));
    }

    // ── Likes ─────────────────────────────────────────────────────────────────

    @PostMapping("/{postId}/like")
    public ResponseEntity<Map<String, Object>> likePost(@PathVariable Long postId) {
        return ResponseEntity.ok(feedService.likePost(postId, true));
    }

    @PostMapping("/{postId}/unlike")
    public ResponseEntity<Map<String, Object>> unlikePost(@PathVariable Long postId) {
        return ResponseEntity.ok(feedService.likePost(postId, false));
    }

    // ── View tracking (fire and forget) ─────────────────────────────────────

    @PostMapping("/{postId}/view")
    public ResponseEntity<Map<String, Object>> trackView(@PathVariable Long postId) {
        feedService.trackView(postId); // async — returns immediately
        return ResponseEntity.ok(Map.of("tracked", true));
    }
}
