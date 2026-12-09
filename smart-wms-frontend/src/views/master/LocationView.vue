<template>
  <div class="page-container">
    <!-- 页头 -->
    <div class="page-header">
      <div class="ph-titles">
        <h1>库位主档</h1>
        <p>维护仓库库位与容量信息，出入库作业按库位定位存放</p>
      </div>
      <div class="ph-actions">
        <a-button type="primary" @click="openAdd">
          <template #icon><PlusOutlined /></template>
          新增库位
        </a-button>
      </div>
    </div>

    <a-card class="wms-card filter-card" :bordered="false">
      <a-form layout="inline" :model="query">
        <a-form-item label="库位编码">
          <a-input v-model:value="query.locationCode" placeholder="请输入编码" allow-clear @pressEnter="loadData(1)" />
        </a-form-item>
        <a-form-item label="库区">
          <a-input v-model:value="query.zone" placeholder="请输入库区" allow-clear @pressEnter="loadData(1)" />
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
              <a-popconfirm title="确认删除该库位？" @confirm="onDelete(record)">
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
      :title="form.id ? '编辑库位' : '新增库位'"
      :confirm-loading="submitting"
      width="520px"
      @ok="handleSubmit"
    >
      <a-form layout="vertical" :model="form">
        <div class="form-section first">库位信息</div>
        <a-form-item label="库位编码" required>
          <a-input v-model:value="form.locationCode" placeholder="如 A-01-02" />
        </a-form-item>
        <a-row :gutter="16">
          <a-col :span="12">
            <a-form-item label="库区">
              <a-input v-model:value="form.zone" placeholder="如 A区" />
            </a-form-item>
          </a-col>
          <a-col :span="6">
            <a-form-item label="排">
              <a-input v-model:value="form.rowNo" placeholder="01" />
            </a-form-item>
          </a-col>
          <a-col :span="6">
            <a-form-item label="架/层">
              <a-input v-model:value="form.shelfNo" placeholder="02" />
            </a-form-item>
          </a-col>
        </a-row>
        <div class="form-section">容量与备注</div>
        <a-form-item label="容量(件)">
          <a-input-number v-model:value="form.capacity" :min="0" style="width: 100%" placeholder="0 表示不限制" />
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
  pageLocation,
  addLocation,
  updateLocation,
  changeLocationStatus,
  deleteLocation,
  type WmsLocation,
  type LocationQuery
} from '@/api/location'

const loading = ref(false)
const submitting = ref(false)
const modalOpen = ref(false)
const tableData = ref<WmsLocation[]>([])

const query = reactive<LocationQuery>({ pageNum: 1, pageSize: 10 })
const pagination = ref<TablePaginationConfig>({
  current: 1,
  pageSize: 10,
  total: 0,
  showSizeChanger: true,
  showTotal: (t) => `共 ${t} 条`
})

const columns = [
  { title: '库位编码', dataIndex: 'locationCode', key: 'locationCode' },
  { title: '库区', dataIndex: 'zone', key: 'zone' },
  { title: '排', dataIndex: 'rowNo', key: 'rowNo', width: 80 },
  { title: '架/层', dataIndex: 'shelfNo', key: 'shelfNo', width: 80 },
  { title: '容量(件)', dataIndex: 'capacity', key: 'capacity', width: 100 },
  { title: '状态', dataIndex: 'status', key: 'status', width: 100 },
  { title: '操作', key: 'action', width: 130 }
]

const emptyForm = (): WmsLocation => ({
  warehouseId: 1,
  locationCode: '',
  zone: '',
  rowNo: '',
  shelfNo: '',
  capacity: 0,
  status: 1,
  remark: ''
})
const form = reactive<WmsLocation>(emptyForm())

async function loadData(pageNum?: number) {
  if (pageNum) query.pageNum = pageNum
  loading.value = true
  try {
    const res = await pageLocation({ ...query })
    tableData.value = res.records
    pagination.value = { ...pagination.value, current: res.current, pageSize: res.size, total: res.total }
  } finally {
    loading.value = false
  }
}

function resetQuery() {
  query.locationCode = ''
  query.zone = ''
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

function openEdit(record: WmsLocation) {
  Object.assign(form, JSON.parse(JSON.stringify(record)))
  modalOpen.value = true
}

async function handleSubmit() {
  if (!form.locationCode) {
    message.warning('请填写库位编码')
    return
  }
  submitting.value = true
  try {
    if (form.id) {
      await updateLocation(form)
      message.success('修改成功')
    } else {
      await addLocation(form)
      message.success('新增成功')
    }
    modalOpen.value = false
    loadData()
  } finally {
    submitting.value = false
  }
}

async function onStatusChange(record: WmsLocation, checked: boolean) {
  await changeLocationStatus(record.id!, checked ? 1 : 0)
  message.success('状态已更新')
  loadData()
}

async function onDelete(record: WmsLocation) {
  await deleteLocation(record.id!)
  message.success('删除成功')
  loadData()
}

onMounted(() => loadData())
</script>
