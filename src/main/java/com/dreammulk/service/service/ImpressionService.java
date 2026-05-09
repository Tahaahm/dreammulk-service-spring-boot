package com.dreammulk.service.service;

import com.dreammulk.service.entity.PropertyImpression;
import com.dreammulk.service.repository.PropertyImpressionRepository;
import com.dreammulk.service.repository.PropertyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
public class ImpressionService {

    private final PropertyImpressionRepository impressionRepository;
    private final PropertyRepository propertyRepository;

    /**
     * Track a property view.
     * - Runs ASYNC so Flutter/Laravel gets an instant 200 response
     * - Deduplicates: same user/session can't inflate views more than once per hour
     * - Increments the property's views_count column atomically
     */
    @Async
    @Transactional
    public void trackPropertyView(Long propertyId,
                                   Long userId,
                                   String userType,
                                   String sessionId,
                                   String source,
                                   String ipAddress) {
        try {
            // Dedup check — has this user/session viewed this property in the last hour?
            LocalDateTime oneHourAgo = LocalDateTime.now().minusHours(1);
            boolean alreadyTracked = impressionRepository.alreadyTracked(
                propertyId,
                userId != null ? userId : -1L,
                sessionId != null ? sessionId : "no-session",
                oneHourAgo
            );

            if (alreadyTracked) {
                log.debug("Impression already tracked for property {} user {}", propertyId, userId);
                return;
            }

            // Save the impression record
            PropertyImpression impression = new PropertyImpression();
            impression.setPropertyId(propertyId);
            impression.setUserId(userId);
            impression.setUserType(userType != null ? userType : "guest");
            impression.setSessionId(sessionId);
            impression.setSource(source);
            impression.setIpAddress(ipAddress);
            impression.setCreatedAt(LocalDateTime.now());

            impressionRepository.save(impression);

            // Increment the counter on the property itself
            propertyRepository.incrementViews(propertyId);

            log.debug("Impression tracked for property {} from {}", propertyId, source);

        } catch (Exception e) {
            // Never let tracking failure break the user experience
            log.warn("Failed to track impression for property {}: {}", propertyId, e.getMessage());
        }
    }

    /**
     * Get impression stats for a property — used in admin/agent dashboard
     */
    public Map<String, Object> getPropertyStats(Long propertyId) {
        LocalDateTime last7Days  = LocalDateTime.now().minusDays(7);
        LocalDateTime last30Days = LocalDateTime.now().minusDays(30);

        long views7d  = impressionRepository.countRecentImpressions(propertyId, last7Days);
        long views30d = impressionRepository.countRecentImpressions(propertyId, last30Days);

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("propertyId", propertyId);
        stats.put("views7Days", views7d);
        stats.put("views30Days", views30d);
        return stats;
    }

    /**
     * Top viewed properties in the last 30 days — used for recommendations
     */
    public List<Map<String, Object>> getTopViewedProperties(int limit) {
        LocalDateTime since = LocalDateTime.now().minusDays(30);
        List<Object[]> results = impressionRepository.findTopViewedPropertyIds(since);

        return results.stream()
            .limit(limit)
            .map(row -> {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("propertyId", row[0]);
                item.put("viewCount", row[1]);
                return item;
            })
            .collect(Collectors.toList());
    }
}
