package com.dreammulk.service.repository;

import com.dreammulk.service.entity.PropertyImpression;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface PropertyImpressionRepository extends JpaRepository<PropertyImpression, Long> {

    // Has this user/session already viewed this property today? (deduplication)
    @Query("SELECT COUNT(i) > 0 FROM PropertyImpression i " +
           "WHERE i.propertyId = :propertyId " +
           "AND (i.userId = :userId OR i.sessionId = :sessionId) " +
           "AND i.createdAt > :since")
    boolean alreadyTracked(
        @Param("propertyId") Long propertyId,
        @Param("userId") Long userId,
        @Param("sessionId") String sessionId,
        @Param("since") LocalDateTime since);

    // Total views per property (last 30 days)
    @Query("SELECT COUNT(i) FROM PropertyImpression i " +
           "WHERE i.propertyId = :propertyId " +
           "AND i.createdAt > :since")
    long countRecentImpressions(@Param("propertyId") Long propertyId,
                                 @Param("since") LocalDateTime since);

    // Top viewed properties in a city (for recommendations)
    @Query("SELECT i.propertyId, COUNT(i) as viewCount " +
           "FROM PropertyImpression i " +
           "WHERE i.createdAt > :since " +
           "GROUP BY i.propertyId " +
           "ORDER BY viewCount DESC")
    List<Object[]> findTopViewedPropertyIds(@Param("since") LocalDateTime since);
}
