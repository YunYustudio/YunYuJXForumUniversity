// 首页运营轮播图（api/banner.js）
// 网关路径前缀 /wechatapi/banner → 后端 /api/banner（游客可访问，空数组即整层隐藏轮播）
import { get } from '@/utils/request'

// 启用中的首页运营轮播图（含 linkType 跳转类型 / linkUrl 跳转目标）
export function fetchBanners() {
  return get('/wechatapi/banner', {}, { auth: false })
}