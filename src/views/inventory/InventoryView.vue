<template>
  <div class="page-container">
    <!-- 页头 -->
    <div class="page-header">
      <div class="ph-titles">
        <h1>库存管理</h1>
        <p>实时库存查询与库存变动流水追踪，支持低库存筛选</p>
      </div>
    </div>

    <a-card class="wms-card" :bordered="false">
      <a-tabs v-model:activeKey="activeTab" class="wms-tabs" @change="onTabChange">
        <!-- 实时库存 -->
        <a-tab-pane key="inventory" tab="实时库存">
          <a-form layout="inline" :model="invQuery" style="margin-bottom: 16px">
            <a-form-item label="商品">
              <a-input v-model:value="invQuery.skuKeyword" placeholder="编码或名称" allow-clear @pressEnter="loadInventory(1)" />
            </a-form-item>
            <a-form-item label="库位">
              <a-input v-model:value="invQuery.locationCode" placeholder="库位编码" allow-clear @pressEnter="loadInventory(1)" />
            </a-form-item>
            <a-form-item>
              <a-checkbox v-model:checked="invQuery.lowStockOnly" @change="loadInventory(1)">仅看低库存</a-checkbox>
            </a-form-item>
            <a-form-item>
              <a-space>
                <a-button type="primary" @click="loadInventory(1)">查询</a-button>
                <a-button @click="resetInventory">重置</a-button>
              </a-space>
            </a-form-item>
          </a-form>
          <a-table
            class="wms-table"
            row-key="id"
            size="middle"
            :columns="invColumns"
            :data-source="invData"
            :loading="invLoading"
            :pagination="invPagination"
            :scroll="{ x: 'max-content' }"
            @change="onInvTableChange"
          >
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'quantity'">
                <a-space :size="6">
                  <a-tag :color="record.quantity > 0 ? 'blue' : 'red'">{{ record.quantity }} {{ record.unit || '' }}</a-tag>
                  <a-tag v-if="record.lowStock" color="red">低库存</a-tag>
                  <a-tag v-else-if="record.safetyStock && record.safetyStock > 0" color="green">安全</a-tag>
                </a-space>
              </template>
              <template v-else-if="column.key === 'safetyStock'">
                {{ record.safetyStock ?? 0 }}
              </template>
              <template v-else-if="column.key === 'locationCode'">
                {{ record.locationCode || '-' }}
              </template>
              <template v-else-if="column.key === 'version'">
                {{ record.version ?? '-' }}
              </template>
            </template>
          </a-table>
        </a-tab-pane>

        <!-- 库存流水 -->
        <a-tab-pane key="record" tab="库存流水">
          <a-form layout="inline" :model="recQuery" style="margin-bottom: 16px">
            <a-form-item label="类型">
              <a-select v-model:value="recQuery.bizType" placeholder="全部" allow-clear style="width: 120px" @change="loadRecords(1)">
                <a-select-option value="IN">入库</a-select-option>
                <a-select-option value="OUT">出库</a-select-option>
                <a-select-option value="PD">盘点</a-select-option>
              </a-select>
            </a-form-item>
            <a-form-item label="商品">
              <a-input v-model:value="recQuery.skuKeyword" placeholder="编码或名称" allow-clear @pressEnter="loadRecords(1)" />
            </a-form-item>
            <a-form-item label="单号">
              <a-input v-model:value="recQuery.orderNo" placeholder="来源单号" allow-clear @pressEnter="loadRecords(1)" />
            </a-form-item>
            <a-form-item>
              <a-space>
                <a-button type="primary" @click="loadRecords(1)">查询</a-button>
                <a-button @click="resetRecords">重置</a-button>
              </a-space>
            </a-form-item>
          </a-form>
          <a-table
            class="wms-table"
            row-key="id"
            size="middle"
            :columns="recColumns"
            :data-source="recData"
            :loading="recLoading"
            :pagination="recPagination"
            :scroll="{ x: 'max-content' }"
            @change="onRecTableChange"
          >
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'bizType'">
                <a-tag :color="record.bizType === 'IN' ? 'green' : record.bizType === 'OUT' ? 'orange' : 'purple'">
                  {{ record.bizType === 'IN' ? '入库' : record.bizType === 'OUT' ? '出库' : '盘点' }}
                </a-tag>
              </template>
              <template v-else-if="column.key === 'changeQty'">
                <span :style="{ color: record.changeQty >= 0 ? '#52c41a' : '#ff4d4f', fontWeight: 600 }">
                  {{ record.changeQty >= 0 ? '+' : '' }}{{ record.changeQty }}
                </span>
              </template>
            </template>
          </a-table>
        </a-tab-pane>
      </a-tabs>
    </a-card>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref, onMounted } from 'vue'
import type { TablePaginationConfig } from 'ant-design-vue'
import {
  pageInventory,
  pageStockRecords,
  type InventoryItem,
  type StockRecordItem
} from '@/api/inventory'

const activeTab = ref('inventory')

// ---------- 实时库存 ----------
const invLoading = ref(false)
const invData = ref<InventoryItem[]>([])
const invQuery = reactive({ pageNum: 1, pageSize: 10, skuKeyword: '', locationCode: '', lowStockOnly: false })
const invPagination = ref<TablePaginationConfig>({
  current: 1,
  pageSize: 10,
  total: 0,
  showSizeChanger: true,
  showTotal: (t) => `共 ${t} 条`
})
const invColumns = [
  { title: '商品编码', dataIndex: 'skuCode', key: 'skuCode' },
  { title: '商品名称', dataIndex: 'skuName', key: 'skuName' },
  { title: '库位', dataIndex: 'locationCode', key: 'locationCode' },
  { title: '当前库存', dataIndex: 'quantity', key: 'quantity', width: 160 },
  { title: '安全库存', dataIndex: 'safetyStock', key: 'safetyStock', width: 90 },
  { title: '乐观锁版本', dataIndex: 'version', key: 'version', width: 110 },
  { title: '更新时间', dataIndex: 'updateTime', key: 'updateTime', width: 180 }
]

async function loadInventory(pageNum?: number) {
  if (pageNum) invQuery.pageNum = pageNum
  invLoading.value = true
  try {
    const res = await pageInventory({ ...invQuery })
    invData.value = res.records
    invPagination.value = { ...invPagination.value, current: res.current, pageSize: res.size, total: res.total }
  } finally {
    invLoading.value = false
  }
}

function resetInventory() {
  invQuery.skuKeyword = ''
  invQuery.locationCode = ''
  invQuery.lowStockOnly = false
  loadInventory(1)
}

function onInvTableChange(pag: TablePaginationConfig) {
  invQuery.pageNum = pag.current || 1
  invQuery.pageSize = pag.pageSize || 10
  loadInventory()
}

// ---------- 库存流水 ----------
const recLoading = ref(false)
const recData = ref<StockRecordItem[]>([])
const recQuery = reactive<{ pageNum: number; pageSize: number; bizType: string | undefined; skuKeyword: string; orderNo: string }>(
  { pageNum: 1, pageSize: 10, bizType: undefined, skuKeyword: '', orderNo: '' }
)
const recPagination = ref<TablePaginationConfig>({
  current: 1,
  pageSize: 10,
  total: 0,
  showSizeChanger: true,
  showTotal: (t) => `共 ${t} 条`
})
const recColumns = [
  { title: '时间', dataIndex: 'createTime', key: 'createTime', width: 180 },
  { title: '类型', dataIndex: 'bizType', key: 'bizType', width: 90 },
  { title: '来源单号', dataIndex: 'orderNo', key: 'orderNo' },
  { title: '商品编码', dataIndex: 'skuCode', key: 'skuCode', width: 110 },
  { title: '商品', dataIndex: 'skuName', key: 'skuName' },
  { title: '库位', dataIndex: 'locationCode', key: 'locationCode', width: 110 },
  { title: '变动', dataIndex: 'changeQty', key: 'changeQty', width: 90 },
  { title: '变动后余额', dataIndex: 'balanceQty', key: 'balanceQty', width: 110 },
  { title: '操作人', dataIndex: 'operator', key: 'operator', width: 90 }
]

async function loadRecords(pageNum?: number) {
  if (pageNum) recQuery.pageNum = pageNum
  recLoading.value = true
  try {
    const res = await pageStockRecords({ ...recQuery })
    recData.value = res.records
    recPagination.value = { ...recPagination.value, current: res.current, pageSize: res.size, total: res.total }
  } finally {
    recLoading.value = false
  }
}

function resetRecords() {
  recQuery.bizType = undefined
  recQuery.skuKeyword = ''
  recQuery.orderNo = ''
  loadRecords(1)
}

function onRecTableChange(pag: TablePaginationConfig) {
  recQuery.pageNum = pag.current || 1
  recQuery.pageSize = pag.pageSize || 10
  loadRecords()
}

function onTabChange(key: string) {
  if (key === 'record' && recData.value.length === 0) {
    loadRecords(1)
  }
  // 切回实时库存时刷新，避免期间发生出入库/盘点后仍显示旧数据
  if (key === 'inventory') {
    loadInventory()
  }
}

onMounted(() => loadInventory())
</script>
