<template>
  <div class="dashboard">
    <a-row :gutter="16">
      <a-col :xs="12" :sm="8" :md="6" v-for="card in cards" :key="card.title">
        <a-card class="stat-card" :bordered="false">
          <a-statistic :title="card.title" :value="card.value" :value-style="{ color: card.color }">
            <template #prefix><component :is="card.icon" /></template>
          </a-statistic>
        </a-card>
      </a-col>
    </a-row>

    <a-card title="近 7 天出入库单量趋势" :bordered="false" class="chart-card">
      <div ref="chartRef" class="chart"></div>
    </a-card>

    <a-row :gutter="16" class="bottom-row">
      <a-col :xs="24" :md="12">
        <a-card title="待办提醒" :bordered="false">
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
        <a-card title="快捷入口" :bordered="false">
          <a-space wrap>
            <a-button @click="router.push('/inbound')">新建入库单</a-button>
            <a-button @click="router.push('/outbound')">新建出库单</a-button>
            <a-button @click="router.push('/inventory')">查询库存</a-button>
            <a-button type="primary" @click="router.push('/ai/chat')">问星辰助手</a-button>
          </a-space>
        </a-card>
      </a-col>
    </a-row>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import * as echarts from 'echarts'
import {
  ShoppingOutlined,
  ContainerOutlined,
  InboxOutlined,
  ImportOutlined,
  ExportOutlined
} from '@ant-design/icons-vue'
import { getStats, type DashboardStats } from '@/api/dashboard'

const router = useRouter()
const stats = ref<DashboardStats | null>(null)
const chartRef = ref<HTMLElement | null>(null)
let chart: echarts.ECharts | null = null

const cards = computed(() => [
  { title: '商品档案数', value: stats.value?.skuCount ?? 0, icon: ShoppingOutlined, color: '#1677ff' },
  { title: '库位数量', value: stats.value?.locationCount ?? 0, icon: ContainerOutlined, color: '#722ed1' },
  { title: '在库总件数', value: stats.value?.totalStock ?? 0, icon: InboxOutlined, color: '#13c2c2' },
  { title: '今日入库单', value: stats.value?.todayInbound ?? 0, icon: ImportOutlined, color: '#52c41a' },
  { title: '今日出库单', value: stats.value?.todayOutbound ?? 0, icon: ExportOutlined, color: '#fa8c16' }
])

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

function renderChart() {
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
        itemStyle: { color: '#52c41a', borderRadius: [4, 4, 0, 0] },
        barMaxWidth: 28
      },
      {
        name: '出库单',
        type: 'bar',
        data: stats.value.trend.map((t) => t.outbound),
        itemStyle: { color: '#fa8c16', borderRadius: [4, 4, 0, 0] },
        barMaxWidth: 28
      }
    ]
  })
}

function onResize() {
  chart?.resize()
}

onMounted(async () => {
  stats.value = await getStats()
  renderChart()
  window.addEventListener('resize', onResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', onResize)
  chart?.dispose()
})
</script>

<style scoped>
.stat-card {
  margin-bottom: 16px;
}
.chart-card {
  margin-bottom: 16px;
}
.chart {
  width: 100%;
  height: 320px;
}
.bottom-row {
  margin-bottom: 16px;
}
</style>
