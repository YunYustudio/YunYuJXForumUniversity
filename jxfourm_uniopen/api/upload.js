// 文件上传模块（api/upload.js）
// 网关路径前缀 /wechatapi/upload → 后端 /api/upload
// 单文件字段名 file；批量字段名 files（最多 9）。返回 FileUploadVO{url} / List<FileUploadVO>。
import { resolveBaseUrl } from '@/constants/env'
import { getToken } from '@/utils/auth'
import { isSuccess } from '@/constants/code'

function buildHeader() {
  const header = {}
  const token = getToken()
  if (token) header['Authorization'] = 'Bearer ' + token
  return header
}

function parseUpload(res, silent) {
  return new Promise((resolve, reject) => {
    if (res.statusCode === 200) {
      let body = null
      try {
        body = JSON.parse(res.data)
      } catch (e) {
        body = null
      }
      if (body && isSuccess(body.code)) {
        resolve(body.data)
        return
      }
      const msg = (body && body.message) || '上传失败'
      if (!silent) uni.showToast({ title: msg, icon: 'none' })
      reject(new Error(msg))
      return
    }
    const msg = '上传失败(' + res.statusCode + ')'
    if (!silent) uni.showToast({ title: msg, icon: 'none' })
    reject(new Error(msg))
  })
}

// 单图上传，返回 url 字符串
export function uploadImage(filePath, name = 'file') {
  return new Promise((resolve, reject) => {
    uni.uploadFile({
      url: resolveBaseUrl() + '/wechatapi/upload',
      filePath,
      name,
      header: buildHeader(),
      success: (res) => parseUpload(res).then(resolve).catch(reject),
      fail: (err) => {
        uni.showToast({ title: '上传失败，请重试', icon: 'none' })
        reject(err)
      }
    })
  })
}

// 批量上传，返回 url 字符串数组（最多 9）
export function uploadBatch(filePaths) {
  const list = (filePaths || []).slice(0, 9)
  return new Promise((resolve, reject) => {
    uni.uploadFile({
      url: resolveBaseUrl() + '/wechatapi/upload/batch',
      files: list.map((p) => ({ name: 'files', uri: p })),
      header: buildHeader(),
      success: (res) => parseUpload(res).then(resolve).catch(reject),
      fail: (err) => {
        uni.showToast({ title: '上传失败，请重试', icon: 'none' })
        reject(err)
      }
    })
  })
}
