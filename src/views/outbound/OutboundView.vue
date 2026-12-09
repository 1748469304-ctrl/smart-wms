<template>
  <div class="page-container">
    <!-- 页头 -->
    <div class="page-header">
      <div class="ph-titles">
        <h1>出库管理</h1>
        <p>客户订单拣货发货，库存实时扣减并写入流水台账</p>
      </div>
      <div class="ph-actions">
        <a-button type="primary" @click="openCreate">
          <template #icon><PlusOutlined /></template>
          新建出库单
        </a-button>
      </div>
    </div>

    <a-card class="wms-card filter-card" :bordered="false">
      <a-form layout="inline" :model="query">
        <a-form-item label="出库单号">
          <a-input v-model:value="query.orderNo" placeholder="请输入单号" allow-clear @pressEnter="loadData(1)" />
        </a-form-item>
        <a-form-item label="状态">
          <a-select v-model:value="query.status" placeholder="全部" allow-clear style="width: 120px">
            <a-select-option :value="0">待拣货</a-select-option>
            <a-select-option :value="3">拣货中</a-select-option>
            <a-select-option :value="4">待打包</a-select-option>
            <a-select-option :value="5">待发货</a-select-option>
            <a-select-option :value="1">已发货</a-select-option>
            <a-select-option :value="2">已取消</a-select-option>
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
            <a-tag :color="statusColor[record.status]">{{ statusText[record.status] }}</a-tag>
          </template>
          <template v-else-if="column.key === 'action'">
            <a-space>
              <a @click="openDetail(record)">详情</a>
              <a-popconfirm
                v-if="record.status === 0"
                title="快速发货：不走波次，按计划数量一次性拣货并发货，库存实时扣减且不可撤回"
                @confirm="onShip(record)"
              >
                <a>快速发货</a>
              </a-popconfirm>
              <a v-if="record.status === 4" @click="openPack(record)">打包</a>
              <a-popconfirm v-if="record.status === 5" title="确认发货？库存已在拣货时扣减" @confirm="onShip(record)">
                <a>发货</a>
              </a-popconfirm>
              <a @click="onPrint(record)">打印</a>
              <a v-if="record.status === 0" @click="onCancel(record)">取消</a>
              <a-popconfirm v-if="record.status === 0" title="确认删除该出库单？" @confirm="onDelete(record)">
                <a style="color: #ff4d4f">删除</a>
              </a-popconfirm>
            </a-space>
          </template>
        </template>
      </a-table>
    </a-card>

    <a-modal
      class="wms-modal"
      v-model:open="createOpen"
      title="新建出库单"
      width="760px"
      :confirm-loading="submitting"
      @ok="handleCreate"
    >
      <a-form layout="vertical">
        <div class="form-section first">单据信息</div>
        <a-row :gutter="16">
          <a-col :span="12">
            <a-form-item label="客户">
              <a-input v-model:value="form.customer" placeholder="请输入客户" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="承运商">
              <a-input v-model:value="form.carrier" placeholder="选填，如 顺丰" />
            </a-form-item>
          </a-col>
        </a-row>
        <a-row :gutter="16">
          <a-col :span="12">
            <a-form-item label="货主">
              <a-select v-model:value="form.ownerId" placeholder="选择货主" :options="ownerOptions" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="发货口">
              <a-select v-model:value="form.dockId" placeholder="选填" allow-clear :options="dockOptions" />
            </a-form-item>
          </a-col>
        </a-row>
        <a-row :gutter="16">
          <a-col :span="24">
            <a-form-item label="备注">
              <a-input v-model:value="form.remark" placeholder="选填" />
            </a-form-item>
          </a-col>
        </a-row>

        <div class="line-header">
          <span class="line-title">出库明细</span>
          <a-button type="dashed" size="small" @click="addLine">
            <template #icon><PlusOutlined /></template>
            添加一行
          </a-button>
        </div>
        <a-table row-key="_key" size="small" :columns="lineColumns" :data-source="form.lines" :pagination="false">
          <template #bodyCell="{ column, record, index }">
            <template v-if="column.key === 'skuId'">
              <a-select
                v-model:value="record.skuId"
                placeholder="选择商品"
                show-search
                :filter-option="filterOption"
                style="width: 100%"
                :options="skuOptions"
              />
            </template>
            <template v-else-if="column.key === 'locationId'">
              <a-select
                v-model:value="record.locationId"
                placeholder="选择库位"
                show-search
                :filter-option="filterOption"
                style="width: 100%"
                :options="locationOptions"
              />
            </template>
            <template v-else-if="column.key === 'planQty'">
              <a-input-number v-model:value="record.planQty" :min="1" style="width: 100%" placeholder="数量" />
            </template>
            <template v-else-if="column.key === 'op'">
              <a style="color: #ff4d4f" @click="removeLine(index)">移除</a>
            </template>
          </template>
        </a-table>
      </a-form>
    </a-modal>

    <a-drawer class="wms-drawer" v-model:open="detailOpen" title="出库单详情" width="640px">
      <a-descriptions v-if="detail" :column="2" bordered size="small">
        <a-descriptions-item label="出库单号" :span="2">{{ detail.orderNo }}</a-descriptions-item>
        <a-descriptions-item label="客户">{{ detail.customer || '-' }}</a-descriptions-item>
        <a-descriptions-item label="货主">{{ detail.ownerName || '-' }}</a-descriptions-item>
        <a-descriptions-item label="发货口">{{ detail.dockName || '-' }}</a-descriptions-item>
        <a-descriptions-item label="承运商">{{ detail.carrier || '-' }}</a-descriptions-item>
        <a-descriptions-item label="状态">
          <a-tag :color="statusColor[detail.status]">{{ statusText[detail.status] }}</a-tag>
        </a-descriptions-item>
        <a-descriptions-item label="所属波次">{{ detail.waveNo || '未加入波次' }}</a-descriptions-item>
        <a-descriptions-item label="总数量">{{ detail.totalQty }}</a-descriptions-item>
        <a-descriptions-item label="已拣数量">{{ detail.pickedQty ?? 0 }}</a-descriptions-item>
        <a-descriptions-item label="业务时间">{{ detail.bizTime || '-' }}</a-descriptions-item>
        <a-descriptions-item label="备注" :span="2">{{ detail.remark || '-' }}</a-descriptions-item>
      </a-descriptions>
      <a-table
        v-if="detail"
        class="wms-table"
        style="margin-top: 16px"
        row-key="detailId"
        size="small"
        :columns="detailColumns"
        :data-source="detail.details"
        :pagination="false"
      />
      <template v-if="detail && detail.packages && detail.packages.length">
        <div class="line-header" style="margin-top: 16px">
          <span class="line-title">包裹信息</span>
        </div>
        <a-table
          class="wms-table"
          row-key="id"
          size="small"
          :columns="packageColumns"
          :data-source="detail.packages"
          :pagination="false"
        >
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'pkgStatus'">
              <a-tag :color="record.status === 1 ? 'green' : 'blue'">{{ record.status === 1 ? '已发货' : '已打包' }}</a-tag>
            </template>
          </template>
        </a-table>
      </template>
    </a-drawer>

    <!-- 打包 -->
    <a-modal
      class="wms-modal"
      v-model:open="packOpen"
      title="打包"
      :confirm-loading="submitting"
      width="560px"
      @ok="handlePack"
    >
      <a-alert
        style="margin-bottom: 12px"
        type="info"
        show-icon
        message="打包数量等于实拣数量；缺货行的打包数量为 0"
      />
      <a-form layout="vertical">
        <a-row :gutter="16">
          <a-col :span="12">
            <a-form-item label="承运商">
              <a-input v-model:value="packForm.carrier" placeholder="如 顺丰" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="运单号">
              <a-input v-model:value="packForm.trackingNo" placeholder="选填" />
            </a-form-item>
          </a-col>
        </a-row>
        <a-row :gutter="16">
          <a-col :span="8">
            <a-form-item label="长(cm)">
              <a-input-number v-model:value="packForm.lengthCm" :min="0" style="width: 100%" />
            </a-form-item>
          </a-col>
          <a-col :span="8">
            <a-form-item label="宽(cm)">
              <a-input-number v-model:value="packForm.widthCm" :min="0" style="width: 100%" />
            </a-form-item>
          </a-col>
          <a-col :span="8">
            <a-form-item label="高(cm)">
              <a-input-number v-model:value="packForm.heightCm" :min="0" style="width: 100%" />
            </a-form-item>
          </a-col>
        </a-row>
        <a-form-item label="重量(kg)">
          <a-input-number v-model:value="packForm.weightKg" :min="0" :step="0.1" style="width: 100%" />
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref, onMounted } from 'vue'
import { message } from 'ant-design-vue'
import { PlusOutlined } from '@ant-design/icons-vue'
import type { TablePaginationConfig } from 'ant-design-vue'
import {
  pageOutbound,
  getOutbound,
  createOutbound,
  shipOutbound,
  packOutbound,
  OUTBOUND_STATUS,
  cancelOutbound,
  deleteOutbound,
  type OutboundOrder,
  type OutboundOrderDetail,
  type OutboundOrderForm,
  type OutboundQuery,
  type OutboundLine
} from '@/api/outbound'
import { listEnabledSku, type Sku } from '@/api/sku'
import { listEnabledLocation, type WmsLocation } from '@/api/location'
import { listOwner, listDock, type WmsOwner, type WmsDock } from '@/api/master'
import { openPrintPage } from '@/api/print'

const loading = ref(false)
const submitting = ref(false)
const createOpen = ref(false)
const detailOpen = ref(false)
const tableData = ref<OutboundOrder[]>([])
const detail = ref<OutboundOrderDetail | null>(null)
const skuOptions = ref<{ value: number; label: string }[]>([])
const locationOptions = ref<{ value: number; label: string }[]>([])
const ownerOptions = ref<{ value: number; label: string }[]>([])
const dockOptions = ref<{ value: number; label: string }[]>([])
const packOpen = ref(false)
let packOrderId = 0
const packForm = reactive<{
  carrier: string
  trackingNo: string
  lengthCm?: number
  widthCm?: number
  heightCm?: number
  weightKg?: number
}>({ carrier: '', trackingNo: '' })

const query = reactive<OutboundQuery>({ pageNum: 1, pageSize: 10 })
const pagination = ref<TablePaginationConfig>({
  current: 1,
  pageSize: 10,
  total: 0,
  showSizeChanger: true,
  showTotal: (t) => `共 ${t} 条`
})

const statusText: Record<number, string> = {
  [OUTBOUND_STATUS.PENDING_PICK]: '待拣货',
  [OUTBOUND_STATUS.PICKING]: '拣货中',
  [OUTBOUND_STATUS.PENDING_PACK]: '待打包',
  [OUTBOUND_STATUS.PENDING_SHIP]: '待发货',
  [OUTBOUND_STATUS.SHIPPED]: '已发货',
  [OUTBOUND_STATUS.CANCELLED]: '已取消'
}
const statusColor: Record<number, string> = {
  [OUTBOUND_STATUS.PENDING_PICK]: 'orange',
  [OUTBOUND_STATUS.PICKING]: 'blue',
  [OUTBOUND_STATUS.PENDING_PACK]: 'purple',
  [OUTBOUND_STATUS.PENDING_SHIP]: 'cyan',
  [OUTBOUND_STATUS.SHIPPED]: 'green',
  [OUTBOUND_STATUS.CANCELLED]: 'default'
}

const columns = [
  { title: '出库单号', dataIndex: 'orderNo', key: 'orderNo' },
  { title: '客户', dataIndex: 'customer', key: 'customer' },
  { title: '总数量', dataIndex: 'totalQty', key: 'totalQty', width: 90 },
  { title: '已拣', dataIndex: 'pickedQty', key: 'pickedQty', width: 80 },
  { title: '状态', dataIndex: 'status', key: 'status', width: 100 },
  { title: '业务时间', dataIndex: 'bizTime', key: 'bizTime', width: 180 },
  { title: '创建时间', dataIndex: 'createTime', key: 'createTime', width: 180 },
  { title: '操作', key: 'action', width: 260 }
]

const lineColumns = [
  { title: '商品', key: 'skuId' },
  { title: '拣货库位', key: 'locationId' },
  { title: '计划数量', key: 'planQty', width: 110 },
  { title: '操作', key: 'op', width: 70 }
]

const detailColumns = [
  { title: '商品编码', dataIndex: 'skuCode', key: 'skuCode' },
  { title: '商品名称', dataIndex: 'skuName', key: 'skuName' },
  { title: '库位', dataIndex: 'locationCode', key: 'locationCode' },
  { title: '计划', dataIndex: 'planQty', key: 'planQty', width: 70 },
  { title: '已拣', dataIndex: 'pickedQty', key: 'pickedQty', width: 70 },
  { title: '已打包', dataIndex: 'packedQty', key: 'packedQty', width: 76 }
]

const packageColumns = [
  { title: '包裹号', dataIndex: 'packageNo', key: 'packageNo' },
  { title: '承运商', dataIndex: 'carrier', key: 'carrier' },
  { title: '运单号', dataIndex: 'trackingNo', key: 'trackingNo' },
  { title: '重量(kg)', dataIndex: 'weightKg', key: 'weightKg', width: 90 },
  { title: '状态', key: 'pkgStatus', width: 90 }
]

let lineSeq = 0
const form = reactive<OutboundOrderForm>({
  customer: '',
  ownerId: undefined,
  dockId: undefined,
  carrier: '',
  remark: '',
  lines: []
})

function filterOption(input: string, option: { label: string }) {
  return option.label.toLowerCase().includes(input.toLowerCase())
}

function addLine() {
  form.lines.push({ _key: ++lineSeq, skuId: undefined, locationId: undefined, planQty: undefined })
}

function removeLine(index: number) {
  form.lines.splice(index, 1)
}

async function loadData(pageNum?: number) {
  if (pageNum) query.pageNum = pageNum
  loading.value = true
  try {
    const res = await pageOutbound({ ...query })
    tableData.value = res.records
    pagination.value = { ...pagination.value, current: res.current, pageSize: res.size, total: res.total }
  } finally {
    loading.value = false
  }
}

function resetQuery() {
  query.orderNo = ''
  query.status = undefined
  loadData(1)
}

function onTableChange(pag: TablePaginationConfig) {
  query.pageNum = pag.current || 1
  query.pageSize = pag.pageSize || 10
  loadData()
}

async function openCreate() {
  const [skus, locations, owners, docks] = await Promise.all([
    listEnabledSku(),
    listEnabledLocation(),
    listOwner(),
    listDock(2)
  ])
  skuOptions.value = skus.map((s: Sku) => ({ value: s.id!, label: `${s.skuCode} ${s.skuName}` }))
  locationOptions.value = locations
    .filter((l: WmsLocation) => l.locationCode !== 'STAGE-IN')
    .map((l: WmsLocation) => ({ value: l.id!, label: l.locationCode }))
  ownerOptions.value = owners.map((o: WmsOwner) => ({ value: o.id!, label: o.ownerName }))
  dockOptions.value = docks.map((d: WmsDock) => ({ value: d.id!, label: d.dockName }))
  form.customer = ''
  form.ownerId = owners[0]?.id
  form.dockId = undefined
  form.carrier = ''
  form.remark = ''
  form.lines = []
  addLine()
  createOpen.value = true
}

async function handleCreate() {
  if (form.lines.length === 0) {
    message.warning('请至少添加一条明细')
    return
  }
  const invalid = form.lines.some((l) => !l.skuId || !l.locationId || !l.planQty)
  if (invalid) {
    message.warning('请完整填写每行的商品、库位和数量')
    return
  }
  submitting.value = true
  try {
    await createOutbound({ ...form, warehouseId: 1 })
    message.success('出库单创建成功')
    createOpen.value = false
    loadData()
  } finally {
    submitting.value = false
  }
}

async function openDetail(record: OutboundOrder) {
  detail.value = await getOutbound(record.id)
  detailOpen.value = true
}

async function onShip(record: OutboundOrder) {
  await shipOutbound(record.id)
  message.success(record.status === 5 ? '发货已确认' : '快速发货完成，库存已扣减')
  loadData()
}

function openPack(record: OutboundOrder) {
  packOrderId = record.id
  Object.assign(packForm, {
    carrier: record.carrier || '',
    trackingNo: '',
    lengthCm: undefined,
    widthCm: undefined,
    heightCm: undefined,
    weightKg: undefined
  })
  packOpen.value = true
}

async function handlePack() {
  submitting.value = true
  try {
    await packOutbound(packOrderId, { ...packForm })
    message.success('打包完成，出库单进入待发货')
    packOpen.value = false
    loadData()
  } finally {
    submitting.value = false
  }
}

function onPrint(record: OutboundOrder) {
  openPrintPage('outbound', record.id)
}

async function onCancel(record: OutboundOrder) {
  await cancelOutbound(record.id)
  message.success('出库单已取消')
  loadData()
}

async function onDelete(record: OutboundOrder) {
  await deleteOutbound(record.id)
  message.success('删除成功')
  loadData()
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
