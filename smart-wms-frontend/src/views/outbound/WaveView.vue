<template>
  <div class="page-container">
    <div class="page-header">
      <div class="ph-titles">
        <h1>波次管理</h1>
        <p>把多张待拣货出库单合并为一个波次，按库位拣货顺序生成拣货任务</p>
      </div>
      <div class="ph-actions">
        <a-button type="primary" @click="openCreate">
          <template #icon><PlusOutlined /></template>
          创建波次
        </a-button>
      </div>
    </div>

    <a-card class="wms-card filter-card" :bordered="false">
      <a-form layout="inline" :model="query">
        <a-form-item label="波次号">
          <a-input v-model:value="query.waveNo" placeholder="请输入波次号" allow-clear @pressEnter="loadData(1)" />
        </a-form-item>
        <a-form-item label="状态">
          <a-select v-model:value="query.status" placeholder="全部" allow-clear style="width: 120px">
            <a-select-option v-for="(text, key) in waveStatusText" :key="key" :value="Number(key)">{{ text }}</a-select-option>
          </a-select>
        </a-form-item>
        <a-form-item>
          <a-space>
            <a-button type="primary" @click="loadData(1)">查询</a-button>
            <a-button @click="resetQuery">重置</a-button>
          </a-space>
        </a-form-item>
      </a-form>
    </a-card>

    <a-card class="wms-card table-card" :bordered="false">
      <a-table
        class="wms-table"
        row-key="id"
        :columns="columns"
        :data-source="tableData"
        :loading="loading"
        :pagination="pagination"
        :scroll="{ x: 'max-content' }"
        @change="onTableChange"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'status'">
            <a-tag :color="waveStatusColor[record.status]">{{ waveStatusText[record.status] || record.status }}</a-tag>
          </template>
          <template v-else-if="column.key === 'action'">
            <a-space>
              <a @click="openDetail(record)">详情</a>
              <a-popconfirm
                v-if="record.status === WAVE_STATUS.PENDING"
                title="开始拣货后，拣货人员即可在「拣货管理」中确认拣货"
                @confirm="onStart(record)"
              >
                <a>开始拣货</a>
              </a-popconfirm>
              <a-popconfirm
                v-if="record.status === WAVE_STATUS.PENDING"
                title="取消波次将释放其中的出库单，确认取消？"
                @confirm="onCancel(record)"
              >
                <a>取消</a>
              </a-popconfirm>
              <a @click="onPrint(record)">打印拣货单</a>
            </a-space>
          </template>
        </template>
      </a-table>
    </a-card>

    <!-- 创建波次 -->
    <a-modal
      class="wms-modal"
      v-model:open="createOpen"
      title="创建波次"
      width="860px"
      :confirm-loading="submitting"
      @ok="handleCreate"
    >
      <a-form layout="vertical">
        <a-row :gutter="16">
          <a-col :span="12">
            <a-form-item label="发货口岸">
              <a-select v-model:value="createForm.dockId" placeholder="选填" allow-clear :options="dockOptions" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="备注">
              <a-input v-model:value="createForm.remark" placeholder="选填" />
            </a-form-item>
          </a-col>
        </a-row>
        <div class="line-header">
          <span class="line-title">选择待拣货出库单（已选 {{ createForm.outboundIds.length }} 张）</span>
        </div>
        <a-table
          row-key="id"
          size="small"
          :columns="pickColumns"
          :data-source="pendingOrders"
          :pagination="false"
          :row-selection="{ selectedRowKeys: createForm.outboundIds, onChange: onSelectionChange }"
          :locale="{ emptyText: '没有待拣货的出库单' }"
        />
      </a-form>
    </a-modal>

    <!-- 波次详情 -->
    <a-drawer class="wms-drawer" v-model:open="detailOpen" title="波次详情" width="720px">
      <a-descriptions v-if="detail" :column="2" bordered size="small">
        <a-descriptions-item label="波次号" :span="2">{{ detail.waveNo }}</a-descriptions-item>
        <a-descriptions-item label="状态">
          <a-tag :color="waveStatusColor[detail.status]">{{ waveStatusText[detail.status] }}</a-tag>
        </a-descriptions-item>
        <a-descriptions-item label="发货口岸">{{ detail.dockName || '-' }}</a-descriptions-item>
        <a-descriptions-item label="出库单数">{{ detail.orderCount }}</a-descriptions-item>
        <a-descriptions-item label="商品总数">{{ detail.totalQty }}</a-descriptions-item>
        <a-descriptions-item label="创建时间" :span="2">{{ detail.createTime }}</a-descriptions-item>
      </a-descriptions>
      <div class="line-header" style="margin-top: 16px">
        <span class="line-title">拣货任务（按拣货顺序排列）</span>
      </div>
      <a-table
        v-if="detail"
        class="wms-table"
        row-key="id"
        size="small"
        :columns="taskColumns"
        :data-source="detail.tasks"
        :pagination="false"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'status'">
            <a-tag :color="taskStatusColor[record.status]">{{ taskStatusText[record.status] || record.status }}</a-tag>
          </template>
        </template>
      </a-table>
    </a-drawer>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref, onMounted } from 'vue'
import { message } from 'ant-design-vue'
import { PlusOutlined } from '@ant-design/icons-vue'
import type { TablePaginationConfig } from 'ant-design-vue'
import {
  pageWave,
  getWave,
  createWave,
  startWave,
  cancelWave,
  WAVE_STATUS,
  TASK_STATUS,
  type WmsWave,
  type WaveDetail
} from '@/api/wave'
import { pageOutbound, type OutboundOrder } from '@/api/outbound'
import { listDock } from '@/api/master'
import { openPrintPage } from '@/api/print'

const loading = ref(false)
const submitting = ref(false)
const createOpen = ref(false)
const detailOpen = ref(false)
const tableData = ref<WmsWave[]>([])
const detail = ref<WaveDetail | null>(null)
const pendingOrders = ref<OutboundOrder[]>([])
const dockOptions = ref<{ value: number; label: string }[]>([])

const query = reactive({ pageNum: 1, pageSize: 10, waveNo: '', status: undefined as number | undefined })
const pagination = ref<TablePaginationConfig>({
  current: 1,
  pageSize: 10,
  total: 0,
  showSizeChanger: true,
  showTotal: (t) => `共 ${t} 条`
})

const waveStatusText: Record<number, string> = {
  [WAVE_STATUS.PENDING]: '待拣货',
  [WAVE_STATUS.PICKING]: '拣货中',
  [WAVE_STATUS.DONE]: '已完成',
  [WAVE_STATUS.CANCELLED]: '已取消'
}
const waveStatusColor: Record<number, string> = {
  [WAVE_STATUS.PENDING]: 'orange',
  [WAVE_STATUS.PICKING]: 'blue',
  [WAVE_STATUS.DONE]: 'green',
  [WAVE_STATUS.CANCELLED]: 'default'
}
const taskStatusText: Record<number, string> = {
  [TASK_STATUS.PENDING]: '待拣',
  [TASK_STATUS.PICKED]: '已拣',
  [TASK_STATUS.SHORTAGE]: '缺货'
}
const taskStatusColor: Record<number, string> = {
  [TASK_STATUS.PENDING]: 'orange',
  [TASK_STATUS.PICKED]: 'green',
  [TASK_STATUS.SHORTAGE]: 'red'
}

const columns = [
  { title: '波次号', dataIndex: 'waveNo', key: 'waveNo' },
  { title: '出库单数', dataIndex: 'orderCount', key: 'orderCount', width: 100 },
  { title: '商品总数', dataIndex: 'totalQty', key: 'totalQty', width: 100 },
  { title: '状态', dataIndex: 'status', key: 'status', width: 100 },
  { title: '创建时间', dataIndex: 'createTime', key: 'createTime', width: 180 },
  { title: '操作', key: 'action', width: 240 }
]

const pickColumns = [
  { title: '出库单号', dataIndex: 'orderNo', key: 'orderNo' },
  { title: '客户', dataIndex: 'customer', key: 'customer' },
  { title: '总数量', dataIndex: 'totalQty', key: 'totalQty', width: 90 },
  { title: '创建时间', dataIndex: 'createTime', key: 'createTime', width: 180 }
]

const taskColumns = [
  { title: '顺序', dataIndex: 'pickSeq', key: 'pickSeq', width: 64 },
  { title: '库位', dataIndex: 'locationCode', key: 'locationCode' },
  { title: '商品编码', dataIndex: 'skuCode', key: 'skuCode' },
  { title: '商品名称', dataIndex: 'skuName', key: 'skuName' },
  { title: '应拣', dataIndex: 'pickQty', key: 'pickQty', width: 70 },
  { title: '实拣', dataIndex: 'pickedQty', key: 'pickedQty', width: 70 },
  { title: '状态', dataIndex: 'status', key: 'status', width: 80 },
  { title: '出库单号', dataIndex: 'orderNo', key: 'orderNo' }
]

const createForm = reactive<{ outboundIds: number[]; dockId?: number; remark?: string }>({
  outboundIds: [],
  dockId: undefined,
  remark: ''
})

async function loadData(pageNum?: number) {
  if (pageNum) query.pageNum = pageNum
  loading.value = true
  try {
    const res = await pageWave({ ...query })
    tableData.value = res.records
    pagination.value = { ...pagination.value, current: res.current, pageSize: res.size, total: res.total }
  } finally {
    loading.value = false
  }
}

function resetQuery() {
  query.waveNo = ''
  query.status = undefined
  loadData(1)
}

function onTableChange(pag: TablePaginationConfig) {
  query.pageNum = pag.current || 1
  query.pageSize = pag.pageSize || 10
  loadData()
}

async function openCreate() {
  const [page, docks] = await Promise.all([
    pageOutbound({ pageNum: 1, pageSize: 100, status: 0 }),
    listDock(2)
  ])
  pendingOrders.value = page.records
  dockOptions.value = docks.map((d) => ({ value: d.id!, label: d.dockName }))
  createForm.outboundIds = []
  createForm.dockId = undefined
  createForm.remark = ''
  createOpen.value = true
}

function onSelectionChange(keys: (string | number)[]) {
  createForm.outboundIds = keys.map((k) => Number(k))
}

async function handleCreate() {
  if (createForm.outboundIds.length === 0) {
    message.warning('请至少选择一张待拣货出库单')
    return
  }
  submitting.value = true
  try {
    await createWave({ ...createForm })
    message.success('波次已创建，拣货任务已按库位顺序生成')
    createOpen.value = false
    loadData()
  } finally {
    submitting.value = false
  }
}

async function openDetail(record: WmsWave) {
  detail.value = await getWave(record.id)
  detailOpen.value = true
}

async function onStart(record: WmsWave) {
  await startWave(record.id)
  message.success('波次已开始拣货')
  loadData()
}

async function onCancel(record: WmsWave) {
  await cancelWave(record.id)
  message.success('波次已取消，出库单已释放')
  loadData()
}

function onPrint(record: WmsWave) {
  openPrintPage('wave', record.id)
}

onMounted(() => loadData())
</script>

<style scoped>
.line-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin: 0 0 10px;
}
.line-title {
  font-size: 13px;
  font-weight: 600;
  color: #0e7490;
  padding-left: 10px;
  border-left: 3px solid #0ea5b7;
  line-height: 1.2;
}
</style>
