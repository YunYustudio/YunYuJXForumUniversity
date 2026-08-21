/**
 * API 响应类型定义模块
 *
 * 提供统一的 API 响应结构类型定义
 *
 * ## 主要功能
 *
 * - 基础响应结构定义
 * - 泛型支持（适配不同数据类型）
 * - 统一的响应格式约束
 *
 * ## 使用场景
 *
 * - API 请求响应类型约束
 * - 接口数据类型定义
 * - 响应数据解析
 *
 * @module types/common/response
 * @author JX蕴宇论坛团队
 */

/** 基础 API 响应结构（JX 后端统一格式：{code, message, data}，成功 code 为字符串 "SUCCESS"） */
export interface BaseResponse<T = unknown> {
  /** 状态码（成功为 "SUCCESS"，失败为业务错误码如 "AUTH_TOKEN_EXPIRED"） */
  code: string
  /** 消息 */
  message: string
  /** 数据 */
  data: T
  /** 链路追踪 ID */
  traceId?: string
  /** 时间戳 */
  timestamp?: number
  /** 是否成功 */
  success?: boolean
}
