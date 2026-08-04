package com.iflytek.skillhub.domain.namespace;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class DepartmentNamespaceAccessPolicyTest {

    private final DepartmentNamespaceAccessPolicy policy = new DepartmentNamespaceAccessPolicy();

    @Test
    void grantsAccessToBoundDepartmentAndDescendants() {
        assertThat(policy.grantsMemberAccess("100000/100100", "100000/100100")).isTrue();
        assertThat(policy.grantsMemberAccess("100000/100100", "100000/100100/100101")).isTrue();
    }

    @Test
    void rejectsOtherDepartmentsAndPartialSegmentMatches() {
        assertThat(policy.grantsMemberAccess("100000/10010", "100000/100100")).isFalse();
        assertThat(policy.grantsMemberAccess("100000/100100", "100000/100200")).isFalse();
        assertThat(policy.grantsMemberAccess(null, "100000/100100")).isFalse();
    }

    @Test
    void normalizesLeadingAndTrailingSeparators() {
        assertThat(policy.grantsMemberAccess("/100000/100100/", "100000/100100/100101/")).isTrue();
    }
}
