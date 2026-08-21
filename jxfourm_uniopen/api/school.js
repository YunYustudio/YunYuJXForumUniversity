// 学校/校区模块（api/school.js）
// 网关路径前缀 /wechatapi/schools → 后端 /api/schools（游客可访问，注册引导先选学校）
import { get } from '@/utils/request'

// 学校四层树（List<SchoolTreeVO>：school → campuses + colleges(→majors)）
export function fetchSchoolTree() {
  return get('/wechatapi/schools/tree', null, { auth: false })
}

// 某学校校区列表（List<CampusVO>）
export function fetchCampuses(schoolId) {
  return get('/wechatapi/schools/' + schoolId + '/campuses', null, { auth: false })
}

// 某学校院系列表（List<CollegeVO>：含 majors）
export function fetchColleges(schoolId) {
  return get('/wechatapi/schools/' + schoolId + '/colleges', null, { auth: false })
}
