import request from '@/utils/http'
export const fetchQrConfigPage=(params:Api.QrConfig.QueryParams)=>request.get<Api.Common.JxPageResult<Api.QrConfig.Item>>({url:'/qr-config',params})
export const fetchCreateQrConfig=(params:Api.QrConfig.SaveParams)=>request.post({url:'/qr-config',params,showSuccessMessage:true})
export const fetchUpdateQrConfig=(id:number,params:Api.QrConfig.SaveParams)=>request.put({url:`/qr-config/${id}`,params,showSuccessMessage:true})
export const fetchDeleteQrConfig=(id:number)=>request.del({url:`/qr-config/${id}`,showSuccessMessage:true})
