// 用户态 store（Vue3 reactive，零新增依赖）。
// 职责：token / userInfo / initialized；自动登录、静默重登、拉取/更新资料、登出、切换校区。
// 页面只调 action/getter，不持有请求逻辑（通用规范 §五）。
import { reactive } from 'vue'
import * as authApi from '@/api/user'
import { getToken, setToken, clearToken, getUserInfoCache, setUserInfoCache, clearUserInfoCache, getWxLoginCode } from '@/utils/auth'
import { setReloginHandler, setSuspendRelogin } from '@/utils/request'
import { EVENTS } from '@/constants/events'
import eventBus from '@/utils/eventBus'

const state = reactive({
  token: getToken(),
  userInfo: getUserInfoCache(),
  initialized: false
})

export const userStore = {
  state,

  // ===== getters =====
  get token() {
    return state.token
  },
  get userInfo() {
    return state.userInfo
  },
  get isLogin() {
    return !!state.token
  },
  get initialized() {
    return state.initialized
  },
  get userId() {
    return state.userInfo ? state.userInfo.userId : null
  },
  get campusId() {
    return state.userInfo ? state.userInfo.campusId : null
  },
  get schoolId() {
    return state.userInfo ? state.userInfo.schoolId : null
  },
  get role() {
    return state.userInfo ? state.userInfo.role : null
  },

  // 入口：App.onLaunch 调用。仅注册重登 handler + 有 token 时恢复资料；
  // 无 token（首次进入/游客）不自动登录，等待用户在登录页主动登录。
  async init() {
    setReloginHandler(() => userStore.silentRelogin())
    setSuspendRelogin(false)
    await userStore.restoreLogin()
    state.initialized = true
  },

  // 恢复登录态：有 token 拉资料；无 token 保持游客（不自动登录）
  async restoreLogin() {
    const token = getToken()
    if (!token) {
      return
    }
    try {
      const info = await authApi.fetchUserProfile()
      userStore.applyUserInfo(info)
    } catch (e) {
      const ok = await userStore.silentRelogin()
      if (!ok) userStore.resetLogin()
    }
  },

  // 主动登录（登录页调用：wx.login → 换 token）
  async loginWithWxCode() {
    try {
      const code = await getWxLoginCode()
      const vo = await authApi.loginWithWxCode(code)
      userStore.applyLogin(vo)
      return vo
    } catch (e) {
      return null
    }
  },

  // 静默重登（401 兜底调用）：仅已有 token 的会话续期，游客不触发自动登录
  async silentRelogin() {
    if (!getToken()) {
      return false
    }
    try {
      const code = await getWxLoginCode()
      const vo = await authApi.loginWithWxCode(code)
      userStore.applyLogin(vo)
      return true
    } catch (e) {
      return false
    }
  },

  // 写入登录结果（UserLoginVO）
  applyLogin(vo) {
    if (!vo || !vo.token) return
    setToken(vo.token)
    state.token = vo.token
    // 登录出参含基础信息，先落缓存；有 campusId 时再补一次完整资料
    const base = {
      userId: vo.userId,
      nickname: vo.nickname,
      avatar: vo.avatar,
      role: vo.role,
      newUser: vo.newUser,
      campusId: vo.campusId
    }
    userStore.applyUserInfo(base)
    eventBus.emit(EVENTS.LOGIN_SUCCESS, base)
    if (vo.campusId) {
      authApi
        .fetchUserProfile()
        .then((full) => userStore.applyUserInfo(full))
        .catch(() => {})
    }
  },

  // 写入/更新用户信息（UserProfileVO，可能缺 campusId 时保留旧值）
  applyUserInfo(info) {
    if (!info) return
    const prev = state.userInfo || {}
    const merged = Object.assign({}, prev, info)
    state.userInfo = merged
    setUserInfoCache(merged)
    eventBus.emit(EVENTS.USER_INFO_UPDATED, merged)
  },

  async fetchUserInfo() {
    const info = await authApi.fetchUserProfile()
    userStore.applyUserInfo(info)
    return info
  },

  async updateProfile(payload) {
    const info = await authApi.updateProfile(payload)
    userStore.applyUserInfo(info)
    return info
  },

  // 切换校区（需要 campusId；schoolId 可选，后端按校区回填）
  async switchCampus(campusId, schoolId) {
    const vo = await authApi.switchCampus(campusId, schoolId)
    if (state.userInfo) {
      state.userInfo = Object.assign({}, state.userInfo, {
        campusId: vo.campusId,
        schoolId: vo.schoolId
      })
      setUserInfoCache(state.userInfo)
    }
    eventBus.emit(EVENTS.CAMPUS_CHANGED, { campusId: vo.campusId, schoolId: vo.schoolId })
    return vo
  },

  // 登出（JWT 无状态，仅清本地 + 广播）
  async logout() {
    userStore.resetLogin()
  },

  resetLogin() {
    clearToken()
    clearUserInfoCache()
    state.token = ''
    state.userInfo = null
    eventBus.emit(EVENTS.LOGOUT)
  }
}

export default userStore
