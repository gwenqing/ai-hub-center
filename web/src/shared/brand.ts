/**
 * 应用名称配置。
 *
 * 只控制界面上显示的名字，不影响代码标识（包名、API 路径、CLI 包名仍沿用上游 skillhub）。
 * 公司要换叫法就改这里。
 */
export const BRAND = {
  /** 界面显示的名字 */
  name: 'AI 资源中心',
  /** Logo 方块里的字 */
  initial: 'AI',
} as const

/** 主色渐变：靛蓝 → 青色 */
export const BRAND_GRADIENT = 'linear-gradient(135deg, #4F46E5 0%, #0EA5E9 100%)'
