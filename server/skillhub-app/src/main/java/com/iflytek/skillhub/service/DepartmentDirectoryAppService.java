package com.iflytek.skillhub.service;

import com.iflytek.skillhub.auth.feishu.FeishuOrganizationDirectory;
import com.iflytek.skillhub.auth.feishu.FeishuOrganizationDirectory.HrDepartment;
import com.iflytek.skillhub.domain.namespace.NamespaceRole;
import com.iflytek.skillhub.domain.shared.exception.DomainForbiddenException;
import com.iflytek.skillhub.domain.shared.exception.DomainNotFoundException;
import com.iflytek.skillhub.dto.DepartmentTreeResponse;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/** Orchestrates read-only access to inoai's department directory. */
@Service
public class DepartmentDirectoryAppService {

    private final FeishuOrganizationDirectory organizationDirectory;

    public DepartmentDirectoryAppService(FeishuOrganizationDirectory organizationDirectory) {
        this.organizationDirectory = organizationDirectory;
    }

    public List<DepartmentTreeResponse> getTree(Set<String> platformRoles,
                                                Map<Long, NamespaceRole> namespaceRoles) {
        boolean platformAdmin = platformRoles != null
                && (platformRoles.contains("SUPER_ADMIN") || platformRoles.contains("SKILL_ADMIN"));
        boolean namespaceAdmin = namespaceRoles != null && namespaceRoles.values().stream()
                .anyMatch(role -> role == NamespaceRole.OWNER || role == NamespaceRole.ADMIN);
        if (!platformAdmin && !namespaceAdmin) {
            throw new DomainForbiddenException("error.department.tree.admin.required");
        }

        List<HrDepartment> departments = organizationDirectory.findActiveDepartments();
        Map<String, MutableDepartmentNode> nodes = new LinkedHashMap<>();
        departments.forEach(department -> nodes.put(
                department.deptId(),
                new MutableDepartmentNode(department.deptId(), department.deptName(), department.parentDeptId())));
        List<MutableDepartmentNode> roots = new ArrayList<>();
        for (MutableDepartmentNode node : nodes.values()) {
            MutableDepartmentNode parent = StringUtils.hasText(node.parentDeptId)
                    ? nodes.get(node.parentDeptId)
                    : null;
            if (parent == null || parent == node) {
                roots.add(node);
            } else {
                parent.children.add(node);
            }
        }
        return roots.stream().map(MutableDepartmentNode::toResponse).toList();
    }

    public HrDepartment requireActiveDepartment(String deptId) {
        if (!StringUtils.hasText(deptId)) {
            return null;
        }
        return findActiveDepartment(deptId)
                .orElseThrow(() -> new DomainNotFoundException("error.department.notFound", deptId));
    }

    public Optional<HrDepartment> findActiveDepartment(String deptId) {
        if (!StringUtils.hasText(deptId)) {
            return Optional.empty();
        }
        return organizationDirectory.findActiveDepartments().stream()
                .filter(department -> department.deptId().equals(deptId.trim()))
                .findFirst();
    }

    private static final class MutableDepartmentNode {
        private final String deptId;
        private final String deptName;
        private final String parentDeptId;
        private final List<MutableDepartmentNode> children = new ArrayList<>();

        private MutableDepartmentNode(String deptId, String deptName, String parentDeptId) {
            this.deptId = deptId;
            this.deptName = deptName;
            this.parentDeptId = parentDeptId;
        }

        private DepartmentTreeResponse toResponse() {
            return new DepartmentTreeResponse(
                    deptId,
                    deptName,
                    parentDeptId,
                    children.stream().map(MutableDepartmentNode::toResponse).toList());
        }
    }
}
