// 登录态本地存储 + 微信登录 code 获取。
// 约定：openid / session_key 绝不落前端（由后端 code2session 完成）。
import { CACHE_KEYS } from '@/constants/cache'

export function getToken() {
  try {
    return uni.getStorageSync(CACHE_KEYS.TOKEN) || ''
  } catch (e) {
    return ''
  }
}

export function setToken(token) {
  try {
    uni.setStorageSync(CACHE_KEYS.TOKEN, token)
  } catch (e) {
    // ignore
  }
}

export function clearToken() {
  try {
    uni.removeStorageSync(CACHE_KEYS.TOKEN)
  } catch (e) {
    // ignore
  }
}

export function getUserInfoCache() {
  try {
    return uni.getStorageSync(CACHE_KEYS.USER_INFO) || null
  } catch (e) {
    return null
  }
}

export function setUserInfoCache(info) {
  try {
    uni.setStorageSync(CACHE_KEYS.USER_INFO, info)
  } catch (e) {
    // ignore
  }
}

export function clearUserInfoCache() {
  try {
    uni.removeStorageSync(CACHE_KEYS.USER_INFO)
  } catch (e) {
    // ignore
  }
}

// 取微信登录 code（仅 MP-WEIXIN 环境可用）。
// 用于 POST /wechatapi/user/login 换取 JWT，由后端完成 openid 解析。
export function getWxLoginCode() {
  return new Promise((resolve, reject) => {
    // #ifdef MP-WEIXIN
    uni.login({
      provider: 'weixin',
      success: (res) => {
        if (res.code) resolve(res.code)
        else reject(new Error('wx.login 未返回 code'))
      },
      fail: (err) => reject(err)
    })
    // #endif
    // #ifndef MP-WEIXIN
    reject(new Error('非微信环境无法获取登录 code'))
    // #endif
  })
}
