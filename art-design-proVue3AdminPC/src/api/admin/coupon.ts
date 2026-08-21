import request from '@/utils/http'

/** 优惠券模板列表 */
export function fetchCouponTemplatePage(params: Api.Coupon.QueryParams) {
  return request.get<Api.Common.JxPageResult<Api.Coupon.Item>>({
    url: '/coupon-template',
    params
  })
}

/** 新建模板 */
export function fetchCreateCouponTemplate(params: Api.Coupon.SaveParams) {
  return request.post<null>({
    url: '/coupon-template',
    params,
    showSuccessMessage: true
  })
}

/** 编辑模板 */
export function fetchUpdateCouponTemplate(id: number, params: Api.Coupon.SaveParams) {
  return request.put<null>({
    url: `/coupon-template/${id}`,
    params,
    showSuccessMessage: true
  })
}

/** 删除模板（软删） */
export function fetchDeleteCouponTemplate(id: number) {
  return request.del<null>({
    url: `/coupon-template/${id}`,
    showSuccessMessage: true
  })
}
