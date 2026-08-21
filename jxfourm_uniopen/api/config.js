// 系统配置模块（api/config.js）
// 网关路径前缀 /wechatapi/config → 后端 /api/config（游客可访问，只读公开子集）
import { get } from '@/utils/request'

// 公开系统配置（SysConfigPublicVO：storageType/maintenanceStatus/maintenanceNotice 等）
export function fetchPublicConfig() {
  return get('/wechatapi/config', null, { auth: false })
}
