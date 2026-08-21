// 微信官方隐私保护能力接入（对应微信后台已审核通过的《用户隐私保护指引》）。
// 依据微信官方文档：
//  - wx.getPrivacySetting：读取隐私保护指引配置
//  - wx.requirePrivacyAuthorize：在敏感接口前主动触发隐私授权弹窗
// 小程序需在微信后台开启「用户隐私保护指引」，并声明 __usePrivacyCheck__: true
// （uni-app 工程配在 manifest.json 的 mp-weixin 段，编译进 app.json）。

function isWx() {
  // #ifdef MP-WEIXIN
  return typeof wx !== 'undefined' && typeof wx.getPrivacySetting === 'function'
  // #endif
  // #ifndef MP-WEIXIN
  return false
  // #endif
}

// 读取微信隐私保护指引配置；未配置或环境不支持返回 null。
export function getPrivacySetting() {
  return new Promise((resolve) => {
    if (!isWx()) return resolve(null)
    wx.getPrivacySetting({
      success: (res) => resolve(res),
      fail: () => resolve(null)
    })
  })
}

// 打开微信官方《用户隐私保护指引》详情页（即小程序后台审核通过的那份）。
// 用户可在其中查看完整隐私政策条款，无需小程序自建隐私页面。
export function openPrivacyContract() {
  return new Promise((resolve, reject) => {
    if (!isWx()) return reject(new Error('非微信环境无法打开隐私指引'))
    uni.openPrivacyContract({
      success: () => resolve(),
      fail: (err) => reject(err)
    })
  })
}

// 在敏感接口（如 chooseImage）调用前主动触发隐私授权。
// 需要授权时弹起微信官方弹窗，拒绝则 reject（调用方应取消后续操作）；
// 无需授权或环境不支持则直接 resolve，保持兼容。
export function requirePrivacy() {
  return new Promise((resolve, reject) => {
    if (!isWx()) return resolve()
    wx.getPrivacySetting({
      success: (res) => {
        if (res && res.needAuthorization) {
          wx.requirePrivacyAuthorize({
            success: () => resolve(),
            fail: () => reject(new Error('隐私授权未通过'))
          })
        } else {
          resolve()
        }
      },
      fail: () => resolve()
    })
  })
}