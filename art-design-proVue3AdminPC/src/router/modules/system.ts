import { AppRouteRecord } from '@/types/router'

export const systemRoutes: AppRouteRecord = {
  path: '/system',
  name: 'System',
  component: '/index/index',
  meta: {
    title: 'menus.system.title',
    icon: 'ri:user-3-line',
    roles: ['super_admin', 'admin']
  },
  children: [
    {
      path: 'config',
      name: 'SystemConfig',
      component: '/system/config',
      meta: {
        title: 'menus.system.config',
        icon: 'ri:settings-3-line',
        keepAlive: true,
        roles: ['super_admin', 'admin']
      }
    },
    {
      path: 'content-security-test',
      name: 'ContentSecurityTest',
      component: '/system/content-security-test',
      meta: {
        title: 'UGC安全测试',
        icon: 'ri:shield-check-line',
        keepAlive: true,
        roles: ['super_admin', 'admin']
      }
    },
    {
      path: 'user',
      name: 'User',
      component: '/system/user',
      meta: {
        title: 'menus.system.user',
        icon: 'ri:user-line',
        keepAlive: true,
        roles: ['super_admin', 'admin'],
        isHide: true
      }
    },
    {
      path: 'role',
      name: 'Role',
      component: '/system/role',
      meta: {
        title: 'menus.system.role',
        icon: 'ri:user-settings-line',
        keepAlive: true,
        roles: ['super_admin', 'admin']
      }
    },
    {
      path: 'admin-user',
      name: 'AdminUser',
      component: '/system/admin-user',
      meta: {
        title: 'menus.system.adminUser',
        icon: 'ri:admin-line',
        keepAlive: true,
        roles: ['super_admin', 'admin']
      }
    },
    {
      path: 'log',
      name: 'SystemLog',
      component: '/system/log',
      meta: {
        title: 'menus.system.log',
        icon: 'ri:file-list-line',
        keepAlive: true,
        roles: ['super_admin', 'admin']
      }
    },
    {
      path: 'user-center',
      name: 'UserCenter',
      component: '/system/user-center',
      meta: {
        title: 'menus.system.userCenter',
        icon: 'ri:user-line',
        isHide: true,
        keepAlive: true,
        isHideTab: true
      }
    },
    {
      path: 'menu',
      name: 'Menus',
      component: '/system/menu',
      meta: {
        title: 'menus.system.menu',
        icon: 'ri:menu-line',
        keepAlive: true,
        roles: ['R_SUPER'],
        authList: [
          { title: '新增', authMark: 'add' },
          { title: '编辑', authMark: 'edit' },
          { title: '删除', authMark: 'delete' }
        ]
      }
    }
  ]
}
