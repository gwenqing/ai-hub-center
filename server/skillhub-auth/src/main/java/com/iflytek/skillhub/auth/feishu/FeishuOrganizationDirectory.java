package com.iflytek.skillhub.auth.feishu;

import java.util.List;
import java.util.Optional;

/** Read-only boundary for the organization data already synchronized by inoai. */
public interface FeishuOrganizationDirectory {

    Optional<HrUser> findActiveUser(List<String> feishuIdentifiers);

    List<HrDepartment> findActiveDepartments();

    record HrUser(String operatorId, String deptId, String deptPath, String deptName) {}

    record HrDepartment(String deptId, String deptName, String parentDeptId, String deptPath) {}
}
