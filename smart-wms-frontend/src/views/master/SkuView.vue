<template>
  <div class="page-container">
    <!-- 页头 -->
    <div class="page-header">
      <div class="ph-titles">
        <h1>商品主档</h1>
        <p>维护商品档案与安全库存阈值，库存低于阈值时在工作台与库存页自动预警</p>
      </div>
      <div class="ph-actions">
        <a-button type="primary" @click="openAdd">
          <template #icon><PlusOutlined /></template>
          新增商品
        </a-button>
      </div>
    </div>

    <a-card class="wms-card filter-card" :bordered="false">
      <a-form layout="inline" :model="query">
        <a-form-item label="商品编码">
          <a-input v-model:value="query.skuCode" placeholder="请输入编码" allow-clear @pressEnter="loadData(1)" />
        </a-form-item>
        <a-form-item label="商品名称">
          <a-input v-model:value="query.skuName" placeholder="请输入名称" allow-clear @pressEnter="loadData(1)" />
        </a-form-item>
        <a-form-item label="状态">
          <a-select v-model:value="query.status" placeholder="全部" allow-clear style="width: 110px">
            <a-select-option :value="1">启用</a-select-option>
            <a-select-option :value="0">停用</a-select-option>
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
            <a-switch
              :checked="record.status === 1"
              checked-children="启用"
              un-checked-children="停用"
              @change="(checked: boolean) => onStatusChange(record, checked)"
            />
          </template>
          <template v-else-if="column.key === 'action'">
            <a-space>
              <a @click="openEdit(record)">编辑</a>
              <a-popconfirm title="确认删除该商品？" @confirm="onDelete(record)">
                <a style="color: #ff4d4f">删除</a>
              </a-popconfirm>
            </a-space>
          </template>
        </template>
      </a-table>
    </a-card>

    <a-modal
      class="wms-modal"
      v-model:open="modalOpen"
      :title="form.id ? '编辑商品' : '新增商品'"
      :confirm-loading="submitting"
      width="560px"
      @ok="handleSubmit"
    >
      <a-form layout="vertical" :model="form">
        <div class="form-section first">基本信息</div>
        <a-form-item label="商品编码" required>
          <a-input v-model:value="form.skuCode" placeholder="如 SKU1001" />
        </a-form-item>
        <a-form-item label="商品名称" required>
          <a-input v-model:value="form.skuName" placeholder="请输入商品名称" />
        </a-form-item>
        <a-row :gutter="16">
          <a-col :span="12">
            <a-form-item label="分类">
              <a-input v-model:value="form.category" placeholder="如 办公用品" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="计量单位">
              <a-input v-model:value="form.unit" placeholder="如 箱/件" />
            </a-form-item>
          </a-col>
        </a-row>
        <a-row :gutter="16">
          <a-col :span="12">
            <a-form-item label="规格型号">
              <a-input v-model:value="form.spec" placeholder="如 A4/500张" />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="条码">
              <a-input v-model:value="form.barcode" placeholder="请输入条码" />
            </a-form-item>
          </a-col>
        </a-row>
        <div class="form-section">库存预警</div>
        <a-form-item label="安全库存阈值" extra="库存低于或等于该值时在库存页和工作台触发预警，0 表示不预警">
          <a-input-number v-model:value="form.safetyStock" :min="0" :precision="0" style="width: 100%" placeholder="如 20" />
        </a-form-item>
        <a-form-item label="备注">
          <a-textarea v-model:value="form.remark" :rows="2" />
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
  pageSku,
  addSku,
  updateSku,
  changeSkuStatus,
  deleteSku,
  type Sku,
  type SkuQuery
} from '@/api/sku'

const loading = ref(false)
const submitting = ref(false)
const modalOpen = ref(false)
const tableData = ref<Sku[]>([])

const query = reactive<SkuQuery>({ pageNum: 1, pageSize: 10 })
const pagination = ref<TablePaginationConfig>({ current: 1, pageSize: 10, total: 0, showSizeChanger: true, showTotal: (t) => `共 ${t} 条` })

const columns = [
  { title: '商品编码', dataIndex: 'skuCode', key: 'skuCode' },
  { title: '商品名称', dataIndex: 'skuName', key: 'skuName' },
  { title: '分类', dataIndex: 'category', key: 'category' },
  { title: '规格', dataIndex: 'spec', key: 'spec' },
  { title: '单位', dataIndex: 'unit', key: 'unit', width: 80 },
  { title: '条码', dataIndex: 'barcode', key: 'barcode' },
  { title: '安全库存', dataIndex: 'safetyStock', key: 'safetyStock', width: 90, customRender: ({ text }: { text?: number }) => (text ?? 0) },
  { title: '状态', dataIndex: 'status', key: 'status', width: 100 },
  { title: '操作', key: 'action', width: 130 }
]

const emptyForm = (): Sku => ({
  skuCode: '',
  skuName: '',
  category: '',
  spec: '',
  unit: '',
  barcode: '',
  safetyStock: 0,
  status: 1,
  remark: ''
})
const form = reactive<Sku>(emptyForm())

async function loadData(pageNum?: number) {
  if (pageNum) query.pageNum = pageNum
  loading.value = true
  try {
    const res = await pageSku({ ...query })
    tableData.value = res.records
    pagination.value = { ...pagination.value, current: res.current, pageSize: res.size, total: res.total }
  } finally {
    loading.value = false
  }
}

function resetQuery() {
  query.skuCode = ''
  query.skuName = ''
  query.status = undefined
  loadData(1)
}

function onTableChange(pag: TablePaginationConfig) {
  query.pageNum = pag.current || 1
  query.pageSize = pag.pageSize || 10
  loadData()
}

function openAdd() {
  Object.assign(form, emptyForm())
  modalOpen.value = true
}

function openEdit(record: Sku) {
  Object.assign(form, JSON.parse(JSON.stringify(record)))
  modalOpen.value = true
}

async function handleSubmit() {
  if (!form.skuCode || !form.skuName) {
    message.warning('请填写商品编码和名称')
    return
  }
  submitting.value = true
  try {
    if (form.id) {
      await updateSku(form)
      message.success('修改成功')
    } else {
      await addSku(form)
      message.success('新增成功')
    }
    modalOpen.value = false
    loadData()
  } finally {
    submitting.value = false
  }
}

async function onStatusChange(record: Sku, checked: boolean) {
  await changeSkuStatus(record.id!, checked ? 1 : 0)
  message.success('状态已更新')
  loadData()
}

async function onDelete(record: Sku) {
  await deleteSku(record.id!)
  message.success('删除成功')
  loadData()
}

onMounted(() => loadData())
</script>
