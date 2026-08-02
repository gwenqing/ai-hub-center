package com.iflytek.skillhub.domain.namespace;

import org.springframework.stereotype.Component;

/**
 * Encapsulates namespace lifecycle rules that determine which management actions are currently
 * allowed.
 */
@Component
public class NamespaceAccessPolicy {

    public boolean isImmutable(Namespace namespace) {
        return namespace.getType() == NamespaceType.GLOBAL;
    }

    /**
     * 由外部 RAM 同步管理的 namespace 不允许手动修改成员和设置。
     * 判断依据是 externalId 非 null（有外部来源），而不是 type，
     * 因为 DEPARTMENT/PROJECT 也可以手动创建（无 externalId）。
     */
    public boolean isSyncManaged(Namespace namespace) {
        return namespace.getExternalId() != null;
    }

    public boolean canMutateSettings(Namespace namespace) {
        return !isImmutable(namespace)
                && !isSyncManaged(namespace)
                && namespace.getStatus() == NamespaceStatus.ACTIVE;
    }

    public boolean canManageMembers(Namespace namespace) {
        return canMutateSettings(namespace);
    }

    public boolean canTransferOwnership(Namespace namespace) {
        return canMutateSettings(namespace);
    }

    public boolean canFreeze(Namespace namespace, NamespaceRole role) {
        return canMutateSettings(namespace)
                && (role == NamespaceRole.OWNER || role == NamespaceRole.ADMIN);
    }

    public boolean canUnfreeze(Namespace namespace, NamespaceRole role) {
        return !isImmutable(namespace)
                && !isSyncManaged(namespace)
                && namespace.getStatus() == NamespaceStatus.FROZEN
                && (role == NamespaceRole.OWNER || role == NamespaceRole.ADMIN);
    }

    public boolean canArchive(Namespace namespace, NamespaceRole role) {
        return canMutateSettings(namespace)
                && namespace.getStatus() != NamespaceStatus.ARCHIVED
                && role == NamespaceRole.OWNER;
    }

    public boolean canRestore(Namespace namespace, NamespaceRole role) {
        return !isImmutable(namespace)
                && !isSyncManaged(namespace)
                && namespace.getStatus() == NamespaceStatus.ARCHIVED
                && role == NamespaceRole.OWNER;
    }

    public boolean canDelete(Namespace namespace, NamespaceRole role) {
        return canMutateSettings(namespace) && role == NamespaceRole.OWNER;
    }
}
