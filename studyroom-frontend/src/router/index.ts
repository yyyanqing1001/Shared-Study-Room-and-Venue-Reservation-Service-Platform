import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'

/**
 * 路由表（D同学负责全部前端页面）。
 * public 为免登录页面；staff 为运营 / 核验人员可见的页面。
 */
const routes: RouteRecordRaw[] = [
  { path: '/login', name: 'login', component: () => import('@/views/login/LoginView.vue'), meta: { public: true } },
  { path: '/register', name: 'register', component: () => import('@/views/login/RegisterView.vue'), meta: { public: true } },
  {
    path: '/',
    component: () => import('@/layout/MainLayout.vue'),
    redirect: '/venues',
    children: [
      { path: 'venues', name: 'venues', component: () => import('@/views/venue/VenueListView.vue'), meta: { title: '场地预约' } },
      { path: 'venues/:id/calendar', name: 'venueCalendar', component: () => import('@/views/venue/VenueCalendarView.vue'), meta: { title: '场地日历' } },
      { path: 'reservations/new', name: 'reservationCreate', component: () => import('@/views/reservation/ReservationCreateView.vue'), meta: { title: '新建预约' } },
      { path: 'reservations/mine', name: 'myReservations', component: () => import('@/views/reservation/MyReservationsView.vue'), meta: { title: '我的预约' } },
      { path: 'orders/:orderNo', name: 'orderDetail', component: () => import('@/views/reservation/OrderDetailView.vue'), meta: { title: '订单详情' } },
      { path: 'checkin', name: 'checkin', component: () => import('@/views/checkin/CheckinView.vue'), meta: { title: '扫码签到' } },
      { path: 'violations', name: 'violations', component: () => import('@/views/checkin/ViolationView.vue'), meta: { title: '违规与申诉' } },
      { path: 'reviews', name: 'reviews', component: () => import('@/views/review/ReviewCenterView.vue'), meta: { title: '评价中心' } },
      { path: 'agent', name: 'agent', component: () => import('@/views/agent/AgentView.vue'), meta: { title: 'AI 预约助手' } },
      {
        path: 'account',
        name: 'account',
        component: () => import('@/views/account/ProfileView.vue'),
        meta: { title: '个人中心 · 功能入口' }
      },
      { path: 'admin', name: 'admin', component: () => import('@/views/admin/AdminView.vue'), meta: { title: '运营后台', staff: true } }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/venues' }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  if (to.meta.public) {
    return true
  }
  if (!localStorage.getItem('token')) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  if (to.meta.staff) {
    const raw = localStorage.getItem('userInfo')
    let role: string | undefined
    try {
      role = raw ? (JSON.parse(raw) as { role?: string }).role : undefined
    } catch {
      role = undefined
    }
    if (role !== 'OPERATOR' && role !== 'CHECKER') {
      return { name: 'venues' }
    }
  }
  return true
})

export default router
