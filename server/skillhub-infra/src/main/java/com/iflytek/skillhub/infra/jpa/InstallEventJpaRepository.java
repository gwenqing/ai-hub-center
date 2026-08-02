package com.iflytek.skillhub.infra.jpa;

import com.iflytek.skillhub.domain.enterprise.ResourceType;
import com.iflytek.skillhub.domain.enterprise.stats.InstallEvent;
import com.iflytek.skillhub.domain.enterprise.stats.InstallEventRepository;
import com.iflytek.skillhub.domain.enterprise.stats.InstallEventType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface InstallEventJpaRepository
        extends JpaRepository<InstallEvent, Long>, InstallEventRepository {

    boolean existsByEventId(String eventId);

    long countByResourceTypeAndResourceIdAndEventType(
            ResourceType resourceType, Long resourceId, InstallEventType eventType);
}
