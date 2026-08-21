// 社交关系模块（api/social.js）
// 网关路径前缀 /wechatapi/user → 后端 /api/user
import { post, del, get } from '@/utils/request'

// 关注 / 取消关注（Void，幂等）
export function followUser(targetUserId) {
  return post('/wechatapi/user/follow/' + targetUserId)
}
export function unfollowUser(targetUserId) {
  return del('/wechatapi/user/follow/' + targetUserId)
}

// 拉黑 / 取消拉黑（Void，幂等）
export function blockUser(targetUserId) {
  return post('/wechatapi/user/block/' + targetUserId)
}
export function unblockUser(targetUserId) {
  return del('/wechatapi/user/block/' + targetUserId)
}

// 我关注的人 / 我的粉丝 / 我拉黑的人（PageResult<UserBriefVO>）
export function fetchFollowing(page = 1, size = 20) {
  return get('/wechatapi/user/following', { page, size })
}
export function fetchFollowers(page = 1, size = 20) {
  return get('/wechatapi/user/followers', { page, size })
}
export function fetchBlocked(page = 1, size = 20) {
  return get('/wechatapi/user/blocked', { page, size })
}

// 与目标用户的关系（游客可访问，RelationVO；登录态下返回 following/blocking 等真实关系，故有 token 就带上）
export function fetchRelation(targetUserId) {
  return get('/wechatapi/user/relation/' + targetUserId)
}
