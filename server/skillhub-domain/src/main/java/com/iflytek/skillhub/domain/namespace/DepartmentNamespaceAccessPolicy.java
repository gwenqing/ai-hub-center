package com.iflytek.skillhub.domain.namespace;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/** Matches department materialized paths without allowing partial-segment matches. */
@Component
public class DepartmentNamespaceAccessPolicy {

    public boolean grantsMemberAccess(String namespaceDeptPath, String userDeptPath) {
        String namespacePath = normalize(namespaceDeptPath);
        String userPath = normalize(userDeptPath);
        return namespacePath != null
                && userPath != null
                && (userPath.equals(namespacePath) || userPath.startsWith(namespacePath + "/"));
    }

    private String normalize(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String normalized = value.trim().replaceAll("^/+|/+$", "");
        return StringUtils.hasText(normalized) ? normalized : null;
    }
}
