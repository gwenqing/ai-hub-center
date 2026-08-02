package com.iflytek.skillhub.domain.enterprise.stats;

import com.iflytek.skillhub.domain.enterprise.ResourceType;

/**
 * Domain repository for raw install/usage telemetry events.
 *
 * <p>{@code eventId} carries client-generated idempotency, so writers must check
 * {@link #existsByEventId(String)} before persisting a reported event.
 */
public interface InstallEventRepository {

    boolean existsByEventId(String eventId);

    long countByResourceTypeAndResourceIdAndEventType(
            ResourceType resourceType, Long resourceId, InstallEventType eventType);

    InstallEvent save(InstallEvent event);
}
