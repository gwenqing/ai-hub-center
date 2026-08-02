package com.iflytek.skillhub.domain.enterprise.stats;

import com.iflytek.skillhub.domain.enterprise.ResourceType;
import com.iflytek.skillhub.domain.shared.exception.DomainBadRequestException;
import com.iflytek.skillhub.domain.skill.Skill;
import com.iflytek.skillhub.domain.skill.SkillRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * 记录 CLI 回执上报的安装事件，并同步维护 skill 上的聚合计数器。
 *
 * <p>幂等策略：{@code eventId} 由 CLI 生成并带唯一约束，重复上报静默忽略，
 * 保证 CLI 重试不会重复计数。
 *
 * <p>DOWNLOAD 事件由服务端下载接口自行记账，不走本入口；本服务只接受
 * INSTALL / UPGRADE / UNINSTALL / CALL。
 */
@Service
public class InstallEventService {

    private static final Logger log = LoggerFactory.getLogger(InstallEventService.class);

    private final InstallEventRepository installEventRepository;
    private final SkillRepository skillRepository;

    public InstallEventService(InstallEventRepository installEventRepository,
                              SkillRepository skillRepository) {
        this.installEventRepository = installEventRepository;
        this.skillRepository = skillRepository;
    }

    /**
     * 记录一条安装事件。
     *
     * @return {@code true} 表示新事件已记账；{@code false} 表示 eventId 重复，已忽略
     */
    @Transactional
    public boolean record(InstallEventRecord record) {
        validate(record);

        if (installEventRepository.existsByEventId(record.eventId())) {
            log.debug("Duplicate install event ignored: eventId={}", record.eventId());
            return false;
        }

        Skill skill = skillRepository.findById(record.resourceId())
                .orElseThrow(() -> new DomainBadRequestException("error.skill.notFound"));

        InstallEvent event = new InstallEvent(
                record.eventId(),
                record.eventType(),
                ResourceType.SKILL,
                skill.getId(),
                record.versionId(),
                record.actorUserId());
        event.setClient(record.client());
        event.setScope(record.scope());
        event.setCliVersion(record.cliVersion());

        try {
            installEventRepository.save(event);
        } catch (org.springframework.dao.DataIntegrityViolationException ex) {
            // 并发上报同一 eventId：唯一约束兜底，视为重复忽略
            log.debug("Concurrent duplicate install event ignored: eventId={}", record.eventId());
            return false;
        }

        applyCounter(skill.getId(), record.eventType());
        return true;
    }

    private void applyCounter(Long skillId, InstallEventType eventType) {
        switch (eventType) {
            case INSTALL, UPGRADE -> skillRepository.incrementInstallCount(skillId);
            case UNINSTALL -> skillRepository.decrementInstallCount(skillId);
            case CALL -> skillRepository.incrementCallCount(skillId);
            case DOWNLOAD -> skillRepository.incrementDownloadCount(skillId);
        }
    }

    private void validate(InstallEventRecord record) {
        if (record.eventId() == null || record.eventId().isBlank()) {
            throw new DomainBadRequestException("error.installEvent.eventId.required");
        }
        if (record.eventId().length() > 64) {
            throw new DomainBadRequestException("error.installEvent.eventId.tooLong");
        }
        if (record.eventType() == null) {
            throw new DomainBadRequestException("error.installEvent.eventType.required");
        }
        if (record.eventType() == InstallEventType.DOWNLOAD) {
            // 下载由服务端下载接口记账，不接受客户端上报，避免刷量
            throw new DomainBadRequestException("error.installEvent.eventType.downloadNotReportable");
        }
        if (record.resourceId() == null) {
            throw new DomainBadRequestException("error.installEvent.resourceId.required");
        }
        if (record.scope() != null && !"USER".equals(record.scope()) && !"PROJECT".equals(record.scope())) {
            throw new DomainBadRequestException("error.installEvent.scope.invalid");
        }
    }

    /** 读取单个 skill 的聚合计数。 */
    public InstallCounters counters(Long skillId) {
        Optional<Skill> skill = skillRepository.findById(skillId);
        return skill
                .map(s -> new InstallCounters(s.getDownloadCount(), s.getInstallCount(), s.getCallCount()))
                .orElse(new InstallCounters(0L, 0L, 0L));
    }

    /** CLI 上报的事件载荷。 */
    public record InstallEventRecord(
            String eventId,
            InstallEventType eventType,
            Long resourceId,
            Long versionId,
            String client,
            String scope,
            String cliVersion,
            String actorUserId
    ) {}

    public record InstallCounters(Long downloadCount, Long installCount, Long callCount) {}
}
