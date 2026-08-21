// 统一占位提示：当前为待开发功能的轻量反馈，避免各页面重复写 uni.showToast
export function toastTodo(name) {
  uni.showToast({
    title: (name ? name + ' ' : '') + '（待开发）',
    icon: 'none'
  })
}
