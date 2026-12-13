import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'

const routes: RouteRecordRaw[] = [
  { path: '/', redirect: '/venues' },
  { path: '/login', name: 'login', component: () => import('@/views/login/LoginView.vue'), meta: { public: true } },
  { path: '/register', name: 'register', component: () => import('@/views/login/RegisterView.vue'), meta: { public: true } },
  { path: '/venues', name: 'venues', component: () => import('@/views/venue/VenueListView.vue') },
  { path: '/venues/:id/calendar', name: 'venueCalendar', component: () => import('@/views/venue/VenueCalendarView.vue') },
  { path: '/reservations/new', name: 'reservationCreate', component: () => import('@/views/reservation/ReservationCreateView.vue') },
  { path: '/orders/:orderNo', name: 'orderDetail', component: () => import('@/views/reservation/OrderDetailView.vue') },
  { path: '/checkin', name: 'checkin', component: () => import('@/views/checkin/CheckinView.vue') },
  { path: '/admin', name: 'admin', component: () => import('@/views/admin/AdminView.vue') },
  { path: '/agent', name: 'agent', component: () => import('@/views/agent/AgentView.vue') }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  if (!to.meta.public && !localStorage.getItem('token')) {
    return { name: 'login' }
  }
  return true
})

export default router
