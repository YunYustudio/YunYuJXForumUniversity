// 统一请求封装（utils/request.js）
//
// 严格对齐后端契约（yunyu-common）：
//   - 网关 BaseURL（constants/env.resolveBaseUrl），路径以 /wechatapi 开头（网关重写 /api）
//   - 鉴权头 Authorization: Bearer <JWT>
//   - 响应信封 {code, message, data, traceId, timestamp}；成功 = code === 'SUCCESS'
//   - 分页 {list, total, hasMore}
//   - 网关把所有错误（含 401）归一为同一信封，故前端只认业务 code
//
// 能力（通用规范 §四）：Bearer 鉴权 / 统一出入参 / 业务码集中 / 错误全局 toast /
// 超时 15000 / 网络异常重试 1 次 / 会话失效三锁静默重登。

import { resolveBaseUrl } from '@/constants/env'
import { isSuccess, isAuthInvalid } from '@/constants/code'
import { getToken, clearToken } from '@/utils/auth'
import { EVENTS } from '@/constants/events'
import eventBus from '@/utils/eventBus'

const DEFAULT_TIMEOUT = 15000
const RETRY_ONCE = 1
// 仅网络层异常才值得重试（业务失败不重试）
const NETWORK_RETRY_REGEX = /网络|timeout|fail|request:fail/i

// ===== 三锁：并发 401 只跑一次重登 =====
let redirectingToLogin = false // 跳登录页防抖锁
let suspendRelogin = false // 登录流程中挂起静默重登
let reloginLock = false // 重登进行中
let pendingRelogin = null // 进行中的重登 Promise（并发复用）
let reloginHandler = null // 由 stores/user 注册：() => Promise<boolean>

export function setReloginHandler(fn) {
  reloginHandler = fn
}

export function setSuspendRelogin(v) {
  suspendRelogin = !!v
}

// ===== 错误对象（供页面按需读取，全局 toast 已兜底）=====
function makeBizError(code, message, data) {
  const e = new Error(message || '请求失败')
  e.type = 'biz'
  e.code = code
  e.data = data
  return e
}
function makeHttpError(status, message) {
  const e = new Error(message || '服务器异常')
  e.type = 'http'
  e.status = status
  return e
}
function makeNetworkError(err) {
  const e = new Error('网络连接失败，请检查网络')
  e.type = 'network'
  e.raw = err
  return e
}
function makeAuthError(message) {
  const e = new Error(message || '登录已失效')
  e.type = 'auth'
  return e
}

function toast(msg) {
  if (!msg) return
  uni.showToast({ title: String(msg), icon: 'none', duration: 2000 })
}

// ===== 内部请求（支持 _triedRelogin 防重登死循环）=====
function _request(method, url, data, options) {
  const {
    auth = true,
    silent = false,
    timeout = DEFAULT_TIMEOUT,
    retry = RETRY_ONCE,
    header = {},
    _triedRelogin = false
  } = options || {}

  return new Promise((resolve, reject) => {
    let attempt = 0
    const MAX_ATTEMPT = 1 + retry

    const run = () => {
      const fullUrl = resolveBaseUrl() + url
      const finalHeader = Object.assign({ 'content-type': 'application/json' }, header)
      if (auth !== false) {
        const token = getToken()
        if (token) finalHeader['Authorization'] = 'Bearer ' + token
      }

      uni.request({
        url: fullUrl,
        method,
        data,
        header: finalHeader,
        timeout,
        success: (res) => {
          const body = res.data
          // 网关统一信封
          if (res.statusCode === 200 && body && typeof body === 'object') {
            const code = body.code
            if (isSuccess(code)) {
              resolve(body.data)
              return
            }
            if (isAuthInvalid(code)) {
              handleAuthFail(method, url, data, options, resolve, reject, body.message)
              return
            }
            if (!silent) toast(body.message)
            reject(makeBizError(code, body.message, body.data))
            return
          }
          // HTTP 非 200（极少数透传场景）
          if (res.statusCode === 401 || res.statusCode === 403) {
            handleAuthFail(method, url, data, options, resolve, reject, null)
            return
          }
          const msg = '服务器异常(' + res.statusCode + ')'
          if (!silent) toast(msg)
          reject(makeHttpError(res.statusCode, msg))
        },
        fail: (err) => {
          const errMsg = (err && err.errMsg) || ''
          if (NETWORK_RETRY_REGEX.test(errMsg) && attempt < retry) {
            attempt++
            setTimeout(run, 300)
            return
          }
          if (!silent) toast('网络连接失败，请检查网络')
          reject(makeNetworkError(err))
        }
      })
    }
    run()
  })
}

// 会话失效兜底（三锁模式）
function handleAuthFail(method, url, data, options, resolve, reject, serverMsg) {
  const { auth = true, silent = false, _triedRelogin = false } = options || {}

  if (auth === false) {
    reject(makeAuthError(serverMsg || '当前内容暂不可用'))
    return
  }

  // 公开读取可携带登录态；token 失效时降级为匿名重试，不打断浏览。
  if (auth === 'optional') {
    if (getToken()) {
      clearToken()
      eventBus.emit(EVENTS.LOGOUT)
    }
    _request(method, url, data, Object.assign({}, options, { auth: false, silent: true }))
      .then(resolve)
      .catch(reject)
    return
  }

  // 游客触发了受保护接口：由具体交互入口决定是否引导登录，
  // 请求层只返回错误，避免并发请求反复弹窗或强制跳页。
  if (!getToken()) {
    reject(makeAuthError(serverMsg || '请先登录'))
    return
  }

  // 已为重登重试过仍 401 → 直接登出（防死循环）
  if (_triedRelogin) {
    goLogin(silent, reject, serverMsg)
    return
  }
  // 登录流程中：挂起静默重登，直接失败
  if (suspendRelogin) {
    if (!silent) toast(serverMsg || '请先登录')
    reject(makeAuthError(serverMsg))
    return
  }
  // 已有重登在进行：复用同一 Promise，结束后用新 token 重试原请求一次
  if (reloginLock && pendingRelogin) {
    pendingRelogin
      .then((ok) => {
        if (ok) retryWithNewToken(method, url, data, options, resolve, reject)
        else goLogin(silent, reject, serverMsg)
      })
      .catch(() => goLogin(silent, reject, serverMsg))
    return
  }

  // 触发静默重登（仅一次）
  reloginLock = true
  pendingRelogin = reloginHandler ? Promise.resolve(reloginHandler()) : Promise.reject(new Error('no relogin handler'))
  pendingRelogin
    .then((ok) => {
      reloginLock = false
      if (ok) retryWithNewToken(method, url, data, options, resolve, reject)
      else goLogin(silent, reject, serverMsg)
    })
    .catch(() => {
      reloginLock = false
      goLogin(silent, reject, serverMsg)
    })
}

function retryWithNewToken(method, url, data, options, resolve, reject) {
  _request(method, url, data, Object.assign({}, options, { _triedRelogin: true }))
    .then(resolve)
    .catch(reject)
}

// 重登失败 / 已重登仍 401：清 token + 广播登出。
// 非 silent（业务接口）→ 引导去登录页；silent（游客/轮询接口）→ 静默返回不打扰。
// 首次进入为游客态，不再自动登录（删除默认登录逻辑），登录页由用户主动进入。
function goLogin(silent, reject, msg) {
  clearToken()
  eventBus.emit(EVENTS.LOGOUT)
  if (!silent) {
    if (!redirectingToLogin) {
      redirectingToLogin = true
      toast(msg || '请先登录')
      setTimeout(() => {
        redirectingToLogin = false
        uni.navigateTo({ url: '/pages/login/login' })
      }, 600)
    }
  }
  reject(makeAuthError(msg))
}

// ===== 对外方法 =====
export function get(url, params, options) {
  return _request('GET', url, params, options || {})
}
export function post(url, data, options) {
  return _request('POST', url, data, options || {})
}
export function put(url, data, options) {
  return _request('PUT', url, data, options || {})
}
export function del(url, data, options) {
  return _request('DELETE', url, data, options || {})
}

export default { get, post, put, del, setReloginHandler, setSuspendRelogin }
