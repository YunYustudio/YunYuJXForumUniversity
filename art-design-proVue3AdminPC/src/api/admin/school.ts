import request from '@/utils/http'

/** 后台学校整树 */
export function fetchSchoolTree() {
  return request.get<Api.School.TreeItem[]>({
    url: '/schools/tree'
  })
}

/** 新增学校 */
export function fetchCreateSchool(params: Api.School.SchoolSaveParams) {
  return request.post<null>({
    url: '/schools',
    params,
    showSuccessMessage: true
  })
}

/** 修改学校 */
export function fetchUpdateSchool(id: number, params: Api.School.SchoolSaveParams) {
  return request.put<null>({
    url: `/schools/${id}`,
    params,
    showSuccessMessage: true
  })
}

/** 删除学校 */
export function fetchDeleteSchool(id: number) {
  return request.del<null>({
    url: `/schools/${id}`,
    showSuccessMessage: true
  })
}

/** 新增校区 */
export function fetchCreateCampus(params: Api.School.CampusSaveParams) {
  return request.post<null>({
    url: '/schools/campuses',
    params,
    showSuccessMessage: true
  })
}

/** 修改校区 */
export function fetchUpdateCampus(id: number, params: Api.School.CampusSaveParams) {
  return request.put<null>({
    url: `/schools/campuses/${id}`,
    params,
    showSuccessMessage: true
  })
}

/** 删除校区 */
export function fetchDeleteCampus(id: number) {
  return request.del<null>({
    url: `/schools/campuses/${id}`,
    showSuccessMessage: true
  })
}

/** 新增院系 */
export function fetchCreateCollege(params: Api.School.CollegeSaveParams) {
  return request.post<null>({
    url: '/schools/colleges',
    params,
    showSuccessMessage: true
  })
}

/** 修改院系 */
export function fetchUpdateCollege(id: number, params: Api.School.CollegeSaveParams) {
  return request.put<null>({
    url: `/schools/colleges/${id}`,
    params,
    showSuccessMessage: true
  })
}

/** 删除院系 */
export function fetchDeleteCollege(id: number) {
  return request.del<null>({
    url: `/schools/colleges/${id}`,
    showSuccessMessage: true
  })
}

/** 新增专业 */
export function fetchCreateMajor(params: Api.School.MajorSaveParams) {
  return request.post<null>({
    url: '/schools/majors',
    params,
    showSuccessMessage: true
  })
}

/** 修改专业 */
export function fetchUpdateMajor(id: number, params: Api.School.MajorSaveParams) {
  return request.put<null>({
    url: `/schools/majors/${id}`,
    params,
    showSuccessMessage: true
  })
}

/** 删除专业 */
export function fetchDeleteMajor(id: number) {
  return request.del<null>({
    url: `/schools/majors/${id}`,
    showSuccessMessage: true
  })
}
