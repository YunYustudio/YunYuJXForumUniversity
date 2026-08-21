import { AppRouteRecord } from '@/types/router'

export const operationRoutes: AppRouteRecord = {
  path: '/operation',
  name: 'Operation',
  component: '/index/index',
  meta: {
    title: 'menus.operation.title',
    icon: 'ri:megaphone-line',
    roles: ['super_admin', 'admin', 'operator']
  },
  children: [
    {
      path: 'coupon',
      name: 'OperationCoupon',
      component: '/operation/coupon',
      meta: {
        title: 'menus.operation.coupon',
        icon: 'ri:ticket-2-line',
        keepAlive: true,
        roles: ['super_admin', 'admin', 'operator']
      }
    },
    {
      path: 'activity',
      name: 'OperationActivity',
      component: '/operation/activity',
      meta: {
        title: 'menus.operation.activity',
        icon: 'ri:calendar-event-line',
        keepAlive: true,
        roles: ['super_admin', 'admin', 'operator']
      }
    },
    {
      path: 'guide',
      name: 'OperationGuide',
      component: '/operation/guide',
      meta: {
        title: 'menus.operation.guide',
        icon: 'ri:book-2-line',
        keepAlive: true,
        roles: ['super_admin', 'admin', 'operator']
      }
    },
    {
      path: 'banner',
      name: 'OperationBanner',
      component: '/operation/banner',
      meta: {
        title: 'menus.operation.banner',
        icon: 'ri:gallery-line',
        keepAlive: true,
        roles: ['super_admin', 'admin', 'operator']
      }
    },
    { path: 'qr-config', name: 'OperationQrConfig', component: '/operation/qr-config', meta: { title: 'menus.operation.qrConfig', icon: 'ri:qr-code-line', roles: ['super_admin','admin','operator'] } },
    {
      path: 'broadcast',
      name: 'OperationBroadcast',
      component: '/operation/broadcast',
      meta: {
        title: 'menus.operation.broadcast',
        icon: 'ri:notification-3-line',
        keepAlive: true,
        roles: ['super_admin', 'admin', 'operator']
      }
    },
    {
      path: 'push',
      name: 'OperationPush',
      component: '/operation/push',
      meta: {
        title: 'menus.operation.push',
        icon: 'ri:send-plane-line',
        keepAlive: true,
        roles: ['super_admin', 'admin', 'operator']
      }
    },
    {
      path: 'subscription',
      name: 'OperationSubscription',
      component: '/operation/subscription',
      meta: {
        title: 'menus.operation.subscription',
        icon: 'ri:message-2-line',
        keepAlive: true,
        roles: ['super_admin', 'admin', 'operator']
      }
    }
  ]
}
