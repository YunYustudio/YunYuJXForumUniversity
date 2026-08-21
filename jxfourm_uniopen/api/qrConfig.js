import request from '@/utils/request'
export function fetchGroupQr(data) { return request.get('/wechatapi/qr-config', data, { auth: false }) }
