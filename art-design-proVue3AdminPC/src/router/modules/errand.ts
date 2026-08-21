import { AppRouteRecord } from '@/types/router'

export const errandRoutes: AppRouteRecord = {
  path: '/errand',
  name: 'Errand',
  component: '/index/index',
  meta: {
    title: 'menus.errand.title',
    icon: 'ri:bike-line',
    roles: ['super_admin', 'admin', 'operator', 'auditor', 'campus_admin']
  },
  children: [
    {
      path: 'order',
      name: 'ErrandOrder',
      component: '/errand/order',
      meta: {
        title: 'menus.errand.order',
        icon: 'ri:file-list-3-line',
        keepAlive: true,
        roles: ['super_admin', 'admin', 'operator', 'auditor', 'campus_admin']
      }
    },
    {
      path: 'review',
      name: 'ErrandReview',
      component: '/errand/review',
      meta: {
        title: 'menus.errand.review',
        icon: 'ri:star-line',
        keepAlive: true,
        roles: ['super_admin', 'admin', 'operator', 'auditor']
      }
    },
    {
      path: 'runner',
      name: 'ErrandRunner',
      component: '/errand/runner',
      meta: {
        title: 'menus.errand.runner',
        icon: 'ri:run-line',
        keepAlive: true,
        roles: ['super_admin', 'admin', 'operator', 'auditor']
      }
    }
  ]
}
