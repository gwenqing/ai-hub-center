package com.iflytek.skillhub.domain.skill;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

/**
 * Domain repository contract for loading and persisting skill aggregates and common read models.
 */
public interface SkillRepository {
    Optional<Skill> findById(Long id);
    List<Skill> findByIdIn(List<Long> ids);
    List<Skill> findAll();
    List<Skill> findByNamespaceIdAndSlug(Long namespaceId, String slug);
    Optional<Skill> findByNamespaceIdAndSlugAndOwnerId(Long namespaceId, String slug, String ownerId);
    List<Skill> findByNamespaceIdAndStatus(Long namespaceId, SkillStatus status);
    boolean existsByNamespaceId(Long namespaceId);
    Skill save(Skill skill);
    void flush();
    void delete(Skill skill);
    List<Skill> findByOwnerId(String ownerId);
    Page<Skill> findByOwnerId(String ownerId, Pageable pageable);
    void incrementDownloadCount(Long skillId);
    void incrementSubscriptionCount(Long skillId);

    /** 累加安装计数，由 CLI 回执上报驱动。 */
    void incrementInstallCount(Long skillId);

    /** 卸载时回退安装计数，不会低于 0。 */
    void decrementInstallCount(Long skillId);

    /** 累加调用计数，由客户端运行时回执上报驱动。 */
    void incrementCallCount(Long skillId);

    void decrementSubscriptionCount(Long skillId);
    List<Skill> findBySlug(String slug);
    List<Skill> findByNamespaceSlugAndSlug(String namespaceSlug, String slug);
}
