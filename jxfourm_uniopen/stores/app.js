// 全局 app store：系统配置（SysConfigPublicVO 只读子集）+ 选中校区/学校（持久化）。
// 游客态下 feed/板块等需要 schoolId/campusId：优先用登录用户归属，其次用用户上次选择的校区。
import { reactive } from 'vue'
import * as configApi from '@/api/config'
import * as schoolApi from '@/api/school'
import { CACHE_KEYS } from '@/constants/cache'
import { EVENTS } from '@/constants/events'
import { resolveBaseUrl } from '@/constants/env'
import eventBus from '@/utils/eventBus'

// 云配置未设置品牌时的兜底值（仅作为默认展示，非硬编码视觉样式）
const FALLBACK_BRAND_NAME = 'JX蕴宇论坛'
const FALLBACK_LOGO = '/static/logo.png'

function readCache(key) {
  try {
    return uni.getStorageSync(key) || null
  } catch (e) {
    return null
  }
}
function writeCache(key, val) {
  try {
    if (val == null) uni.removeStorageSync(key)
    else uni.setStorageSync(key, val)
  } catch (e) {
    // ignore
  }
}

const state = reactive({
  config: null, // SysConfigPublicVO
  configLoadedAt: 0,
  schoolTree: [], // 学校四层树（注册引导/切换校区用）
  schoolTreeLoadedAt: 0,
  schoolId: readCache(CACHE_KEYS.SCHOOL_ID),
  campusId: readCache(CACHE_KEYS.CAMPUS_ID)
})

export const appStore = {
  state,

  get config() {
    return state.config
  },
  /**
   * 云配置的小程序昵称（品牌名）。
   * 优先取后端 SysConfigPublicVO.brandName，未配置时回退默认名。
   */
  get brandName() {
    const cfg = state.config
    const name = cfg && cfg.brandName ? String(cfg.brandName).trim() : ''
    return name || FALLBACK_BRAND_NAME
  },
  /**
   * 云配置的小程序 Logo 图标地址。
   * 优先取后端 SysConfigPublicVO.logoUrl：
   * - 绝对 http(s) 直用；- 相对路径（如 /uploads/xxx.png）拼网关基址，避免小程序端裂图；
   * - 未配置时回退本地静态 logo。
   */
  get logoUrl() {
    const cfg = state.config
    const raw = cfg && cfg.logoUrl ? String(cfg.logoUrl).trim() : ''
    if (!raw) return FALLBACK_LOGO
    if (/^https?:\/\//i.test(raw)) return raw
    return resolveBaseUrl() + raw
  },
  get schoolTree() {
    return state.schoolTree
  },
  get selectedSchoolId() {
    return state.schoolId
  },
  get selectedCampusId() {
    return state.campusId
  },

  // 拉取系统配置（TTL 5 分钟）
  async fetchConfig(force) {
    const now = Date.now()
    if (!force && state.config && now - state.configLoadedAt < 5 * 60 * 1000) {
      return state.config
    }
    const cfg = await configApi.fetchPublicConfig()
    state.config = cfg
    state.configLoadedAt = now
    return cfg
  },

  // 拉取学校四层树（TTL 10 分钟）
  async fetchSchoolTree(force) {
    const now = Date.now()
    if (!force && state.schoolTree.length && now - state.schoolTreeLoadedAt < 10 * 60 * 1000) {
      return state.schoolTree
    }
    const tree = await schoolApi.fetchSchoolTree()
    state.schoolTree = tree || []
    state.schoolTreeLoadedAt = now
    return state.schoolTree
  },

  // 用户登录后同步其归属校区/学校
  syncFromUser(userInfo) {
    if (userInfo && userInfo.campusId) {
      state.campusId = userInfo.campusId
      writeCache(CACHE_KEYS.CAMPUS_ID, userInfo.campusId)
    }
    if (userInfo && userInfo.schoolId) {
      state.schoolId = userInfo.schoolId
      writeCache(CACHE_KEYS.SCHOOL_ID, userInfo.schoolId)
    }
  },

  // 显式选择校区（游客/切换校区页）
  setSelection(schoolId, campusId) {
    if (schoolId != null) {
      state.schoolId = schoolId
      writeCache(CACHE_KEYS.SCHOOL_ID, schoolId)
    }
    if (campusId != null) {
      state.campusId = campusId
      writeCache(CACHE_KEYS.CAMPUS_ID, campusId)
    }
    eventBus.emit(EVENTS.CAMPUS_CHANGED, { schoolId, campusId })
  },

  // 当前有效校区（登录归属优先，降级到选择）
  effectiveCampusId(userCampusId) {
    return userCampusId || state.campusId || null
  },
  effectiveSchoolId(userSchoolId) {
    return userSchoolId || state.schoolId || null
  }
}

eventBus.on(EVENTS.LOGIN_SUCCESS, (info) => appStore.syncFromUser(info))
eventBus.on(EVENTS.USER_INFO_UPDATED, (info) => appStore.syncFromUser(info))
eventBus.on(EVENTS.CAMPUS_CHANGED, ({ schoolId, campusId }) => {
  if (schoolId != null) {
    state.schoolId = schoolId
    writeCache(CACHE_KEYS.SCHOOL_ID, schoolId)
  }
  if (campusId != null) {
    state.campusId = campusId
    writeCache(CACHE_KEYS.CAMPUS_ID, campusId)
  }
})

export default appStore
