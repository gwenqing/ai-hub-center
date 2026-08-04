package com.iflytek.skillhub.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(name = "DepartmentTreeResponse")
public final class DepartmentTreeResponse {
    private final String deptId;
    private final String deptName;
    private final String parentDeptId;
    private final List<DepartmentTreeResponse> children;

    public DepartmentTreeResponse(String deptId,
                                  String deptName,
                                  String parentDeptId,
                                  List<DepartmentTreeResponse> children) {
        this.deptId = deptId;
        this.deptName = deptName;
        this.parentDeptId = parentDeptId;
        this.children = children;
    }

    public String getDeptId() { return deptId; }
    public String getDeptName() { return deptName; }
    public String getParentDeptId() { return parentDeptId; }

    @Schema(description = "Child departments")
    public List<DepartmentTreeResponse> getChildren() { return children; }
}
