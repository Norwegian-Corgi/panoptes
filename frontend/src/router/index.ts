import { createRouter, createWebHistory } from 'vue-router'
import { isAuthenticated } from '../auth/session'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    { path: '/', redirect: '/agents' },
    {
      path: '/login',
      name: 'login',
      component: () => import('../views/LoginView.vue'),
      meta: { public: true },
    },
    {
      path: '/agents',
      name: 'agents',
      component: () => import('../views/AgentsView.vue'),
    },
    {
      path: '/agents/new',
      name: 'agent-new',
      component: () => import('../views/AgentFormView.vue'),
    },
    {
      path: '/agents/:id',
      name: 'agent-detail',
      component: () => import('../views/AgentFormView.vue'),
      props: true,
    },
    {
      path: '/events',
      name: 'events',
      component: () => import('../views/EventsView.vue'),
    },
    {
      path: '/events/:id',
      name: 'event-detail',
      component: () => import('../views/EventDetailView.vue'),
      props: true,
    },
  ],
})

router.beforeEach((to) => {
  const isPublic = to.meta.public === true
  if (!isPublic && !isAuthenticated.value) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (isPublic && isAuthenticated.value && to.name === 'login') {
    return { path: '/agents' }
  }
  return true
})

export default router
