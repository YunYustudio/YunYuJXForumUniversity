// 网关 Base URL（后端网关对外地址，所有 /wechatapi/** 入口）
//
// 默认指向联调/线上服务器 111.231.21.103:8080（与通用规范 §4.5 / 附录 A.1 参考实现一致）。
//   - 微信开发者工具需关闭 urlCheck（manifest.json 已配置），联调期可用 http://IP:8080。
//   - 真机调试（开发版）同样靠 urlCheck 关闭生效；体验版/正式版上线前必须改为 https 域名，
//     并在「微信公众平台 → 开发管理 → 服务器域名 → request 合法域名」登记（含端口），否则真机 request 被拦截。
//   - 如需临时切其他网关，用运行时覆盖即可（见 resolveBaseUrl），无需重新打包。
export const GATEWAY_BASE_URL = 'http://111.231.21.103:8080'

// 运行时覆盖（无需重新打包即可切换联调地址）：
//   uni.setStorageSync('gateway_base_url', 'http://实际网关IP:8080')
// 该本地覆盖优先级最高，便于多环境快速切换。
export function resolveBaseUrl() {
  try {
    const override = uni.getStorageSync('gateway_base_url')
    // 旧版可能把文档占位符写入缓存，会被 URL 解析成 xn--... 并导致 ERR_NAME_NOT_RESOLVED。
    if (typeof override === 'string' && /^https?:\/\/[^<>\s]+$/i.test(override)) {
      return override.replace(/\/$/, '')
    }
    if (override) uni.removeStorageSync('gateway_base_url')
  } catch (e) {
    // ignore
  }
  return GATEWAY_BASE_URL
}
