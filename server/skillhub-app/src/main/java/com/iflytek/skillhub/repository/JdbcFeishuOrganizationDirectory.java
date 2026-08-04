package com.iflytek.skillhub.repository;

import com.iflytek.skillhub.auth.feishu.FeishuOrganizationDirectory;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

/**
 * Reads inoai-owned HR tables directly because both applications share the same database and
 * those tables deliberately remain outside SkillHub's JPA model.
 */
@Repository
public class JdbcFeishuOrganizationDirectory implements FeishuOrganizationDirectory {

    private final JdbcTemplate jdbcTemplate;

    public JdbcFeishuOrganizationDirectory(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Optional<HrUser> findActiveUser(List<String> feishuIdentifiers) {
        List<String> identifiers = feishuIdentifiers == null ? List.of() : feishuIdentifiers.stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .distinct()
                .toList();
        if (identifiers.isEmpty()) {
            return Optional.empty();
        }
        String placeholders = String.join(",", java.util.Collections.nCopies(identifiers.size(), "?"));
        String sql = """
                SELECT u.opr_id, u.dept_id, u.dept_lvl_all_id, d.dept_name
                  FROM hr_users u
                  LEFT JOIN hr_depts d ON d.dept_id = u.dept_id AND d.eff_status = 'A'
                 WHERE u.hr_status = 'A' AND u.opr_id IN (%s)
                """.formatted(placeholders);
        List<HrUser> users = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new HrUser(
                        rs.getString("opr_id"),
                        rs.getString("dept_id"),
                        rs.getString("dept_lvl_all_id"),
                        rs.getString("dept_name")),
                identifiers.toArray());
        if (users.isEmpty()) {
            return Optional.empty();
        }
        for (String identifier : identifiers) {
            Optional<HrUser> exact = users.stream()
                    .filter(user -> identifier.equals(user.operatorId()))
                    .findFirst();
            if (exact.isPresent()) {
                return exact;
            }
        }
        return Optional.of(users.getFirst());
    }

    @Override
    public List<HrDepartment> findActiveDepartments() {
        return new ArrayList<>(jdbcTemplate.query("""
                SELECT dept_id, dept_name, part_dept_id, dept_lvl_all_id
                  FROM hr_depts
                 WHERE eff_status = 'A'
                 ORDER BY dept_lvl_all_id, dept_name
                """, (rs, rowNum) -> new HrDepartment(
                rs.getString("dept_id"),
                rs.getString("dept_name"),
                rs.getString("part_dept_id"),
                rs.getString("dept_lvl_all_id"))));
    }
}
