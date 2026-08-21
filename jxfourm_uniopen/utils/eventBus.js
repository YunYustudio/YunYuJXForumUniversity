// 事件总线：封装 uni.$emit / $on / $off。
// 订阅返回「取消订阅函数」，组件 onUnload/onHide 时必须 off，防泄漏与旧页重复触发。
export function on(name, handler) {
  uni.$on(name, handler)
  return function off() {
    uni.$off(name, handler)
  }
}

export function emit(name, payload) {
  uni.$emit(name, payload)
}

export function off(name, handler) {
  uni.$off(name, handler)
}

export default { on, emit, off }
