/**
 * 模块注册表 —— 小组四人的功能入口与前端调用位置
 *
 * 用法：
 *  - 页面「个人中心 / 功能入口」按这张表渲染，组员的功能入口永远在界面上可见。
 *  - 组员更新后端接口时，只需按 `apiFile` 找到前端调用层，改一处即可，
 *    页面组件不需要动（页面只 import api 函数，不直接写 URL）。
 *  - 新增接口：先在对应 api 文件里加函数，再把 `endpoints` 补一行，导航与入口页自动沿用。
 */

export type OwnerKey = 'A' | 'B' | 'C' | 'D'

export interface ModuleEntry {
  key: string
  owner: OwnerKey
  name: string
  desc: string
  /** 前端接口层文件：组员改后端后，改这里 */
  apiFile: string
  /** 对应后端接口（便于和后端同学对齐） */
  endpoints: string[]
  /** 界面入口 */
  routes: { label: string; to: string }[]
  /** 仅运营 / 核验可见 */
  staffOnly?: boolean
  /** 尚未接通的接口说明，界面上会显示为“待联调” */
  pending?: string
}

export interface OwnerGroup {
  owner: OwnerKey
  title: string
  scope: string
  modules: ModuleEntry[]
}

export const MODULE_GROUPS: OwnerGroup[] = [
  {
    owner: 'A',
    title: 'A 同学 · 用户与鉴权',
    scope: '注册登录、账号资料、角色与权限',
    modules: [
      {
        key: 'user-auth',
        owner: 'A',
        name: '账号与登录',
        desc: '注册、登录、按 ID 查用户资料；登录返回 token 后路由守卫自动生效',
        apiFile: 'src/api/user.ts',
        endpoints: ['POST /users/login', 'POST /users/register', 'GET /users/{id}'],
        routes: [
          { label: '登录页', to: '/login' },
          { label: '注册页', to: '/register' },
          { label: '个人中心', to: '/account' }
        ],
        pending: '登录接口目前返回 UserVO 未带 token，前端用 dev-<id> 占位并靠 X-User-Id 头联调'
      }
    ]
  },
  {
    owner: 'B',
    title: 'B 同学 · 场地与预约',
    scope: '场地信息、排期日历、预约单与订单支付',
    modules: [
      {
        key: 'venue',
        owner: 'B',
        name: '场地与排期',
        desc: '场地列表与筛选、按日期查空闲时段、按起止时间试算价格',
        apiFile: 'src/api/venue.ts',
        endpoints: ['GET /venues', 'GET /venues/{id}', 'GET /venues/{id}/calendar', 'GET /venues/price'],
        routes: [
          { label: '场地列表', to: '/venues' },
          { label: '场地日历', to: '/venues/1/calendar' }
        ]
      },
      {
        key: 'reservation',
        owner: 'B',
        name: '预约与订单',
        desc: '创建预约、取消预约、下单支付、退款、订单详情；状态流转 PENDING_PAY → PAID → CHECKED_IN → COMPLETED',
        apiFile: 'src/api/reservation.ts',
        endpoints: [
          'POST /reservations',
          'GET /reservations/{id}',
          'GET /reservations/mine',
          'DELETE /reservations/{id}',
          'POST /orders',
          'POST /orders/pay',
          'POST /orders/{id}/refund',
          'GET /orders/{orderNo}'
        ],
        routes: [
          { label: '新建预约', to: '/reservations/new' },
          { label: '我的预约', to: '/reservations/mine' }
        ],
        pending: 'reservations 表需要 update_time 字段：签到会写 CHECKED_IN / COMPLETED 状态'
      }
    ]
  },
  {
    owner: 'C',
    title: 'C 同学 · AI 助手与运营端',
    scope: '智能预约助手、运营后台入口',
    modules: [
      {
        key: 'agent',
        owner: 'C',
        name: 'AI 预约助手',
        desc: '自然语言对话，后端调用查场地 / 查可用性 / 算费用等工具后返回 reply 与 usedTools',
        apiFile: 'src/api/agent.ts',
        endpoints: ['POST /agent/chat', 'GET /agent/conversations'],
        routes: [{ label: 'AI 助手', to: '/agent' }],
        pending: '约定返回 { conversationId, reply, usedTools }，前端按此渲染'
      },
      {
        key: 'operations',
        owner: 'C',
        name: '运营后台',
        desc: '运营视角的入口页，内嵌 D 的统计图表、违规处理、场地维护与计价规则',
        apiFile: 'src/api/stats.ts',
        endpoints: ['GET /stats/overview', 'GET /stats/dashboard', 'GET /venues'],
        routes: [{ label: '运营后台', to: '/admin' }],
        staffOnly: true,
        pending: '场地新增 / 修改接口由 B 提供后，VenueManage 里加按钮即可'
      }
    ]
  },
  {
    owner: 'D',
    title: 'D 同学 · 签到与评价',
    scope: '二维码签到、违规申诉、场地评价、运营统计',
    modules: [
      {
        key: 'checkin',
        owner: 'D',
        name: '扫码签到',
        desc: '一次性二维码、到场签到、离场签退、违规记录与申诉、定时扫描',
        apiFile: 'src/api/checkin.ts',
        endpoints: [
          'POST /checkin/token',
          'POST /checkin',
          'POST /checkin/checkout',
          'GET /checkin/records',
          'GET /checkin/violations',
          'POST /checkin/violations/{id}/appeal',
          'POST /checkin/scan'
        ],
        routes: [
          { label: '扫码签到', to: '/checkin' },
          { label: '违规与申诉', to: '/violations' }
        ]
      },
      {
        key: 'review',
        owner: 'D',
        name: '评价中心',
        desc: '仅本人已完成预约可评价（完成后 7 天内）、唯一约束防重复、匿名脱敏、运营回复',
        apiFile: 'src/api/review.ts',
        endpoints: ['POST /reviews', 'GET /reviews', 'GET /reviews/mine', 'GET /reviews/reviewable', 'GET /reviews/summary'],
        routes: [{ label: '评价中心', to: '/reviews' }]
      },
      {
        key: 'stats',
        owner: 'D',
        name: '运营统计',
        desc: '场地使用率、每日趋势、24 小时热力、热门时段，全部 SQL 聚合',
        apiFile: 'src/api/stats.ts',
        endpoints: ['GET /stats/dashboard', 'GET /stats/venue-usage', 'GET /stats/daily-trend', 'GET /stats/hourly-heat', 'GET /stats/hot-slots'],
        routes: [{ label: '统计分析', to: '/admin' }],
        staffOnly: true
      }
    ]
  }
]

/** 按角色过滤：运营专属模块只对 OPERATOR / CHECKER 显示 */
export function visibleGroups(isStaff: boolean): OwnerGroup[] {
  return MODULE_GROUPS.map((group) => ({
    ...group,
    modules: group.modules.filter((m) => !m.staffOnly || isStaff)
  })).filter((group) => group.modules.length > 0)
}
