<template>
  <div class="page-container">
    <!-- 页头 -->
    <div class="page-header">
      <div class="ph-titles">
        <h1>入库管理</h1>
        <p>供应商到货收货上架，库存实时累加并写入流水台账</p>
      </div>
      <div class="ph-actions">
        <a-button type="primary" @click="openCreate">
          <template #icon><PlusOutlined /></template>
          新建入库单
        </a-button>
        <a-upload
          :before-upload="() => false"
          :show-file-list="false"
          accept="image/*"
          @change="onOcrChange"
        >
          <a-button :loading="ocrLoading">
            <template #icon><UploadOutlined /></template>
            识别单据建单
          </a-button>
        </a-upload>
      </div>
    </div>

    <a-card class="wms-card filter-card" :bordered="false">
      <a-form layout="inline" :model="query">
        <a-form-item label="入库单号">
          <a-input v-model:value="query.orderNo" placeholder="请输入单号" allow-clear @pressEnter="loadData(1)" />
        </a-form-item>
        <a-form-item label="状态">
          <a-select v-model:value="query.status" placeholder="全部" allow-clear style="width: 120px">
            <a-select-option :value="0">待收货</a-select-option>
            <a-select-option :value="3">待上架</a-select-option>
            <a-select-option :value="1">已上架</a-select-option>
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
              <a-popconfirm v-if="record.status === 0" title="确认收货并全部上架？库存将按计划数量累加且不可撤回" @confirm="onReceive(record)">
                <a>收货上架</a>
              </a-popconfirm>
              <a-popconfirm
                v-if="record.status === 0"
                title="仅收货：商品先进入收货暂存区，之后在上架环节指定库位"
                @confirm="onReceiveToStaging(record)"
              >
                <a>收货</a>
              </a-popconfirm>
              <a v-if="record.status === 3" @click="openPutAway(record)">上架</a>
              <a @click="onPrint(record)">打印</a>
              <a v-if="record.status === 0" @click="onCancel(record)">取消</a>
              <a-popconfirm v-if="record.status === 0" title="确认删除该入库单？" @confirm="onDelete(record)">
                <a style="color: #ff4d4f">删除</a>
              </a-popconfirm>
            </a-space>
          </template>
        </template>
      </a-table>
    </a-card>

    <!-- 新建入库单 -->
    <a-modal
      class="wms-modal"
      v-model:open="createOpen"
      title="新建入库单"
      width="760px"
      :confirm-loading="submitting"
      @ok="handleCreate"
    >
      <a-form layout="vertical">
        <div class="form-section first">单据信息</div>
        <a-row :gutter="16">
          <a-col :span="12">
            <a-form-item label="货主">
              <a-select v-model:value="form.ownerId" placeholder="选择货主" :options="ownerOptions" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="收货口">
              <a-select v-model:value="form.dockId" placeholder="选择收货口" allow-clear :options="dockOptions" />
            </a-form-item>
          </a-col>
        </a-row>
        <a-row :gutter="16">
          <a-col :span="12">
            <a-form-item label="供应商">
              <a-input v-model:value="form.supplier" placeholder="请输入供应商" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="备注">
              <a-input v-model:value="form.remark" placeholder="选填" />
            </a-form-item>
          </a-col>
        </a-row>

        <div class="line-header">
          <span class="line-title">入库明细</span>
          <a-button type="dashed" size="small" @click="addLine">
            <template #icon><PlusOutlined /></template>
            添加一行
          </a-button>
        </div>
        <a-table
          row-key="_key"
          size="small"
          :columns="lineColumns"
          :data-source="form.lines"
          :pagination="false"
        >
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

    <!-- 详情抽屉 -->
    <a-drawer class="wms-drawer" v-model:open="detailOpen" title="入库单详情" width="640px">
      <a-descriptions v-if="detail" :column="2" bordered size="small">
        <a-descriptions-item label="入库单号" :span="2">{{ detail.orderNo }}</a-descriptions-item>
        <a-descriptions-item label="供应商">{{ detail.supplier || '-' }}</a-descriptions-item>
        <a-descriptions-item label="货主">{{ detail.ownerName || '-' }}</a-descriptions-item>
        <a-descriptions-item label="收货口">{{ detail.dockName || '-' }}</a-descriptions-item>
        <a-descriptions-item label="状态">
          <a-tag :color="statusColor[detail.status]">{{ statusText[detail.status] }}</a-tag>
        </a-descriptions-item>
        <a-descriptions-item label="总数量">{{ detail.totalQty }}</a-descriptions-item>
        <a-descriptions-item label="已收货">{{ detail.receivedQty ?? 0 }}</a-descriptions-item>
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
    </a-drawer>

    <!-- 上架 -->
    <a-modal
      class="wms-modal"
      v-model:open="putAwayOpen"
      title="上架作业"
      width="820px"
      :confirm-loading="submitting"
      @ok="handlePutAway"
    >
      <a-alert
        style="margin-bottom: 12px"
        type="info"
        show-icon
        message="商品从收货暂存区移入目标库位；可分多次上架，全部上架完成后入库单完成"
      />
      <div style="margin-bottom: 12px">
        <a-button size="small" :loading="recommending" @click="onAiRecommend">
          <template #icon><RobotOutlined /></template>
          AI 推荐库位
        </a-button>
        <span class="tip-text">按「同款商品集中、同分类同库区、靠近拣货动线」的规则为每行回填库位</span>
      </div>
      <a-table row-key="detailId" size="small" :columns="putAwayColumns" :data-source="putAwayLines" :pagination="false">
        <template #bodyCell="{ column, record, index }">
          <template v-if="column.key === 'locationId'">
            <a-select
              v-model:value="putAwayLines[index].locationId"
              placeholder="选择库位"
              show-search
              :filter-option="filterOption"
              style="width: 100%"
              :options="locationOptions"
            />
          </template>
          <template v-else-if="column.key === 'putQty'">
            <a-input-number
              v-model:value="putAwayLines[index].putQty"
              :min="1"
              :max="record.remaining"
              style="width: 100%"
            />
          </template>
        </template>
      </a-table>
    </a-modal>

    <a-modal v-model:open="ocrOpen" title="识别结果（入库单草稿）" width="720px" ok-text="带入新建表单" @ok="onApplyOcrDraft">
      <a-alert style="margin-bottom: 12px" type="warning" show-icon :message="ocrDraft?.notice || '识别结果为草稿，请核对后再建单'" />
      <a-descriptions :column="2" size="small" style="margin-bottom: 12px">
        <a-descriptions-item label="供应商">{{ ocrDraft?.supplier || '未识别' }}</a-descriptions-item>
        <a-descriptions-item label="单据备注">{{ ocrDraft?.remark || '未识别' }}</a-descriptions-item>
      </a-descriptions>
      <a-table row-key="skuCode" size="small" :pagination="false" :data-source="ocrDraft?.items || []" :columns="ocrColumns">
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'matched'">
            <a-tag :color="record.matched ? 'success' : 'error'">{{ record.matched ? '已匹配' : '未匹配商品档案' }}</a-tag>
          </template>
        </template>
      </a-table>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref, onMounted } from 'vue'
import { message } from 'ant-design-vue'
import { PlusOutlined } from '@ant-design/icons-vue'
import type { TablePaginationConfig, UploadChangeParam } from 'ant-design-vue'
import {
  pageInbound,
  getInbound,
  createInbound,
  receiveInbound,
  receiveToStaging,
  putAwayInbound,
  INBOUND_STATUS,
  cancelInbound,
  deleteInbound,
  type InboundOrder,
  type InboundOrderDetail,
  type InboundOrderForm,
  type InboundQuery,
  type InboundLine
} from '@/api/inbound'
import { listEnabledSku, type Sku } from '@/api/sku'
import { listEnabledLocation, type WmsLocation } from '@/api/location'
import { listOwner, listDock, type WmsOwner, type WmsDock } from '@/api/master'
import { openPrintPage } from '@/api/print'
import { parseInboundNote, recommendLocation } from '@/api/ai'
import { RobotOutlined, UploadOutlined } from '@ant-design/icons-vue'

const loading = ref(false)
const submitting = ref(false)
const createOpen = ref(false)
const detailOpen = ref(false)
const tableData = ref<InboundOrder[]>([])
const detail = ref<InboundOrderDetail | null>(null)
const skuOptions = ref<{ value: number; label: string }[]>([])
const locationOptions = ref<{ value: number; label: string }[]>([])
const ownerOptions = ref<{ value: number; label: string }[]>([])
const dockOptions = ref<{ value: number; label: string }[]>([])
const putAwayOpen = ref(false)
const recommending = ref(false)
const ocrLoading = ref(false)
const ocrOpen = ref(false)
const ocrDraft = ref<Awaited<ReturnType<typeof parseInboundNote>> | null>(null)
const putAwayLines = ref<{ detailId: number; skuId?: number; skuName: string; locationCode?: string; remaining: number; locationId?: number; putQty?: number }[]>([])
let putAwayOrderId = 0

const query = reactive<InboundQuery>({ pageNum: 1, pageSize: 10 })
const pagination = ref<TablePaginationConfig>({
  current: 1,
  pageSize: 10,
  total: 0,
  showSizeChanger: true,
  showTotal: (t) => `共 ${t} 条`
})

const statusText: Record<number, string> = {
  [INBOUND_STATUS.PENDING_RECEIVE]: '待收货',
  [INBOUND_STATUS.PUTTING]: '待上架',
  [INBOUND_STATUS.DONE]: '已上架',
  [INBOUND_STATUS.CANCELLED]: '已取消'
}
const statusColor: Record<number, string> = {
  [INBOUND_STATUS.PENDING_RECEIVE]: 'orange',
  [INBOUND_STATUS.PUTTING]: 'blue',
  [INBOUND_STATUS.DONE]: 'green',
  [INBOUND_STATUS.CANCELLED]: 'default'
}

const columns = [
  { title: '入库单号', dataIndex: 'orderNo', key: 'orderNo' },
  { title: '供应商', dataIndex: 'supplier', key: 'supplier' },
  { title: '总数量', dataIndex: 'totalQty', key: 'totalQty', width: 90 },
  { title: '已收货', dataIndex: 'receivedQty', key: 'receivedQty', width: 80 },
  { title: '状态', dataIndex: 'status', key: 'status', width: 100 },
  { title: '业务时间', dataIndex: 'bizTime', key: 'bizTime', width: 180 },
  { title: '创建时间', dataIndex: 'createTime', key: 'createTime', width: 180 },
  { title: '操作', key: 'action', width: 300 }
]

const lineColumns = [
  { title: '商品', key: 'skuId' },
  { title: '目标库位', key: 'locationId' },
  { title: '计划数量', key: 'planQty', width: 110 },
  { title: '操作', key: 'op', width: 70 }
]

const detailColumns = [
  { title: '商品编码', dataIndex: 'skuCode', key: 'skuCode' },
  { title: '商品名称', dataIndex: 'skuName', key: 'skuName' },
  { title: '库位', dataIndex: 'locationCode', key: 'locationCode' },
  { title: '计划', dataIndex: 'planQty', key: 'planQty', width: 70 },
  { title: '已收货', dataIndex: 'receivedQty', key: 'receivedQty', width: 76 },
  { title: '已上架', dataIndex: 'putQty', key: 'putQty', width: 76 }
]

const ocrColumns = [
  { title: '商品编码', dataIndex: 'skuCode', width: 140 },
  { title: '商品名称', dataIndex: 'skuName' },
  { title: '数量', dataIndex: 'qty', width: 90 },
  { title: '商品匹配', key: 'matched', width: 150 }
]
const putAwayColumns = [
  { title: '商品', key: 'skuName' },
  { title: '计划库位', dataIndex: 'locationCode', key: 'locationCode' },
  { title: '剩余待上架', dataIndex: 'remaining', key: 'remaining', width: 100 },
  { title: '实际上架库位', key: 'locationId' },
  { title: '本次上架数量', key: 'putQty', width: 140 }
]

let lineSeq = 0
const form = reactive<InboundOrderForm>({ supplier: '', ownerId: undefined, dockId: undefined, remark: '', lines: [] })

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
    const res = await pageInbound({ ...query })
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
    listDock(1)
  ])
  skuOptions.value = skus.map((s: Sku) => ({ value: s.id!, label: `${s.skuCode} ${s.skuName}` }))
  locationOptions.value = locations
    .filter((l: WmsLocation) => l.locationCode !== 'STAGE-IN')
    .map((l: WmsLocation) => ({ value: l.id!, label: l.locationCode }))
  ownerOptions.value = owners.map((o: WmsOwner) => ({ value: o.id!, label: o.ownerName }))
  dockOptions.value = docks.map((d: WmsDock) => ({ value: d.id!, label: d.dockName }))
  form.supplier = ''
  form.ownerId = owners[0]?.id
  form.dockId = docks[0]?.id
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
    await createInbound({ ...form, warehouseId: 1 })
    message.success('入库单创建成功')
    createOpen.value = false
    loadData()
  } finally {
    submitting.value = false
  }
}

async function openDetail(record: InboundOrder) {
  detail.value = await getInbound(record.id)
  detailOpen.value = true
}

async function onReceive(record: InboundOrder) {
  await receiveInbound(record.id)
  message.success('收货上架完成，库存已更新')
  loadData()
}

async function onReceiveToStaging(record: InboundOrder) {
  await receiveToStaging(record.id)
  message.success('已收货，商品进入收货暂存区，请继续上架')
  loadData()
}

async function openPutAway(record: InboundOrder) {
  const locations = await listEnabledLocation()
  locationOptions.value = locations
    .filter((l: WmsLocation) => l.locationCode !== 'STAGE-IN')
    .map((l: WmsLocation) => ({ value: l.id!, label: l.locationCode }))
  const d = await getInbound(record.id)
  putAwayOrderId = record.id
  putAwayLines.value = d.details.map((l) => ({
    detailId: l.detailId,
    skuId: l.skuId,
    skuName: l.skuName,
    locationCode: l.locationCode,
    remaining: l.planQty - (l.putQty || 0),
    locationId: l.locationId,
    putQty: l.planQty - (l.putQty || 0)
  }))
  putAwayOpen.value = true
}

/** AI 推荐上架库位：为每一行回填最优库位，仍需人工核对后确认上架 */
async function onAiRecommend() {
  recommending.value = true
  try {
    let filled = 0
    for (const line of putAwayLines.value) {
      if (!line.skuId) continue
      const res = await recommendLocation(line.skuId, line.putQty)
      const opt = locationOptions.value.find((o) => o.label === res.bestLocationCode)
      if (opt) {
        line.locationId = opt.value
        filled++
      }
    }
    if (filled) {
      message.success(`已为 ${filled} 行推荐库位，请核对后再确认上架`)
    } else {
      message.warning('没有可推荐的库位，请手动选择')
    }
  } finally {
    recommending.value = false
  }
}

function onOcrChange(info: UploadChangeParam) {
  onOcrFile(info.file as unknown as File)
}

/** 识别入库单图片：只生成草稿，确认后才带入新建表单 */
async function onOcrFile(file: File) {
  ocrLoading.value = true
  try {
    ocrDraft.value = await parseInboundNote(file)
    ocrOpen.value = true
  } finally {
    ocrLoading.value = false
  }
}

/** 把识别草稿带入新建表单，并用 AI 为每行预填推荐库位 */
async function onApplyOcrDraft() {
  const items = ocrDraft.value?.items || []
  if (!items.length || items.some((i) => !i.skuId || !i.qty)) {
    message.warning('存在未匹配到商品档案或数量为 0 的行，请先在商品主档中建档后重试')
    return
  }
  await openCreate()
  form.supplier = ocrDraft.value?.supplier || ''
  form.remark = ocrDraft.value?.remark || ''
  form.lines = []
  for (const item of items) {
    const line = { skuId: item.skuId!, locationId: undefined as number | undefined, planQty: item.qty }
    try {
      const res = await recommendLocation(item.skuId!, item.qty)
      line.locationId = locationOptions.value.find((o) => o.label === res.bestLocationCode)?.value
    } catch {
      // 推荐失败时留空，由用户手动选择库位
    }
    form.lines.push(line)
  }
  ocrOpen.value = false
  message.success('已带入新建入库单表单，请核对商品、数量与库位后保存')
}

async function handlePutAway() {
  const invalid = putAwayLines.value.some((l) => !l.locationId || !l.putQty || l.putQty < 1)
  if (invalid) {
    message.warning('请为每行选择上架库位并填写数量')
    return
  }
  submitting.value = true
  try {
    await putAwayInbound(
      putAwayOrderId,
      putAwayLines.value.map((l) => ({ detailId: l.detailId, locationId: l.locationId, putQty: l.putQty! }))
    )
    message.success('上架完成，库存已从暂存区移入目标库位')
    putAwayOpen.value = false
    loadData()
  } finally {
    submitting.value = false
  }
}

function onPrint(record: InboundOrder) {
  openPrintPage('inbound', record.id)
}

async function onCancel(record: InboundOrder) {
  await cancelInbound(record.id)
  message.success('入库单已取消')
  loadData()
}

async function onDelete(record: InboundOrder) {
  await deleteInbound(record.id)
  message.success('删除成功')
  loadData()
}

onMounted(() => loadData())
</script>

<style scoped>
.tip-text {
  margin-left: 10px;
  color: #94a3b8;
  font-size: 12px;
}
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
