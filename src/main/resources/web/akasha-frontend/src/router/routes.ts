import type { RouteRecordRaw } from 'vue-router'

export const routes: RouteRecordRaw[] = [
  // 首页（功能介绍）
  {
    path: '/',
    name: 'Home',
    component: () => import('@/views/Home.vue'),
    meta: { title: '首页', guest: true }
  },
  // 认证页面 (无需登录)
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/auth/Login.vue'),
    meta: { title: '登录', guest: true }
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/auth/Register.vue'),
    meta: { title: '注册', guest: true }
  },

  // 需要登录的页面
  {
    path: '/app',
    component: () => import('@/components/layout/MainLayout.vue'),
    meta: { requiresAuth: true },
    children: [
      {
        path: '',
        redirect: '/app/spaces'
      },
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/Index.vue'),
        meta: { title: '工作台' }
      },
      {
        path: 'spaces',
        name: 'Spaces',
        component: () => import('@/views/space/SpaceSelect.vue'),
        meta: { title: '选择空间' }
      },

      // 团队
      {
        path: 'teams/create',
        name: 'TeamCreate',
        component: () => import('@/views/team/TeamCreate.vue'),
        meta: { title: '创建空间' }
      },
      {
        path: 'teams/:teamId/settings',
        name: 'TeamSettings',
        component: () => import('@/views/team/TeamSettings.vue'),
        meta: { title: '空间设置' }
      },
      {
        path: 'teams/:teamId/members',
        name: 'MemberManage',
        component: () => import('@/views/team/MemberManage.vue'),
        meta: { title: '空间成员' }
      },
      {
        path: 'teams/:teamId/audit-logs',
        name: 'TeamAuditLogs',
        component: () => import('@/views/team/TeamAuditLog.vue'),
        meta: { title: '审计日志' }
      },

      // 知识库
      {
        path: 'kb/create',
        name: 'KbCreate',
        component: () => import('@/views/kb/KbCreate.vue'),
        meta: { title: '创建知识库' }
      },
      {
        path: 'kb/:kbId',
        component: () => import('@/views/kb/KbIndex.vue'),
        meta: { title: '知识库' },
        children: [
          {
            path: 'doc/:docId',
            name: 'KbDocView',
            component: () => import('@/views/doc/DocView.vue'),
            meta: { title: '文档' }
          },
          {
            path: 'doc/:docId/edit',
            name: 'KbDocEdit',
            component: () => import('@/views/doc/DocEdit.vue'),
            meta: { title: '编辑文档' }
          }
        ]
      },
      {
        path: 'kb/:kbId/settings',
        name: 'KbSettings',
        component: () => import('@/views/kb/KbSettings.vue'),
        meta: { title: '知识库设置' }
      },

      // 文档
      {
        path: 'doc/:docId',
        name: 'DocRedirect',
        component: () => import('@/views/doc/DocRedirect.vue'),
        meta: { title: '文档' }
      },
      {
        path: 'doc/:docId/edit',
        name: 'DocEditRedirect',
        component: () => import('@/views/doc/DocRedirect.vue'),
        meta: { title: '编辑文档' }
      },

      // 用户
      {
        path: 'profile',
        name: 'Profile',
        component: () => import('@/views/user/Profile.vue'),
        meta: { title: '个人资料' }
      },
      {
        path: 'settings',
        name: 'Settings',
        component: () => import('@/views/user/Settings.vue'),
        meta: { title: '账号设置' }
      },

      // 模板
      {
        path: 'templates',
        name: 'Templates',
        component: () => import('@/views/template/TemplateList.vue'),
        meta: { title: '模板中心' }
      }
    ]
  },

  // 管理后台 (需要管理员)
  {
    path: '/admin',
    component: () => import('@/views/admin/AdminLayout.vue'),
    meta: { requiresAuth: true, requiresAdmin: true },
    children: [
      {
        path: '',
        redirect: '/admin/users'
      },
      {
        path: 'users',
        name: 'AdminUsers',
        component: () => import('@/views/admin/UserManage.vue'),
        meta: { title: '用户管理' }
      },
      {
        path: 'stats',
        name: 'AdminStats',
        component: () => import('@/views/admin/SystemStats.vue'),
        meta: { title: '系统统计' }
      },
      {
        path: 'templates',
        name: 'AdminTemplates',
        component: () => import('@/views/admin/TemplateReview.vue'),
        meta: { title: '模板审核' }
      },
      {
        path: 'template-categories',
        name: 'AdminTemplateCategories',
        component: () => import('@/views/admin/TemplateCategoryManage.vue'),
        meta: { title: '模板分类' }
      }
    ]
  },

  // 404
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/views/NotFound.vue'),
    meta: { title: '页面不存在' }
  }
]
