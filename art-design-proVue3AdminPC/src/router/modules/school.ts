import { AppRouteRecord } from '@/types/router'

export const schoolRoutes: AppRouteRecord = {
  path: '/school',
  name: 'School',
  component: '/index/index',
  redirect: '/school/list',
  meta: {
    title: 'menus.school.title',
    icon: 'ri:school-line',
    roles: ['super_admin', 'admin', 'operator', 'campus_admin']
  },
  children: [
    {
      path: 'list',
      name: 'SchoolList',
      component: '/school/index',
      meta: {
        title: 'menus.school.list',
        icon: 'ri:building-2-line',
        keepAlive: true,
        roles: ['super_admin', 'admin', 'operator', 'campus_admin']
      }
    },
    {
      path: 'campus',
      name: 'SchoolCampus',
      component: '/school/campus',
      meta: {
        title: 'menus.school.campus',
        icon: 'ri:building-line',
        keepAlive: true,
        roles: ['super_admin', 'admin', 'operator', 'campus_admin']
      }
    },
    {
      path: 'major',
      name: 'SchoolMajor',
      component: '/school/major',
      meta: {
        title: 'menus.school.major',
        icon: 'ri:graduation-cap-line',
        keepAlive: true,
        roles: ['super_admin', 'admin', 'operator', 'campus_admin']
      }
    }
  ]
}
