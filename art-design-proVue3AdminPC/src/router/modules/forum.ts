import { AppRouteRecord } from '@/types/router'

export const forumRoutes: AppRouteRecord = {
  path: '/forum',
  name: 'Forum',
  component: '/index/index',
  meta: {
    title: 'menus.forum.title',
    icon: 'ri:chat-3-line',
    roles: ['super_admin', 'admin', 'operator', 'auditor', 'campus_admin']
  },
  children: [
    {
      path: 'user',
      name: 'ForumUser',
      component: '/forum/user',
      meta: {
        title: 'menus.forum.user',
        icon: 'ri:user-3-line',
        keepAlive: true,
        roles: ['super_admin', 'admin', 'operator', 'auditor', 'campus_admin']
      }
    },
    {
      path: 'post',
      name: 'ForumPost',
      component: '/forum/post',
      meta: {
        title: 'menus.forum.post',
        icon: 'ri:article-line',
        keepAlive: true,
        roles: ['super_admin', 'admin', 'operator', 'auditor', 'campus_admin']
      }
    },
    {
      path: 'comment',
      name: 'ForumComment',
      component: '/forum/comment',
      meta: {
        title: 'menus.forum.comment',
        icon: 'ri:message-3-line',
        keepAlive: true,
        roles: ['super_admin', 'admin', 'operator', 'auditor', 'campus_admin']
      }
    },
    {
      path: 'report',
      name: 'ForumReport',
      component: '/forum/report',
      meta: {
        title: 'menus.forum.report',
        icon: 'ri:flag-line',
        keepAlive: true,
        roles: ['super_admin', 'admin', 'operator', 'auditor', 'campus_admin']
      }
    },
    {
      path: 'board',
      name: 'ForumBoard',
      component: '/forum/board',
      meta: {
        title: 'menus.forum.board',
        icon: 'ri:grid-line',
        keepAlive: true,
        roles: ['super_admin', 'admin', 'operator']
      }
    },
    {
      path: 'content-filter',
      name: 'ForumContentFilter',
      component: '/forum/content-filter',
      meta: {
        title: 'menus.forum.contentFilter',
        icon: 'ri:filter-line',
        keepAlive: true,
        roles: ['super_admin', 'admin', 'operator']
      }
    }
  ]
}
