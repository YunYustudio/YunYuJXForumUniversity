// 用户模块（api/user.js）
// 网关路径前缀 /wechatapi/user → 后端 /api/user
import { post, get, put } from '@/utils/request'

// 微信 code 登录，换取 JWT（UserLoginVO: token/expiresIn/userId/nickname/avatar/role/newUser/campusId）
export function loginWithWxCode(code, nickname, avatar) {
  const body = { code }
  if (nickname) body.nickname = nickname
  if (avatar) body.avatar = avatar
  return post('/wechatapi/user/login', body, { auth: false })
}

// 我的资料（UserProfileVO）
export function fetchUserProfile() {
  return get('/wechatapi/user/me')
}

// 他人公开资料（UserProfileVO，游客可访问；登录态下 viewerId 用于学号脱敏判断）
export function fetchUserPublicProfile(userId) {
  return get('/wechatapi/user/' + userId, null, { auth: 'optional', silent: true })
}

// 更新资料（UpdateProfileRequest → UserProfileVO）
export function updateProfile(payload) {
  return put('/wechatapi/user/profile', payload)
}

// 切换校区（SwitchCampusRequest → SwitchCampusVO）
export function switchCampus(campusId, schoolId) {
  const body = { campusId }
  if (schoolId != null) body.schoolId = schoolId
  return post('/wechatapi/user/switch-campus', body)
}

// 我的粉丝（PageResult<UserBriefVO>；个人中心统计格取 total）
export function fetchFollowers(page = 1, size = 20) {
  return get('/wechatapi/user/followers', { page, size }, { silent: true })
}

// 我关注的人（PageResult<UserBriefVO>；个人中心统计格取 total）
export function fetchFollowing(page = 1, size = 20) {
  return get('/wechatapi/user/following', { page, size }, { silent: true })
}
