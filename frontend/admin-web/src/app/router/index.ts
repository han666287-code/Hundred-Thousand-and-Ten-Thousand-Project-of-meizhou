import { createRouter, createWebHistory } from 'vue-router'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/',
      name: 'bootstrap',
      component: () => import('../../views/BootstrapView.vue'),
    },
  ],
})

export default router
