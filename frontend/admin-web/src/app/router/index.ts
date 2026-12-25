import { createRouter, createWebHistory } from 'vue-router'
import { useSessionStore } from '../../stores/session'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'login',
      component: () => import('../../views/LoginView.vue'),
      meta: { public: true },
    },
    {
      path: '/platform',
      component: () => import('../../components/layout/PlatformLayout.vue'),
      meta: { permission: 'organization:read' },
      children: [
        {
          path: '',
          component: () => import('../../views/ManagementHomeView.vue'),
          props: { title: '平台管理工作台' },
        },
        {
          path: 'organizations',
          component: () => import('../../views/OrganizationAdminView.vue'),
        },
        {
          path: 'products',
          component: () => import('../../views/ProductAdminView.vue'),
        },
        {
          path: 'product-reviews',
          component: () => import('../../views/ProductModerationView.vue'),
          meta: { permission: 'product:moderation:review' },
        },
        {
          path: 'dictionaries',
          component: () => import('../../views/DictionaryAdminView.vue'),
        },
        {
          path: 'reviews',
          component: () => import('../../views/ReviewAdminView.vue'),
        },
        {
          path: 'inventory',
          component: () => import('../../views/InventoryAdminView.vue'),
        },
        {
          path: 'orders',
          component: () => import('../../views/OrderAdminView.vue'),
        },
        {
          path: 'logistics',
          component: () => import('../../views/LogisticsAdminView.vue'),
        },
        {
          path: 'aftersales',
          component: () => import('../../views/AftersaleAdminView.vue'),
        },
        {
          path: 'payments',
          component: () => import('../../views/PaymentConfigView.vue'),
        },
        {
          path: 'freight',
          component: () => import('../../views/FreightConfigView.vue'),
          meta: { permission: 'config:read' },
        },
      ],
    },
    {
      path: '/village',
      component: () => import('../../components/layout/VillageLayout.vue'),
      meta: { permission: 'village:read' },
      children: [
        {
          path: '',
          component: () => import('../../views/ManagementHomeView.vue'),
          props: { title: '村级管理工作台' },
        },
        {
          path: 'products',
          component: () => import('../../views/ProductAdminView.vue'),
        },
        {
          path: 'dictionaries',
          component: () => import('../../views/DictionaryAdminView.vue'),
        },
        {
          path: 'reviews',
          component: () => import('../../views/ReviewAdminView.vue'),
        },
        {
          path: 'inventory',
          component: () => import('../../views/InventoryAdminView.vue'),
        },
        {
          path: 'orders',
          component: () => import('../../views/OrderAdminView.vue'),
        },
        {
          path: 'logistics',
          component: () => import('../../views/LogisticsAdminView.vue'),
        },
        {
          path: 'aftersales',
          component: () => import('../../views/AftersaleAdminView.vue'),
        },
      ],
    },
    {
      path: '/gac',
      component: () => import('../../components/layout/AutomobileLayout.vue'),
      meta: { permission: 'gac:access' },
      children: [
        {
          path: '',
          component: () => import('../../views/ManagementHomeView.vue'),
          props: { title: '广汽管理工作台' },
        },
      ],
    },
    {
      path: '/',
      redirect: '/platform',
    },
  ],
})

router.beforeEach(async (to) => {
  if (to.meta.public) {
    return true
  }
  const session = useSessionStore()
  if (!session.authenticated) {
    return { name: 'login' }
  }
  if (!session.permissions.length) {
    try {
      await session.loadPermissions()
    } catch {
      session.clear()
      return { name: 'login' }
    }
  }
  if (
    session.permissions.includes('village:read')
    && !session.accessibleVillages.length
  ) {
    try {
      await session.loadAccessibleVillages()
    } catch {
      session.accessibleVillages = []
    }
  }
  const permission = to.meta.permission as string | undefined
  if (permission && !session.permissions.includes(permission)) {
    return { name: 'login' }
  }
  return true
})

export default router



