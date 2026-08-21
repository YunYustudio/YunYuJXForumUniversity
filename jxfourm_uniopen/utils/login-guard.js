import { userStore } from '@/stores/user'

let prompting = false

export function requireLogin(action = '使用该功能') {
  if (userStore.isLogin) return true
  if (prompting) return false

  prompting = true
  uni.showModal({
    title: '登录后继续',
    content: action + '需要登录，是否现在登录？',
    confirmText: '去登录',
    cancelText: '继续逛逛',
    complete: (res) => {
      prompting = false
      if (res.confirm) uni.navigateTo({ url: '/pages/login/login' })
    }
  })
  return false
}

export default requireLogin
