<template>
  <div>
    <a-card :bordered="false">
      <a-form layout="inline" :model="query">
        <a-form-item label="出库单号">
          <a-input v-model:value="query.orderNo" placeholder="请输入单号" allow-clear @pressEnter="loadData(1)" />
        </a-form-item>
        <a-form-item label="状态">
          <a-select v-model:value="query.status" placeholder="全部" allow-clear style="width: 120px">
            <a-select-option :value="0">待发货</a-select-option>
            <a-select-option :value="1">已发货</a-select-option>
            <a-select-option :value="2">已取消</a-select-option>
          </a-select>
        </a-form-item>
        <a-form-item>
          <a-space>
            <a-button type="primary" @click="loadData(1)">查询</a-button>
            <a-button @click="resetQuery">重置</a-button>
            <a-button type="primary" ghost @click="openCreate">新建出库单</a-button>
          </a-space>
        </a-form-item>
      </a-form>
    </a-card>

    <a-card style="margin-top: 16px">
      <a-table
        row-key="id"
        :columns="columns"
        :data-source="tableData"
        :loading="loading"
        :pagination="pagination"
        @change="onTableChange"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'status'">
            <a-tag :color="statusColor[record.status]">{{ statusText[record.status] }}</a-tag>
          </template>
          <template v-else-if="column.key === 'action'">
            <a-space>
              <a @click="openDetail(record)">详情</a>
              <a v-if="record.status === 0" @click="onShip(record)">拣货发货</a>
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
      v-model:open="createOpen"
      title="新建出库单"
      width="760px"
      :confirm-loading="submitting"
      @ok="handleCreate"
    >
      <a-form layout="vertical">
        <a-row :gutter="16">
          <a-col :span="12">
            <a-form-item label="客户">
              <a-input v-model:value="form.customer" placeholder="请输入客户" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="备注">
              <a-input v-model:value="form.remark" placeholder="选填" />
            </a-form-item>
          </a-col>
        </a-row>

        <div class="line-header">
          <span>出库明细</span>
          <a-button type="dashed" size="small" @click="addLine">添加一行</a-button>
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

    <a-drawer v-model:open="detailOpen" title="出库单详情" width="640px">
      <a-descriptions v-if="detail" :column="2" bordered size="small">
        <a-descriptions-item label="出库单号" :span="2">{{ detail.orderNo }}</a-descriptions-item>
        <a-descriptions-item label="客户">{{ detail.customer || '-' }}</a-descriptions-item>
        <a-descriptions-item label="状态">
          <a-tag :color="statusColor[detail.status]">{{ statusText[detail.status] }}</a-tag>
        </a-descriptions-item>
        <a-descriptions-item label="总数量">{{ detail.totalQty }}</a-descriptions-item>
        <a-descriptions-item label="业务时间">{{ detail.bizTime || '-' }}</a-descriptions-item>
        <a-descriptions-item label="备注" :span="2">{{ detail.remark || '-' }}</a-descriptions-item>
      </a-descriptions>
      <a-table
        v-if="detail"
        style="margin-top: 16px"
        row-key="detailId"
        size="small"
        :columns="detailColumns"
        :data-source="detail.details"
        :pagination="false"
      />
    </a-drawer>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref, onMounted } from 'vue'
import { message } from 'ant-design-vue'
import type { TablePaginationConfig } from 'ant-design-vue'
import {
  pageOutbound,
  getOutbound,
  createOutbound,
  shipOutbound,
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

const loading = ref(false)
const submitting = ref(false)
const createOpen = ref(false)
const detailOpen = ref(false)
const tableData = ref<OutboundOrder[]>([])
const detail = ref<OutboundOrderDetail | null>(null)
const skuOptions = ref<{ value: number; label: string }[]>([])
const locationOptions = ref<{ value: number; label: string }[]>([])

const query = reactive<OutboundQuery>({ pageNum: 1, pageSize: 10 })
const pagination = ref<TablePaginationConfig>({
  current: 1,
  pageSize: 10,
  total: 0,
  showSizeChanger: true,
  showTotal: (t) => `共 ${t} 条`
})

const statusText = ['待发货', '已发货', '已取消']
const statusColor = ['orange', 'green', 'default']

const columns = [
  { title: '出库单号', dataIndex: 'orderNo', key: 'orderNo' },
  { title: '客户', dataIndex: 'customer', key: 'customer' },
  { title: '总数量', dataIndex: 'totalQty', key: 'totalQty', width: 90 },
  { title: '状态', dataIndex: 'status', key: 'status', width: 100 },
  { title: '业务时间', dataIndex: 'bizTime', key: 'bizTime', width: 180 },
  { title: '创建时间', dataIndex: 'createTime', key: 'createTime', width: 180 },
  { title: '操作', key: 'action', width: 210 }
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
  { title: '实发', dataIndex: 'actualQty', key: 'actualQty', width: 70 }
]

let lineSeq = 0
const form = reactive<OutboundOrderForm>({ customer: '', remark: '', lines: [] })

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
  const [skus, locations] = await Promise.all([listEnabledSku(), listEnabledLocation()])
  skuOptions.value = skus.map((s: Sku) => ({ value: s.id!, label: `${s.skuCode} ${s.skuName}` }))
  locationOptions.value = locations.map((l: WmsLocation) => ({ value: l.id!, label: l.locationCode }))
  form.customer = ''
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
  message.success('拣货发货完成，库存已扣减')
  loadData()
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
  margin: 8px 0;
  font-weight: 600;
}
</style>
