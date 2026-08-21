import request from '@/utils/http'

export interface ContentSecurityTestResult {
  type: 'text' | 'image'
  result: 'pass' | 'review' | 'risky'
  elapsedMs: number
  checkedAt: string
}

export function testContentSecurityText(params: { content: string; openId: string }) {
  return request.post<ContentSecurityTestResult>({
    url: '/content-security/test/text',
    params,
    showSuccessMessage: false
  })
}

export function testContentSecurityImage(file: File, openId: string) {
  const formData = new FormData()
  formData.append('file', file)
  formData.append('openId', openId)
  return request.post<ContentSecurityTestResult>({
    url: '/content-security/test/image',
    data: formData,
    showSuccessMessage: false
  })
}
