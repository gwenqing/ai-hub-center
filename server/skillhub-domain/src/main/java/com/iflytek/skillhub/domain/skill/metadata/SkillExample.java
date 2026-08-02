package com.iflytek.skillhub.domain.skill.metadata;

/**
 * SKILL.md 中声明的使用示例。
 *
 * <p>示例用于告诉使用者"这个技能该怎么用"，是详情页的核心展示内容之一。
 * 声明格式（frontmatter，{@code examples} 优先，{@code x-astron-examples} 为兼容写法）：
 *
 * <pre>{@code
 * examples:
 *   - title: 审查单个文件
 *     prompt: 帮我审查 src/main.ts 的代码质量
 *     description: 适用于提交前的自查
 *     expected: 输出问题清单与修改建议
 * }</pre>
 *
 * <p>列表项也可以直接写成字符串，此时整条字符串作为 {@code prompt}：
 *
 * <pre>{@code
 * examples:
 *   - 帮我审查 src/main.ts 的代码质量
 * }</pre>
 *
 * @param title       示例标题，可选
 * @param prompt      示例输入（用户对 Agent 说的话），必填
 * @param description 示例适用场景说明，可选
 * @param expected    预期输出描述，可选
 */
public record SkillExample(
        String title,
        String prompt,
        String description,
        String expected
) {
    /** frontmatter 中的主键名。 */
    public static final String FRONTMATTER_KEY = "examples";

    /** frontmatter 中的兼容键名，供坚持给厂商字段加前缀的包使用。 */
    public static final String FRONTMATTER_KEY_NAMESPACED = "x-astron-examples";

    /** 单个技能最多解析的示例条数，避免 frontmatter 被滥用为正文。 */
    public static final int MAX_EXAMPLES = 10;

    /** 单个字段的最大长度，超出即截断，避免详情页被超长文本撑破。 */
    public static final int MAX_FIELD_LENGTH = 2000;
}
