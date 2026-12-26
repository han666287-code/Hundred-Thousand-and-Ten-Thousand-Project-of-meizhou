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
        {
          path: 'config-boundaries',
          component: () => import(
            '../../modules/system/views/ConfigurationBoundaryView.vue'
          ),
          meta: { permission: 'config:read' },
        },
        {
          path: 'government-columns',
          component: () => import(
            '../../modules/government/views/GovernmentColumnsView.vue'
          ),
          meta: { permission: 'government:read' },
        },
        {
          path: 'automobile',
          component: () => import(
            '../../modules/automobile/views/AutomobileWorkbenchView.vue'
          ),
          props: { workspace: 'PLATFORM' },
          meta: { permission: 'automobile:read' },
        },
        {
          path: 'tourism-content',
          component: () => import(
            '../../modules/tourism/views/TourismContentView.vue'
          ),
          props: { workspace: 'PLATFORM' },
          meta: { permission: 'tourism:read' },
        },
        {
          path: 'tourism-collection-boundary',
          component: () => import(
            '../../modules/system/views/BlockedCapabilityView.vue'
          ),
          props: {
            title: '文旅外部采集',
            gapCode: 'GAP-017',
            status: '来源许可、采集任务和候选审核规则未确认',
            detail: '当前不提供来源登记、外部抓取、候选生成或自动发布入口；商品采集保持禁止。',
          },
          meta: { permission: 'tourism:read' },
        },
        {
          path: 'analytics',
          component: () => import(
            '../../modules/analytics/views/AnalyticsView.vue'
          ),
          props: { mode: 'PLATFORM' },
          meta: { permission: 'analytics:read' },
        },
        {
          path: 'shares',
          component: () => import(
            '../../modules/shares/views/ShareAdminView.vue'
          ),
          props: { workspace: 'PLATFORM' },
          meta: { permission: 'share:read' },
        },
        {
          path: 'announcements',
          component: () => import(
            '../../modules/messages/views/AnnouncementManagementView.vue'
          ),
          meta: { permission: 'announcement:read' },
        },
        {
          path: 'teacher-wallets',
          component: () => import(
            '../../modules/teacher-wallet/views/TeacherWalletView.vue'
          ),
          meta: {
            anyPermissions: [
              'teacher:wallet:read',
              'teacher:wallet:report:read',
              'teacher:wallet:issue:request',
              'teacher:wallet:migrate',
              'teacher:wallet:correct:request',
            ],
          },
        },
        {
          path: 'finance',
          component: () => import('../../modules/finance/views/FinanceView.vue'),
          meta: {
            anyPermissions: [
              'finance:commission:read',
              'finance:report:read',
            ],
          },
        },
        {
          path: 'reconciliation',
          component: () => import(
            '../../modules/reconciliation/views/ReconciliationView.vue'
          ),
          meta: {
            anyPermissions: [
              'payment:reconciliation:read',
              'finance:commission:read',
            ],
          },
        },
        {
          path: 'operations',
          component: () => import(
            '../../modules/village-operations/views/VillageOperationsView.vue'
          ),
          meta: {
            anyPermissions: [
              'village:operations:read',
              'village:supervision:read',
            ],
          },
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
        {
          path: 'finance',
          component: () => import('../../modules/finance/views/FinanceView.vue'),
          meta: {
            anyPermissions: [
              'finance:commission:read',
              'finance:report:read',
            ],
          },
        },
        {
          path: 'operations',
          component: () => import(
            '../../modules/village-operations/views/VillageOperationsView.vue'
          ),
          meta: {
            anyPermissions: [
              'village:operations:read',
              'village:supervision:read',
            ],
          },
        },
        {
          path: 'tourism',
          component: () => import(
            '../../modules/tourism/views/TourismContentView.vue'
          ),
          props: { workspace: 'VILLAGE' },
          meta: { permission: 'tourism:read' },
        },
        {
          path: 'analytics',
          component: () => import(
            '../../modules/analytics/views/AnalyticsView.vue'
          ),
          props: { mode: 'VILLAGE' },
          meta: { permission: 'analytics:read' },
        },
        {
          path: 'shares',
          component: () => import(
            '../../modules/shares/views/ShareAdminView.vue'
          ),
          props: { workspace: 'VILLAGE' },
          meta: { permission: 'share:read' },
        },
        {
          path: 'announcements',
          component: () => import(
            '../../modules/messages/views/AnnouncementManagementView.vue'
          ),
          meta: { permission: 'announcement:read' },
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
        {
          path: 'automobile',
          component: () => import(
            '../../modules/automobile/views/AutomobileWorkbenchView.vue'
          ),
          props: { workspace: 'GAC' },
          meta: { permission: 'automobile:read' },
        },
        {
          path: 'analytics',
          component: () => import(
            '../../modules/analytics/views/AnalyticsView.vue'
          ),
          props: { mode: 'GAC' },
          meta: { permission: 'analytics:automobile:read' },
        },
        {
          path: 'points-boundary',
          component: () => import(
            '../../modules/system/views/BlockedCapabilityView.vue'
          ),
          props: {
            title: '广汽积分',
            gapCode: 'GAP-013',
            status: '积分获取、适用车型、上限、申请和抵扣规则未确认',
            detail: '当前不提供积分账户、自动发放、抵扣、人工调整或优惠申请入口；规则未配置不执行积分动作。',
          },
        },
        {
          path: 'announcements',
          component: () => import(
            '../../modules/messages/views/AnnouncementManagementView.vue'
          ),
          meta: { permission: 'announcement:read' },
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



