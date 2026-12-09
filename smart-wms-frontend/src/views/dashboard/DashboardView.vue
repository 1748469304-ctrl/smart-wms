<template>
  <div class="dashboard">
    <div class="welcome-banner">
      <div class="wb-left">
        <div class="wb-avatar">{{ avatarText }}</div>
        <div class="wb-text">
          <div class="wb-title">
            {{ greetingTitle }}
            <a-tag :color="roleColor" class="wb-role">{{ roleText }}</a-tag>
          </div>
          <div class="wb-sub">{{ greetingSub }}</div>
        </div>
      </div>
      <div class="wb-right">
        <div class="wb-date">{{ today }}</div>
      </div>
    </div>

    <a-row :gutter="16">
      <a-col :xs="12" :sm="8" :md="6" v-for="card in cards" :key="card.title">
        <a-card class="stat-card" :bordered="false">
          <div class="stat-body">
            <div class="stat-icon" :style="{ background: card.gradient }">
              <component :is="card.icon" />
            </div>
            <div class="stat-info">
              <div class="stat-value" :style="{ color: card.color }">{{ card.value }}</div>
              <div class="stat-title">{{ card.title }}</div>
            </div>
          </div>
        </a-card>
      </a-col>
    </a-row>

    <a-card class="wms-card chart-card" :bordered="false" title="近 7 天出入库单量趋势">
      <div ref="chartRef" class="chart"></div>
    </a-card>

    <a-row :gutter="16" class="chart-row">
      <a-col :xs="24" :md="12">
        <a-card class="wms-card" :bordered="false" title="分类库存占比">
          <div ref="pieRef" class="chart chart-half"></div>
        </a-card>
      </a-col>
      <a-col :xs="24" :md="12">
        <a-card class="wms-card" :bordered="false" title="库存 TOP10 商品">
          <div ref="topRef" class="chart chart-half"></div>
        </a-card>
      </a-col>
    </a-row>

    <a-row :gutter="16" class="bottom-row">
      <a-col :xs="24" :md="12">
        <a-card class="wms-card" :bordered="false" title="待办提醒">
          <a-empty v-if="stats && stats.pendingInbound + stats.pendingOutbound === 0" description="暂无待办单据" />
          <a-list v-else-if="stats" size="small" :data-source="todos">
            <template #renderItem="{ item }">
              <a-list-item>
                <a-list-item-meta :title="item.text">
                  <template #avatar>
                    <a-badge :status="item.status" />
                  </template>
                </a-list-item-meta>
              </a-list-item>
            </template>
          </a-list>
        </a-card>
      </a-col>
      <a-col :xs="24" :md="12">
        <a-card class="wms-card" :bordered="false" title="低库存预警">
          <a-empty v-if="!stats || stats.lowStockCount === 0" description="库存状态良好，无低库存商品" />
          <template v-else>
            <div class="low-stock-header">
              <a-tag color="red">共 {{ stats.lowStockCount }} 个商品低于安全库存</a-tag>
              <a @click="router.push('/inventory')">去库存页处理</a>
            </div>
            <a-list size="small" :data-source="stats.lowStockList">
              <template #renderItem="{ item }">
                <a-list-item>
                  <a-list-item-meta :title="`${item.skuName}（${item.skuCode}）`" :description="`当前 ${item.totalQty} / 安全库存 ${item.safetyStock}`" />
                  <template #extra>
                    <a-tag color="red">不足 {{ item.safetyStock - item.totalQty }}</a-tag>
                  </template>
                </a-list-item>
              </template>
            </a-list>
          </template>
        </a-card>
      </a-col>
    </a-row>

    <a-card class="wms-card recent-card" :bordered="false" title="最近出入库单">
      <template #extra>
        <a-space>
          <a @click="router.push('/inbound')">入库管理</a>
          <a-divider type="vertical" />
          <a @click="router.push('/outbound')">出库管理</a>
        </a-space>
      </template>
      <a-empty v-if="recentOrders.length === 0" description="暂无出入库单据" />
      <a-table
        v-else
        :columns="recentColumns"
        :data-source="recentOrders"
        :pagination="false"
        size="small"
        row-key="id"
      />
    </a-card>

    <a-row :gutter="16">
      <a-col :span="24">
        <a-card class="wms-card quick-card" :bordered="false">
          <template #title>
            <span class="card-title-with-icon">
              <ThunderboltOutlined /> 快捷入口
            </span>
          </template>
          <a-space wrap :size="12">
            <a-button class="quick-btn quick-in" @click="router.push('/inbound')">
              <ImportOutlined /> 新建入库单
            </a-button>
            <a-button class="quick-btn quick-out" @click="router.push('/outbound')">
              <ExportOutlined /> 新建出库单
            </a-button>
            <a-button class="quick-btn quick-stock" @click="router.push('/stocktake')">
              <ProfileOutlined /> 新建盘点单
            </a-button>
            <a-button class="quick-btn quick-inv" @click="router.push('/inventory')">
              <InboxOutlined /> 查询库存
            </a-button>
            <a-button type="primary" class="quick-btn quick-ai" @click="router.push('/ai/chat')">
              <RobotOutlined /> 问仓储助手
            </a-button>
          </a-space>
        </a-card>
      </a-col>
    </a-row>
  </div>
</template>

<script setup lang="ts">
import { computed, h, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import * as echarts from 'echarts'
import dayjs from 'dayjs'
import {
  ShoppingOutlined,
  ContainerOutlined,
  InboxOutlined,
  ImportOutlined,
  ExportOutlined,
  ThunderboltOutlined,
  RobotOutlined,
  ProfileOutlined
} from '@ant-design/icons-vue'
import { getStats, type DashboardStats } from '@/api/dashboard'
import { pageInbound, type InboundOrder } from '@/api/inbound'
import { pageOutbound, type OutboundOrder } from '@/api/outbound'
import { useUserStore } from '@/store/user'

const userStore = useUserStore()
const router = useRouter()
const stats = ref<DashboardStats | null>(null)
const chartRef = ref<HTMLElement | null>(null)
const pieRef = ref<HTMLElement | null>(null)
const topRef = ref<HTMLElement | null>(null)
let chart: echarts.ECharts | null = null
let pieChart: echarts.ECharts | null = null
let topChart: echarts.ECharts | null = null
let resizeObserver: ResizeObserver | null = null
let eventSource: EventSource | null = null

const isAdmin = computed(() => userStore.userInfo?.role === 'ADMIN')
const roleColor = computed(() => (isAdmin.value ? 'blue' : 'green'))
const roleText = computed(() => (isAdmin.value ? '系统管理员' : '仓管员'))
const avatarText = computed(() => userStore.userInfo?.realName?.charAt(0) || (isAdmin.value ? '管' : '仓'))
const greetingTitle = computed(() => `${userStore.userInfo?.realName || '欢迎'}，欢迎回来`)
const greetingSub = computed(() =>
  isAdmin.value
    ? '这里是系统管理总览。'
    : '开始今天的仓储作业吧。'
)
const today = dayjs().format('YYYY年M月D日 dddd')

// 管理员视角：主档/全库规模；仓管员视角：聚焦今日单据与待办作业
const cards = computed(() => {
  if (!stats.value) return []
  const s = stats.value
  if (isAdmin.value) {
    return [
      { title: '商品档案数', value: s.skuCount ?? 0, icon: ShoppingOutlined, color: '#0ea5b7', gradient: 'linear-gradient(135deg,#0ea5b7,#22d3ee)' },
      { title: '库位数量', value: s.locationCount ?? 0, icon: ContainerOutlined, color: '#0891b2', gradient: 'linear-gradient(135deg,#0891b2,#38bdf8)' },
      { title: '在库总件数', value: s.totalStock ?? 0, icon: InboxOutlined, color: '#06b6d4', gradient: 'linear-gradient(135deg,#06b6d4,#67e8f9)' },
      { title: '今日入库单', value: s.todayInbound ?? 0, icon: ImportOutlined, color: '#0e7490', gradient: 'linear-gradient(135deg,#0e7490,#2dd4bf)' },
      { title: '今日出库单', value: s.todayOutbound ?? 0, icon: ExportOutlined, color: '#0f766e', gradient: 'linear-gradient(135deg,#0f766e,#5eead4)' }
    ]
  }
  return [
    { title: '今日入库单', value: s.todayInbound ?? 0, icon: ImportOutlined, color: '#06b6d4', gradient: 'linear-gradient(135deg,#0ea5b7,#22d3ee)' },
    { title: '今日出库单', value: s.todayOutbound ?? 0, icon: ExportOutlined, color: '#0e7490', gradient: 'linear-gradient(135deg,#0891b2,#38bdf8)' },
    { title: '待收货入库单', value: s.pendingInbound ?? 0, icon: ImportOutlined, color: '#0891b2', gradient: 'linear-gradient(135deg,#06b6d4,#67e8f9)' },
    { title: '待发货出库单', value: s.pendingOutbound ?? 0, icon: ExportOutlined, color: '#0f766e', gradient: 'linear-gradient(135deg,#0e7490,#2dd4bf)' },
    { title: '在库总件数', value: s.totalStock ?? 0, icon: InboxOutlined, color: '#0ea5b7', gradient: 'linear-gradient(135deg,#0f766e,#5eead4)' }
  ]
})

const todos = computed(() => {
  if (!stats.value) return []
  const list = []
  if (stats.value.pendingInbound > 0) {
    list.push({ text: `有 ${stats.value.pendingInbound} 张入库单待收货上架`, status: 'processing' })
  }
  if (stats.value.pendingOutbound > 0) {
    list.push({ text: `有 ${stats.value.pendingOutbound} 张出库单待拣货发货`, status: 'warning' })
  }
  return list
})

// ─── 最近出入库单 ───
interface RecentOrder {
  id: number
  type: 'in' | 'out'
  orderNo: string
  party: string
  qty: number
  status: number
  time: string
}

const recentOrders = ref<RecentOrder[]>([])
const statusMap: Record<'in' | 'out', Record<number, [string, string]>> = {
  in: { 0: ['待收货', 'warning'], 1: ['已收货', 'success'] },
  out: { 0: ['待发货', 'warning'], 1: ['已发货', 'success'] }
}
const recentColumns = [
  { title: '类型', dataIndex: 'type', key: 'type', width: 84, render: (t: 'in' | 'out') => h('a-tag', { color: t === 'in' ? 'cyan' : 'orange' }, t === 'in' ? '入库' : '出库') },
  { title: '单号', dataIndex: 'orderNo', key: 'orderNo', ellipsis: true },
  { title: '供应商 / 客户', dataIndex: 'party', key: 'party', ellipsis: true },
  { title: '数量', dataIndex: 'qty', key: 'qty', width: 88, render: (q: number) => `${q} 件` },
  {
    title: '状态', dataIndex: 'status', key: 'status', width: 96,
    render: (s: number, r: RecentOrder) => {
      const [text, color] = statusMap[r.type][s] || ['未知', 'default']
      return h('a-tag', { color }, text)
    }
  },
  { title: '创建时间', dataIndex: 'time', key: 'time', width: 150 }
]

async function loadRecent() {
  const [ib, ob] = await Promise.all([
    pageInbound({ pageNum: 1, pageSize: 5 }),
    pageOutbound({ pageNum: 1, pageSize: 5 })
  ])
  const rows: RecentOrder[] = [
    ...ib.records.map((r: InboundOrder) => ({
      id: r.id, type: 'in' as const, orderNo: r.orderNo, party: r.supplier || '—',
      qty: r.totalQty, status: r.status, time: (r.createTime || '').slice(0, 16)
    })),
    ...ob.records.map((r: OutboundOrder) => ({
      id: r.id, type: 'out' as const, orderNo: r.orderNo, party: r.customer || '—',
      qty: r.totalQty, status: r.status, time: (r.createTime || '').slice(0, 16)
    }))
  ]
  rows.sort((a, b) => (a.time < b.time ? 1 : -1))
  recentOrders.value = rows.slice(0, 8)
}

function renderTrendChart() {
  if (!chartRef.value || !stats.value) return
  chart = echarts.init(chartRef.value)
  const dates = stats.value.trend.map((t) => t.date.slice(5))
  chart.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['入库单', '出库单'], top: 0 },
    grid: { left: 40, right: 20, top: 40, bottom: 30 },
    xAxis: { type: 'category', data: dates },
    yAxis: { type: 'value', minInterval: 1 },
    series: [
      {
        name: '入库单',
        type: 'bar',
        data: stats.value.trend.map((t) => t.inbound),
        itemStyle: { color: '#0ea5b7', borderRadius: [4, 4, 0, 0] },
        barMaxWidth: 28
      },
      {
        name: '出库单',
        type: 'bar',
        data: stats.value.trend.map((t) => t.outbound),
        itemStyle: { color: '#f97316', borderRadius: [4, 4, 0, 0] },
        barMaxWidth: 28
      }
    ]
  })
}

function renderPieChart() {
  if (!pieRef.value || !stats.value) return
  pieChart = echarts.init(pieRef.value)
  const cats = stats.value.categoryStock || []
  pieChart.setOption({
    tooltip: { trigger: 'item', formatter: '{b}: {c} 件 ({d}%)' },
    legend: { bottom: 0, type: 'scroll' },
    series: [
      {
        name: '分类库存',
        type: 'pie',
        radius: ['42%', '68%'],
        center: ['50%', '44%'],
        avoidLabelOverlap: true,
        color: ['#0ea5b7', '#22d3ee', '#0891b2', '#06b6d4', '#0e7490', '#38bdf8'],
        itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
        label: { formatter: '{b}\n{c}' },
        data: cats.map((c) => ({ name: c.category, value: c.qty }))
      }
    ]
  })
}

function renderTopChart() {
  if (!topRef.value || !stats.value) return
  topChart = echarts.init(topRef.value)
  const tops = [...(stats.value.topStockSkus || [])].sort((a, b) => a.qty - b.qty).slice(-10)
  topChart.setOption({
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    grid: { left: 90, right: 30, top: 10, bottom: 20 },
    xAxis: { type: 'value', minInterval: 1 },
    yAxis: {
      type: 'category',
      data: tops.map((t) => t.skuName),
      axisLabel: { width: 70, overflow: 'truncate' }
    },
    series: [
      {
        name: '库存件数',
        type: 'bar',
        data: tops.map((t) => t.qty),
        itemStyle: { color: '#0ea5b7', borderRadius: [0, 4, 4, 0] },
        barMaxWidth: 18,
        label: { show: true, position: 'right' }
      }
    ]
  })
}

function renderCharts() {
  renderTrendChart()
  renderPieChart()
  renderTopChart()
}

async function loadStats() {
  stats.value = await getStats()
  renderCharts()
}

function setupSse() {
  const token = localStorage.getItem('wms_token')
  if (!token) return
  try {
    eventSource = new EventSource(`/api/dashboard/events?token=${encodeURIComponent(token)}`)
    eventSource.addEventListener('stock-change', () => {
      // 出入库/盘点发生后工作台自动刷新，演示"实时看板"
      loadStats()
    })
  } catch {
    // 浏览器不支持或连接失败时静默降级为手动刷新
  }
}

onMounted(async () => {
  await loadStats()
  loadRecent()
  setupSse()
  if (chartRef.value) {
    resizeObserver = new ResizeObserver(() => {
      chart?.resize()
      pieChart?.resize()
      topChart?.resize()
    })
    resizeObserver.observe(chartRef.value)
    resizeObserver.observe(pieRef.value!)
    resizeObserver.observe(topRef.value!)
  }
})

onBeforeUnmount(() => {
  eventSource?.close()
  resizeObserver?.disconnect()
  chart?.dispose()
  pieChart?.dispose()
  topChart?.dispose()
})
</script>

<style scoped>
/* ─── 欢迎横幅 ─── */
.welcome-banner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
  padding: 20px 24px;
  border-radius: 12px;
  background:
    radial-gradient(640px 120px at 88% -20%, rgba(14, 165, 183, 0.22), transparent 70%),
    linear-gradient(120deg, #0b1a2e 0%, #102a4c 100%);
  color: #e8eef5;
  overflow: hidden;
  position: relative;
}
.welcome-banner::after {
  content: '';
  position: absolute;
  right: -40px;
  top: -60px;
  width: 220px;
  height: 220px;
  border: 1px solid rgba(14, 165, 183, 0.25);
  border-radius: 50%;
  pointer-events: none;
}
.wb-left {
  display: flex;
  align-items: center;
  gap: 14px;
  position: relative;
  z-index: 1;
}
.wb-avatar {
  width: 46px;
  height: 46px;
  flex: none;
  border-radius: 12px;
  display: grid;
  place-items: center;
  font-size: 18px;
  font-weight: 700;
  color: #fff;
  background: linear-gradient(135deg, #0ea5b7, #0891b2);
  box-shadow: 0 4px 14px rgba(14, 165, 183, 0.35);
}
.wb-title {
  font-size: 17px;
  font-weight: 700;
  letter-spacing: 0.2px;
  display: flex;
  align-items: center;
  gap: 8px;
}
.wb-role {
  margin-inline-end: 0;
}
.wb-sub {
  margin-top: 3px;
  font-size: 13px;
  color: rgba(232, 238, 245, 0.65);
}
.wb-right {
  position: relative;
  z-index: 1;
  flex: none;
}
.wb-date {
  font-size: 14px;
  color: rgba(232, 238, 245, 0.85);
  font-weight: 500;
  letter-spacing: 0.5px;
}

/* ─── 统计卡 ─── */
.stat-card {
  margin-bottom: 16px;
  border-radius: 12px;
  border: 1px solid #eef1f6;
  box-shadow:
    0 1px 2px rgba(23, 35, 61, 0.03),
    0 6px 20px -10px rgba(23, 35, 61, 0.08);
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}
.stat-card:hover {
  transform: translateY(-2px);
  box-shadow:
    0 2px 4px rgba(23, 35, 61, 0.04),
    0 10px 28px -10px rgba(14, 165, 183, 0.18);
}
.stat-card :deep(.ant-card-body) {
  padding: 18px 20px;
}
.stat-body {
  display: flex;
  align-items: center;
  gap: 14px;
}
.stat-icon {
  width: 46px;
  height: 46px;
  flex: none;
  border-radius: 12px;
  display: grid;
  place-items: center;
  color: #fff;
  font-size: 20px;
  box-shadow: 0 4px 12px rgba(14, 165, 183, 0.28);
}
.stat-value {
  font-size: 24px;
  font-weight: 700;
  line-height: 1.1;
  letter-spacing: -0.3px;
}
.stat-title {
  margin-top: 4px;
  font-size: 13px;
  color: #8a94a6;
}

/* ─── 图表与列表卡 ─── */
.chart-card {
  margin-bottom: 16px;
}
.chart {
  width: 100%;
  height: 320px;
}
.chart-half {
  height: 280px;
}
.chart-row {
  margin-bottom: 16px;
}
.bottom-row {
  margin-bottom: 16px;
}
.recent-card {
  margin-bottom: 16px;
}
.recent-card :deep(.ant-table) {
  font-size: 13px;
}
.low-stock-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}
.card-title-with-icon {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

/* ─── 快捷入口 ─── */
.quick-card {
  margin-bottom: 4px;
}
.quick-btn {
  height: 40px;
  padding: 0 18px;
  border-radius: 10px;
  font-weight: 500;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  border: 1px solid #e2e8f0;
  color: #33465e;
  background: #fff;
  transition: all 0.2s ease;
}
.quick-btn:hover {
  border-color: #0ea5b7;
  color: #0e7490;
  background: rgba(14, 165, 183, 0.04);
  transform: translateY(-1px);
}
.quick-btn.quick-ai {
  background: linear-gradient(135deg, #0ea5b7, #0891b2);
  border: none;
  color: #fff;
  box-shadow: 0 4px 14px rgba(14, 165, 183, 0.3);
}
.quick-btn.quick-ai:hover {
  color: #fff;
  transform: translateY(-1px);
  box-shadow: 0 6px 20px rgba(14, 165, 183, 0.4);
}
</style>
