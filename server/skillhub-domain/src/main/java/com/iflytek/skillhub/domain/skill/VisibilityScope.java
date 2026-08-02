package com.iflytek.skillhub.domain.skill;

/**
 * Skill 四级可见范围。
 *
 * <p>映射关系：
 * <pre>
 *   PERSONAL   ← SkillVisibility.PRIVATE
 *   PROJECT    ← SkillVisibility.NAMESPACE_ONLY（归属 PROJECT namespace）
 *   DEPARTMENT ← SkillVisibility.NAMESPACE_ONLY（归属 DEPARTMENT namespace，含子部门）
 *   PUBLIC     ← SkillVisibility.PUBLIC
 * </pre>
 */
public enum VisibilityScope {
    PERSONAL,
    PROJECT,
    DEPARTMENT,
    PUBLIC
}
