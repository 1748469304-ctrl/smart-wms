<template>
  <div class="page-container">
    <!-- 页头 -->
    <div class="page-header">
      <div class="ph-titles">
        <h1>盘点管理</h1>
        <p>盘点账面与实盘差异，审核通过后自动调整库存并写入流水</p>
      </div>
      <div class="ph-actions">
        <a-button type="primary" @click="openCreate">
          <template #icon><PlusOutlined /></template>
          新建盘点单
        </a-button>
      </div>
    </div>

    <!-- 查询区 -->
    <a-card class="wms-card filter-card" :bordered="false">
      <a-form layout="inline" :model="query">
        <a-form-item label="盘点单号">
          <a-input v-model:value="query.stocktakeNo" placeholder="如 PD2026..." allow-clear @pressEnter="loadData(1)" />
        </a-form-item>
        <a-form-item label="状态">
          <a-select v-model:value="query.status" placeholder="全部" allow-clear style="width: 140px">
            <a-select-option :value="0">待盘点</a-select-option>
            <a-select-option :value="1">已盘点待审核</a-select-option>
            <a-select-option :value="2">已审核</a-select-option>
            <a-select-option :value="3">已取消</a-select-option>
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

    <!-- 盘点单列表 -->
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
            <a-tag :color="STOCKTAKE_STATUS[record.status]?.color || 'default'">
              {{ STOCKTAKE_STATUS[record.status]?.text || record.status }}
            </a-tag>
          </template>
          <template v-else-if="column.key === 'totalDiffQty'">
            <span v-if="record.totalDiffQty === 0">—</span>
            <span v-else :style="{ color: record.totalDiffQty > 0 ? '#52c41a' : '#ff4d4f', fontWeight: 600 }">
              {{ record.totalDiffQty > 0 ? '盘盈 +' : '盘亏 ' }}{{ Math.abs(record.totalDiffQty) }}
            </span>
          </template>
          <template v-else-if="column.key === 'action'">
            <a-space>
              <a @click="openDetail(record.id)">查看</a>
              <template v-if="record.status === 0">
                <a @click="openDetail(record.id, true)">录入实盘</a>
                <a-popconfirm title="确认提交审核？提交后不能再修改实盘数" @confirm="onSubmit(record)">
                  <a>提交审核</a>
                </a-popconfirm>
                <a-popconfirm title="确认取消该盘点单？" @confirm="onCancel(record)">
                  <a style="color: #ff4d4f">取消</a>
                </a-popconfirm>
              </template>
              <template v-else-if="record.status === 1">
                <a-popconfirm v-if="isAdmin" title="审核将按当前库存重算差异并自动调整库存、写入流水，确认？" @confirm="onAudit(record)">
                  <a style="color: #52c41a">审核通过</a>
                </a-popconfirm>
                <a-popconfirm title="确认取消该盘点单？" @confirm="onCancel(record)">
                  <a style="color: #ff4d4f">取消</a>
                </a-popconfirm>
              </template>
            </a-space>
          </template>
        </template>
      </a-table>
    </a-card>

    <!-- 新建盘点单：选择库存行 -->
    <a-modal
      class="wms-modal"
      v-model:open="createOpen"
      title="新建盘点单"
      :confirm-loading="createSubmitting"
      width="760px"
      @ok="onCreateConfirm"
    >
      <div class="form-section first">选择盘点范围</div>
      <a-form layout="inline" style="margin-bottom: 12px">
        <a-form-item label="商品">
          <a-input v-model:value="invKeyword" placeholder="编码或名称" allow-clear style="width: 220px" @pressEnter="loadInvForSelect(1)" />
        </a-form-item>
        <a-form-item>
          <a-button type="primary" @click="loadInvForSelect(1)">查询</a-button>
        </a-form-item>
      </a-form>
      <a-table
        class="wms-table"
        row-key="id"
        size="small"
        :columns="invColumns"
        :data-source="invData"
        :loading="invLoading"
        :row-selection="{ selectedRowKeys, onChange: onInvSelect }"
        :pagination="invPagination"
        :scroll="{ y: 320 }"
        @change="onInvTableChange"
      />
      <div style="margin-top: 8px">
        <a-tag v-if="selectedRowKeys.length > 0" color="blue">已选 {{ selectedRowKeys.length }} 项</a-tag>
        <a-input v-model:value="createRemark" placeholder="备注（可选）" style="margin-top: 8px" />
      </div>
    </a-modal>

    <!-- 盘点详情 / 录入实盘 -->
    <a-drawer
      class="wms-drawer"
      v-model:open="detailOpen"
      :title="detailTitle"
      width="860px"
    >
      <template v-if="detail">
        <a-descriptions :column="3" size="small" style="margin-bottom: 16px">
          <a-descriptions-item label="盘点单号">{{ detail.stocktakeNo }}</a-descriptions-item>
          <a-descriptions-item label="状态">
            <a-tag :color="STOCKTAKE_STATUS[detail.status]?.color || 'default'">
              {{ STOCKTAKE_STATUS[detail.status]?.text || detail.status }}
            </a-tag>
          </a-descriptions-item>
          <a-descriptions-item label="差异合计">
            <span v-if="detail.totalDiffQty === 0">—</span>
            <span v-else :style="{ color: detail.totalDiffQty > 0 ? '#52c41a' : '#ff4d4f', fontWeight: 600 }">
              {{ detail.totalDiffQty > 0 ? '盘盈 +' : '盘亏 ' }}{{ Math.abs(detail.totalDiffQty) }}
            </span>
          </a-descriptions-item>
          <a-descriptions-item label="创建时间">{{ detail.createTime }}</a-descriptions-item>
          <a-descriptions-item label="创建人">{{ detail.createBy || '—' }}</a-descriptions-item>
          <a-descriptions-item label="备注">{{ detail.remark || '—' }}</a-descriptions-item>
          <a-descriptions-item v-if="detail.auditTime" label="审核时间">{{ detail.auditTime }}</a-descriptions-item>
          <a-descriptions-item v-if="detail.auditBy" label="审核人">{{ detail.auditBy }}</a-descriptions-item>
        </a-descriptions>

        <a-table
          class="wms-table"
          row-key="detailId"
          size="small"
          :columns="detailColumns"
          :data-source="detail.details || []"
          :pagination="false"
          :scroll="{ x: 'max-content' }"
        >
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'countQty'">
              <a-input-number
                v-if="detail.status === 0 && editMode"
                :value="countInputs[record.detailId] ?? record.countQty ?? 0"
                :min="0"
                :precision="0"
                style="width: 120px"
                @change="(v: number | null) => onCountChange(record, v)"
              />
              <span v-else>{{ record.countQty ?? '—' }}</span>
            </template>
            <template v-else-if="column.key === 'diffQty'">
              <span v-if="record.diffQty === 0">—</span>
              <span v-else :style="{ color: record.diffQty > 0 ? '#52c41a' : '#ff4d4f', fontWeight: 600 }">
                {{ record.diffQty > 0 ? '+' : '' }}{{ record.diffQty }}
              </span>
            </template>
          </template>
        </a-table>

        <div style="margin-top: 20px; text-align: right">
          <template v-if="detail.status === 0">
            <a-button type="primary" :loading="saving" style="margin-right: 8px" @click="editMode ? onSaveCount() : (editMode = true)">
              {{ editMode ? '保存实盘数' : '录入实盘' }}
            </a-button>
            <a-popconfirm title="确认提交审核？提交后不能再修改实盘数" @confirm="onSubmit(detail)">
              <a-button>提交审核</a-button>
            </a-popconfirm>
          </template>
          <template v-else-if="detail.status === 1 && isAdmin">
            <a-popconfirm title="审核将按当前库存重算差异并自动调整库存、写入流水，确认？" @confirm="onAudit(detail)">
              <a-button type="primary">审核通过</a-button>
            </a-popconfirm>
          </template>
        </div>
      </template>
    </a-drawer>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref, computed, onMounted } from 'vue'
import { message } from 'ant-design-vue'
import { PlusOutlined } from '@ant-design/icons-vue'
import type { TablePaginationConfig } from 'ant-design-vue'
import {
  pageStocktake,
  getStocktake,
  createStocktake,
  recordStocktakeCount,
  submitStocktake,
  auditStocktake,
  cancelStocktake,
  STOCKTAKE_STATUS,
  type Stocktake,
  type StocktakeDetailLine
} from '@/api/stocktake'
import { pageInventory, type InventoryItem } from '@/api/inventory'
import { useUserStore } from '@/store/user'

const userStore = useUserStore()
const isAdmin = computed(() => userStore.userInfo?.role === 'ADMIN')

// ---------- 列表 ----------
const loading = ref(false)
const tableData = ref<Stocktake[]>([])
const query = reactive<{ pageNum: number; pageSize: number; stocktakeNo?: string; status?: number }>({
  pageNum: 1,
  pageSize: 10
})
const pagination = ref<TablePaginationConfig>({
  current: 1,
  pageSize: 10,
  total: 0,
  showSizeChanger: true,
  showTotal: (t) => `共 ${t} 条`
})
const columns = [
  { title: '盘点单号', dataIndex: 'stocktakeNo', key: 'stocktakeNo' },
  { title: '状态', dataIndex: 'status', key: 'status', width: 130 },
  { title: '差异合计', dataIndex: 'totalDiffQty', key: 'totalDiffQty', width: 120 },
  { title: '创建时间', dataIndex: 'createTime', key: 'createTime', width: 170 },
  { title: '审核时间', dataIndex: 'auditTime', key: 'auditTime', width: 170 },
  { title: '操作', key: 'action', width: 220 }
]

async function loadData(pageNum?: number) {
  if (pageNum) query.pageNum = pageNum
  loading.value = true
  try {
    const res = await pageStocktake({ ...query })
    tableData.value = res.records
    pagination.value = { ...pagination.value, current: res.current, pageSize: res.size, total: res.total }
  } finally {
    loading.value = false
  }
}

function resetQuery() {
  query.stocktakeNo = ''
  query.status = undefined
  loadData(1)
}

function onTableChange(pag: TablePaginationConfig) {
  query.pageNum = pag.current || 1
  query.pageSize = pag.pageSize || 10
  loadData()
}

// ---------- 新建盘点单 ----------
const createOpen = ref(false)
const createSubmitting = ref(false)
const createRemark = ref('')
const invKeyword = ref('')
const invLoading = ref(false)
const invData = ref<InventoryItem[]>([])
const selectedRowKeys = ref<number[]>([])
const selectedRows = ref<InventoryItem[]>([])
const invQuery = reactive({ pageNum: 1, pageSize: 100 })
const invPagination = ref<TablePaginationConfig>({ current: 1, pageSize: 100, total: 0, showTotal: (t) => `共 ${t} 条` })
const invColumns = [
  { title: '商品编码', dataIndex: 'skuCode', key: 'skuCode' },
  { title: '商品名称', dataIndex: 'skuName', key: 'skuName' },
  { title: '库位', dataIndex: 'locationCode', key: 'locationCode' },
  { title: '当前库存', dataIndex: 'quantity', key: 'quantity', width: 90 },
  { title: '单位', dataIndex: 'unit', key: 'unit', width: 70 }
]

async function loadInvForSelect(pageNum?: number) {
  if (pageNum) invQuery.pageNum = pageNum
  invLoading.value = true
  try {
    const res = await pageInventory({ ...invQuery, skuKeyword: invKeyword.value || undefined })
    invData.value = res.records
    invPagination.value = { ...invPagination.value, current: res.current, pageSize: res.size, total: res.total }
    // 保留已选中的行（翻页后不丢失）
    selectedRows.value = selectedRows.value.filter((r) => res.records.some((nr) => nr.id === r.id))
  } finally {
    invLoading.value = false
  }
}

function onInvTableChange(pag: TablePaginationConfig) {
  invQuery.pageNum = pag.current || 1
  loadInvForSelect()
}

function onInvSelect(keys: (string | number)[], rows: InventoryItem[]) {
  selectedRowKeys.value = keys.map(Number)
  selectedRows.value = rows
}

function openCreate() {
  createRemark.value = ''
  invKeyword.value = ''
  selectedRowKeys.value = []
  selectedRows.value = []
  invQuery.pageNum = 1
  loadInvForSelect(1)
  createOpen.value = true
}

async function onCreateConfirm() {
  if (selectedRows.value.length === 0) {
    message.warning('请至少选择一条库存记录')
    return
  }
  createSubmitting.value = true
  try {
    const lines = selectedRows.value.map((r) => ({ skuId: r.skuId, locationId: r.locationId }))
    const id = await createStocktake({ remark: createRemark.value || undefined, lines })
    message.success('盘点单创建成功')
    createOpen.value = false
    loadData(1)
    // 创建后直接进入录入实盘
    openDetail(id, true)
  } finally {
    createSubmitting.value = false
  }
}

// ---------- 详情 / 录入实盘 ----------
const detailOpen = ref(false)
const detail = ref<Stocktake | null>(null)
const editMode = ref(false)
const saving = ref(false)
const countInputs = reactive<Record<number, number>>({})

const detailTitle = computed(() => {
  if (!detail.value) return '盘点单详情'
  return editMode.value && detail.value.status === 0 ? `录入实盘 · ${detail.value.stocktakeNo}` : `盘点单详情 · ${detail.value.stocktakeNo}`
})

const detailColumns = [
  { title: '商品编码', dataIndex: 'skuCode', key: 'skuCode' },
  { title: '商品名称', dataIndex: 'skuName', key: 'skuName' },
  { title: '库位', dataIndex: 'locationCode', key: 'locationCode' },
  { title: '账面数量', dataIndex: 'bookQty', key: 'bookQty', width: 90 },
  { title: '实盘数量', dataIndex: 'countQty', key: 'countQty', width: 140 },
  { title: '差异', dataIndex: 'diffQty', key: 'diffQty', width: 90 }
]

async function openDetail(id: number, editable = false) {
  detail.value = await getStocktake(id)
  editMode.value = editable && detail.value.status === 0
  // 预填实盘数（未录过的默认账面数，方便快速全选录入）
  for (const line of detail.value.details || []) {
    countInputs[line.detailId] = line.countQty ?? line.bookQty
  }
  detailOpen.value = true
}

function onCountChange(record: StocktakeDetailLine, v: number | null) {
  countInputs[record.detailId] = v ?? 0
  // 同步实时差异展示
  const d = detail.value?.details?.find((x) => x.detailId === record.detailId)
  if (d) d.diffQty = (v ?? 0) - d.bookQty
}

async function onSaveCount() {
  if (!detail.value) return
  const lines = (detail.value.details || []).map((d) => ({
    detailId: d.detailId,
    countQty: countInputs[d.detailId] ?? 0
  }))
  saving.value = true
  try {
    await recordStocktakeCount(detail.value.id, { lines })
    message.success('实盘数已保存')
    detailOpen.value = false
    loadData()
  } finally {
    saving.value = false
  }
}

async function onSubmit(record: Stocktake) {
  await submitStocktake(record.id)
  message.success('已提交审核')
  detailOpen.value = false
  loadData()
}

async function onAudit(record: Stocktake) {
  await auditStocktake(record.id)
  message.success('审核通过，已按当前库存重算差异并调整库存、写入流水')
  detailOpen.value = false
  loadData()
}

async function onCancel(record: Stocktake) {
  await cancelStocktake(record.id)
  message.success('已取消')
  detailOpen.value = false
  loadData()
}

onMounted(() => loadData())
</script>
