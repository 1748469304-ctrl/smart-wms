<template>
  <div class="page-container">
    <div class="page-header">
      <div class="ph-titles">
        <h1>智能报表</h1>
        <p>库存分布与库龄、出入库明细台账、出入库趋势统计，支持导出 CSV</p>
      </div>
    </div>

    <a-card class="wms-card" :bordered="false">
      <a-tabs v-model:activeKey="activeTab">
        <!-- 库存报表 -->
        <a-tab-pane key="stock" tab="库存报表">
          <div class="report-toolbar">
            <a-radio-group v-model:value="dimension" button-style="solid" @change="loadStock">
              <a-radio-button value="category">按分类</a-radio-button>
              <a-radio-button value="owner">按货主</a-radio-button>
              <a-radio-button value="zone">按库区</a-radio-button>
            </a-radio-group>
            <a-button :loading="exporting" @click="onExport('stock', { dimension })">
              <template #icon><DownloadOutlined /></template>
              导出 CSV
            </a-button>
          </div>
          <a-row :gutter="16">
            <a-col :span="14">
              <a-table
                class="wms-table"
                row-key="name"
                size="small"
                :columns="stockColumns"
                :data-source="stockRows"
                :loading="stockLoading"
                :pagination="false"
              />
            </a-col>
            <a-col :span="10">
              <div ref="stockChartRef" class="chart-box"></div>
            </a-col>
          </a-row>
        </a-tab-pane>

        <!-- 出入库明细 -->
        <a-tab-pane key="movement" tab="出入库明细">
          <a-form layout="inline" :model="mvQuery" class="report-toolbar">
            <a-form-item label="类型">
              <a-select v-model:value="mvQuery.bizType" placeholder="全部" allow-clear style="width: 140px">
                <a-select-option v-for="(text, key) in BIZ_TYPE_TEXT" :key="key" :value="key">{{ text }}</a-select-option>
              </a-select>
            </a-form-item>
            <a-form-item label="单号">
              <a-input v-model:value="mvQuery.orderNo" placeholder="出入库单号" allow-clear @pressEnter="loadMovement(1)" />
            </a-form-item>
            <a-form-item label="商品">
              <a-input v-model:value="mvQuery.keyword" placeholder="编码 / 名称" allow-clear @pressEnter="loadMovement(1)" />
            </a-form-item>
            <a-form-item label="日期">
              <a-range-picker v-model:value="dateRange" value-format="YYYY-MM-DD" @change="onDateChange" />
            </a-form-item>
            <a-form-item>
              <a-space>
                <a-button type="primary" @click="loadMovement(1)">查询</a-button>
                <a-button :loading="exporting" @click="onExport('movement', exportParams)">
                  <template #icon><DownloadOutlined /></template>
                  导出 CSV
                </a-button>
              </a-space>
            </a-form-item>
          </a-form>
          <a-table
            class="wms-table"
            row-key="id"
            size="small"
            :columns="mvColumns"
            :data-source="mvRows"
            :loading="mvLoading"
            :pagination="mvPagination"
            @change="onMvTableChange"
          >
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'biz_type'">
                <a-tag :color="record.change_qty >= 0 ? 'green' : 'orange'">{{ BIZ_TYPE_TEXT[record.biz_type] || record.biz_type }}</a-tag>
              </template>
              <template v-else-if="column.key === 'change_qty'">
                <span :style="{ color: record.change_qty >= 0 ? '#389e0d' : '#d46b08' }">
                  {{ record.change_qty > 0 ? `+${record.change_qty}` : record.change_qty }}
                </span>
              </template>
            </template>
          </a-table>
        </a-tab-pane>

        <!-- 出入库统计 -->
        <a-tab-pane key="stat" tab="出入库统计">
          <div class="report-toolbar">
            <a-radio-group v-model:value="statDays" button-style="solid" @change="loadStat">
              <a-radio-button :value="7">近 7 天</a-radio-button>
              <a-radio-button :value="30">近 30 天</a-radio-button>
              <a-radio-button :value="90">近 90 天</a-radio-button>
            </a-radio-group>
            <a-radio-group v-model:value="statGrain" @change="loadStat">
              <a-radio-button value="day">按日</a-radio-button>
              <a-radio-button value="month">按月</a-radio-button>
            </a-radio-group>
          </div>
          <a-row :gutter="16">
            <a-col :span="24">
              <div class="chart-title">出入库数量趋势</div>
              <div ref="trendChartRef" class="chart-box wide"></div>
            </a-col>
            <a-col :span="14">
              <div class="chart-title">出库量 TOP10 商品</div>
              <div ref="topChartRef" class="chart-box"></div>
            </a-col>
            <a-col :span="10">
              <div class="chart-title">货主出入库对比</div>
              <a-table
                class="wms-table"
                row-key="owner_name"
                size="small"
                :columns="ownerColumns"
                :data-source="stat?.owners || []"
                :pagination="false"
              />
            </a-col>
          </a-row>
        </a-tab-pane>

        <a-tab-pane key="ai" tab="AI 分析">
          <div class="ai-toolbar">
            <a-radio-group v-model:value="aiDays" button-style="solid" @change="loadAi">
              <a-radio-button :value="30">近 30 天</a-radio-button>
              <a-radio-button :value="90">近 90 天</a-radio-button>
              <a-radio-button :value="365">近一年</a-radio-button>
            </a-radio-group>
            <a-button type="primary" :loading="aiLoading" @click="loadAi">
              <template #icon><RobotOutlined /></template>
              重新分析
            </a-button>
          </div>
          <a-alert style="margin-bottom: 12px" type="info" show-icon :message="abc?.summary" />
          <a-row :gutter="16">
            <a-col :span="6"><a-card class="wms-card"><a-statistic title="A 类商品（累计出库 ≤70%）" :value="abc?.classCount?.A || 0" :value-style="{ color: '#0e7490' }" /></a-card></a-col>
            <a-col :span="6"><a-card class="wms-card"><a-statistic title="B 类商品（≤90%）" :value="abc?.classCount?.B || 0" :value-style="{ color: '#0891b2' }" /></a-card></a-col>
            <a-col :span="6"><a-card class="wms-card"><a-statistic title="C 类商品" :value="abc?.classCount?.C || 0" /></a-card></a-col>
            <a-col :span="6"><a-card class="wms-card"><a-statistic title="平均周转率" :value="turnover?.avgTurnoverRate" :precision="2" :value-style="{ color: '#16a34a' }" /></a-card></a-col>
          </a-row>
          <div class="line-title" style="margin: 16px 0 8px">周转率与滞销商品（周转率 = 期间出库量 ÷ 平均库存）</div>
          <a-alert v-if="turnover?.staleItems?.length" style="margin-bottom: 8px" type="warning" show-icon
            :message="'有 ' + turnover.staleItems.length + ' 种商品有库存但零出库：' + turnover.staleItems.map((s) => s.skuName).join('、')" />
          <a-table row-key="skuCode" size="small" class="wms-table" :pagination="false" :data-source="turnover?.items || []" :columns="turnoverColumns" />
          <div class="line-title" style="margin: 16px 0 8px">ABC 分类明细</div>
          <a-table row-key="skuCode" size="small" class="wms-table" :pagination="false" :data-source="abc?.items || []" :columns="abcColumns">
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'abcClass'">
                <a-tag :color="record.abcClass === 'A' ? 'error' : record.abcClass === 'B' ? 'warning' : 'default'">{{ record.abcClass }}</a-tag>
              </template>
            </template>
          </a-table>
        </a-tab-pane>
      </a-tabs>
    </a-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, onBeforeUnmount, nextTick, watch } from 'vue'
import { message } from 'ant-design-vue'
import { DownloadOutlined } from '@ant-design/icons-vue'
import * as echarts from 'echarts'
import { RobotOutlined } from '@ant-design/icons-vue'
import { abcAnalysis, turnoverAnalysis, type AbcItem, type TurnoverItem } from '@/api/ai'
import type { TablePaginationConfig } from 'ant-design-vue'
import {
  stockReport,
  movementReport,
  ioStat,
  exportCsv,
  BIZ_TYPE_TEXT,
  type StockReportRow,
  type MovementRow,
  type MovementQuery,
  type IoStat
} from '@/api/report'

const activeTab = ref('stock')
const exporting = ref(false)

// ---------- 库存报表 ----------
const dimension = ref<'category' | 'owner' | 'zone'>('category')
const stockLoading = ref(false)
const stockRows = ref<StockReportRow[]>([])
const stockChartRef = ref<HTMLElement>()
let stockChart: echarts.ECharts | null = null

const stockColumns = [
  { title: '分组', dataIndex: 'name', key: 'name' },
  { title: 'SKU 数', dataIndex: 'sku_count', key: 'sku_count', width: 80 },
  { title: '库存数量', dataIndex: 'total_qty', key: 'total_qty', width: 100 },
  { title: '0-30 天', dataIndex: 'qty_0_30', key: 'qty_0_30', width: 80 },
  { title: '31-90 天', dataIndex: 'qty_31_90', key: 'qty_31_90', width: 80 },
  { title: '90 天以上', dataIndex: 'qty_90_plus', key: 'qty_90_plus', width: 90 }
]

async function loadStock() {
  stockLoading.value = true
  try {
    stockRows.value = await stockReport(dimension.value)
    await nextTick()
    renderStockChart()
  } finally {
    stockLoading.value = false
  }
}

function renderStockChart() {
  if (!stockChartRef.value) return
  stockChart = stockChart || echarts.init(stockChartRef.value)
  const names = stockRows.value.map((r) => r.name)
  stockChart.setOption({
    tooltip: { trigger: 'axis' },
    legend: { bottom: 0 },
    grid: { left: 48, right: 16, top: 24, bottom: 48 },
    xAxis: { type: 'category', data: names },
    yAxis: { type: 'value' },
    series: [
      { name: '0-30 天', type: 'bar', stack: 'age', data: stockRows.value.map((r) => r.qty_0_30) },
      { name: '31-90 天', type: 'bar', stack: 'age', data: stockRows.value.map((r) => r.qty_31_90) },
      { name: '90 天以上', type: 'bar', stack: 'age', data: stockRows.value.map((r) => r.qty_90_plus) }
    ]
  })
}

// ---------- 出入库明细 ----------
const mvLoading = ref(false)
const mvRows = ref<MovementRow[]>([])
const dateRange = ref<[string, string] | null>(null)
const mvQuery = reactive<MovementQuery>({ pageNum: 1, pageSize: 10 })
const mvPagination = ref<TablePaginationConfig>({
  current: 1,
  pageSize: 10,
  total: 0,
  showSizeChanger: true,
  showTotal: (t) => `共 ${t} 条`
})

const mvColumns = [
  { title: '时间', dataIndex: 'create_time', key: 'create_time', width: 170 },
  { title: '类型', dataIndex: 'biz_type', key: 'biz_type', width: 110 },
  { title: '单号', dataIndex: 'order_no', key: 'order_no' },
  { title: '商品编码', dataIndex: 'sku_code', key: 'sku_code' },
  { title: '商品名称', dataIndex: 'sku_name', key: 'sku_name' },
  { title: '库位', dataIndex: 'location_code', key: 'location_code' },
  { title: '变动数量', dataIndex: 'change_qty', key: 'change_qty', width: 100 },
  { title: '结存数量', dataIndex: 'balance_qty', key: 'balance_qty', width: 100 },
  { title: '操作人', dataIndex: 'operator', key: 'operator', width: 90 }
]

const exportParams = computed(() => {
  const p: Record<string, string> = {}
  if (mvQuery.bizType) p.bizType = mvQuery.bizType
  if (mvQuery.orderNo) p.orderNo = mvQuery.orderNo
  if (mvQuery.keyword) p.keyword = mvQuery.keyword
  if (dateRange.value) {
    p.startDate = dateRange.value[0]
    p.endDate = dateRange.value[1]
  }
  return p
})

function onDateChange() {
  loadMovement(1)
}

async function loadMovement(pageNum?: number) {
  if (pageNum) mvQuery.pageNum = pageNum
  mvLoading.value = true
  try {
    const res = await movementReport({ ...mvQuery, ...exportParams.value })
    mvRows.value = res.records
    mvPagination.value = { ...mvPagination.value, current: res.current, pageSize: res.size, total: res.total }
  } finally {
    mvLoading.value = false
  }
}

function onMvTableChange(pag: TablePaginationConfig) {
  mvQuery.pageNum = pag.current || 1
  mvQuery.pageSize = pag.pageSize || 10
  loadMovement()
}

// ---------- 出入库统计 ----------
const statDays = ref(30)
const statGrain = ref<'day' | 'month'>('day')
const stat = ref<IoStat | null>(null)
const trendChartRef = ref<HTMLElement>()
const topChartRef = ref<HTMLElement>()
let trendChart: echarts.ECharts | null = null
let topChart: echarts.ECharts | null = null

const ownerColumns = [
  { title: '货主', dataIndex: 'owner_name', key: 'owner_name' },
  { title: '入库量', dataIndex: 'in_qty', key: 'in_qty', width: 90 },
  { title: '出库量', dataIndex: 'out_qty', key: 'out_qty', width: 90 }
]

async function loadStat() {
  stat.value = await ioStat(statDays.value, statGrain.value)
  await nextTick()
  if (trendChartRef.value) {
    trendChart = trendChart || echarts.init(trendChartRef.value)
    trendChart.setOption({
      tooltip: { trigger: 'axis' },
      legend: { top: 0 },
      grid: { left: 48, right: 16, top: 40, bottom: 32 },
      xAxis: { type: 'category', data: stat.value.trend.map((t) => t.d) },
      yAxis: { type: 'value' },
      series: [
        { name: '入库量', type: 'bar', data: stat.value.trend.map((t) => t.in_qty) },
        { name: '出库量', type: 'bar', data: stat.value.trend.map((t) => t.out_qty) },
        { name: '上架量', type: 'line', smooth: true, data: stat.value.trend.map((t) => t.put_qty) }
      ]
    })
  }
  if (topChartRef.value) {
    topChart = topChart || echarts.init(topChartRef.value)
    topChart.setOption({
      tooltip: { trigger: 'axis' },
      grid: { left: 120, right: 24, top: 16, bottom: 32 },
      xAxis: { type: 'value' },
      yAxis: { type: 'category', data: stat.value.topSkus.map((s) => s.sku_name).reverse() },
      series: [{ type: 'bar', data: stat.value.topSkus.map((s) => s.out_qty).reverse() }]
    })
  }
}

async function onExport(kind: 'stock' | 'movement', params: Record<string, string>) {
  exporting.value = true
  try {
    await exportCsv(kind, params)
    message.success('已开始下载')
  } catch {
    message.error('导出失败，请稍后重试')
  } finally {
    exporting.value = false
  }
}

// ---------- AI 分析：ABC 分类与周转率 ----------
const aiDays = ref(30)
const aiLoading = ref(false)
const abc = ref<Awaited<ReturnType<typeof abcAnalysis>> | null>(null)
const turnover = ref<Awaited<ReturnType<typeof turnoverAnalysis>> | null>(null)
const abcColumns = [
  { title: '商品编码', dataIndex: 'skuCode', width: 130 },
  { title: '商品名称', dataIndex: 'skuName' },
  { title: '分类', dataIndex: 'category', width: 120 },
  { title: '出库数量', dataIndex: 'outQty', width: 100 },
  { title: '出库次数', dataIndex: 'outTimes', width: 100 },
  { title: '占比(%)', dataIndex: 'ratio', width: 90 },
  { title: 'ABC', key: 'abcClass', width: 80 }
]
const turnoverColumns = [
  { title: '商品编码', dataIndex: 'skuCode', width: 130 },
  { title: '商品名称', dataIndex: 'skuName' },
  { title: '期间出库', dataIndex: 'outQty', width: 100 },
  { title: '期末库存', dataIndex: 'endQty', width: 100 },
  { title: '平均库存', dataIndex: 'avgStock', width: 100 },
  { title: '周转率', dataIndex: 'turnoverRate', width: 100 }
]

async function loadAi() {
  aiLoading.value = true
  try {
    const [a, t] = await Promise.all([abcAnalysis(aiDays.value), turnoverAnalysis(aiDays.value)])
    abc.value = a
    turnover.value = t
  } finally {
    aiLoading.value = false
  }
}

let resizeObserver: ResizeObserver | null = null

// 切到统计页时图表容器才存在，首次进入需要延迟渲染
watch(activeTab, (key) => {
  if (key === 'stat') nextTick(() => loadStat())
  if (key === 'ai' && !abc.value) loadAi()
})

onMounted(() => {
  loadStock()
  loadMovement()
  resizeObserver = new ResizeObserver(() => {
    stockChart?.resize()
    trendChart?.resize()
    topChart?.resize()
  })
  if (stockChartRef.value) resizeObserver.observe(stockChartRef.value)
})

onBeforeUnmount(() => {
  resizeObserver?.disconnect()
  stockChart?.dispose()
  trendChart?.dispose()
  topChart?.dispose()
})
</script>

<style scoped>
.ai-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}
.report-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
}
.chart-box {
  height: 320px;
  width: 100%;
}
.chart-box.wide {
  height: 300px;
}
.chart-title {
  font-size: 13px;
  font-weight: 600;
  color: #0e7490;
  padding-left: 10px;
  border-left: 3px solid #0ea5b7;
  line-height: 1.2;
  margin: 8px 0;
}
</style>
