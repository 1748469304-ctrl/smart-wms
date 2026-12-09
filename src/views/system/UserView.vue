<template>
  <div class="page-container">
    <!-- 页头 -->
    <div class="page-header">
      <div class="ph-titles">
        <h1>用户管理</h1>
        <p>管理系统账号与角色权限，仓管员仅可使用作业功能</p>
      </div>
      <div class="ph-actions">
        <a-button type="primary" @click="openAdd">
          <template #icon><PlusOutlined /></template>
          新增用户
        </a-button>
      </div>
    </div>

    <a-card class="wms-card filter-card" :bordered="false">
      <a-form layout="inline" :model="query">
        <a-form-item label="关键词">
          <a-input v-model:value="query.keyword" placeholder="账号/姓名" allow-clear @pressEnter="loadData(1)" />
        </a-form-item>
        <a-form-item label="角色">
          <a-select v-model:value="query.role" placeholder="全部" allow-clear style="width: 130px">
            <a-select-option value="ADMIN">管理员</a-select-option>
            <a-select-option value="KEEPER">仓管员</a-select-option>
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
          <template v-if="column.key === 'role'">
            <a-tag :color="record.role === 'ADMIN' ? 'blue' : 'green'">
              {{ record.role === 'ADMIN' ? '管理员' : '仓管员' }}
            </a-tag>
          </template>
          <template v-else-if="column.key === 'status'">
            <a-switch
              :checked="record.status === 1"
              :disabled="record.id === userStore.userInfo?.id"
              checked-children="启用"
              un-checked-children="停用"
              @change="(checked: boolean) => onStatusChange(record, checked)"
            />
          </template>
          <template v-else-if="column.key === 'action'">
            <span v-if="record.id === userStore.userInfo?.id" class="text-muted">当前账号</span>
          </template>
        </template>
      </a-table>
    </a-card>

    <a-modal
      class="wms-modal"
      v-model:open="modalOpen"
      title="新增用户"
      :confirm-loading="submitting"
      width="520px"
      @ok="handleSubmit"
    >
      <a-form layout="vertical" :model="form">
        <div class="form-section first">账号信息</div>
        <a-form-item label="登录账号" required>
          <a-input v-model:value="form.username" placeholder="如 keeper2" :maxlength="30" />
        </a-form-item>
        <a-form-item label="姓名" required>
          <a-input v-model:value="form.realName" placeholder="如 张三" :maxlength="30" />
        </a-form-item>
        <a-form-item label="初始密码" required>
          <a-input-password v-model:value="form.password" placeholder="6-32 位" :maxlength="32" />
        </a-form-item>
        <div class="form-section">角色与状态</div>
        <a-row :gutter="16">
          <a-col :span="12">
            <a-form-item label="角色" required>
              <a-select v-model:value="form.role" style="width: 100%">
                <a-select-option value="KEEPER">仓管员（入库/出库/库存/AI）</a-select-option>
                <a-select-option value="ADMIN">管理员（全部功能+用户管理）</a-select-option>
              </a-select>
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="状态" required>
              <a-select v-model:value="form.status" style="width: 100%">
                <a-select-option :value="1">启用</a-select-option>
                <a-select-option :value="0">停用</a-select-option>
              </a-select>
            </a-form-item>
          </a-col>
        </a-row>
        <a-alert type="info" message="仓管员仅可使用作业功能（入库/出库/库存/AI 助手），商品与库位主档、用户管理仅管理员可见可用。" show-icon />
      </a-form>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref, onMounted } from 'vue'
import { message } from 'ant-design-vue'
import { PlusOutlined } from '@ant-design/icons-vue'
import type { TablePaginationConfig } from 'ant-design-vue'
import { pageUsers, createUser, changeUserStatus, type UserRecord, type UserCreateParams } from '@/api/user'
import { useUserStore } from '@/store/user'

const userStore = useUserStore()
const loading = ref(false)
const submitting = ref(false)
const modalOpen = ref(false)
const tableData = ref<UserRecord[]>([])

const query = reactive({ pageNum: 1, pageSize: 10, keyword: '', role: undefined as string | undefined })
const pagination = ref<TablePaginationConfig>({ current: 1, pageSize: 10, total: 0, showSizeChanger: true, showTotal: (t) => `共 ${t} 条` })

const columns = [
  { title: '账号', dataIndex: 'username', key: 'username' },
  { title: '姓名', dataIndex: 'realName', key: 'realName' },
  { title: '角色', dataIndex: 'role', key: 'role', width: 110 },
  { title: '状态', dataIndex: 'status', key: 'status', width: 100 },
  { title: '创建时间', dataIndex: 'createTime', key: 'createTime', width: 180 },
  { title: '操作', key: 'action', width: 120 }
]

const emptyForm = (): UserCreateParams => ({ username: '', realName: '', password: '', role: 'KEEPER', status: 1 })
const form = reactive<UserCreateParams>(emptyForm())

async function loadData(pageNum?: number) {
  if (pageNum) query.pageNum = pageNum
  loading.value = true
  try {
    const res = await pageUsers({ ...query })
    tableData.value = res.records
    pagination.value = { ...pagination.value, current: query.pageNum, pageSize: query.pageSize, total: res.total }
  } finally {
    loading.value = false
  }
}

function resetQuery() {
  query.keyword = ''
  query.role = undefined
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

async function handleSubmit() {
  if (!form.username || !form.realName || !form.password) {
    message.warning('请填写账号、姓名与初始密码')
    return
  }
  if (form.password.length < 6) {
    message.warning('密码长度须为 6-32 位')
    return
  }
  submitting.value = true
  try {
    await createUser(form)
    message.success('新增用户成功')
    modalOpen.value = false
    loadData()
  } finally {
    submitting.value = false
  }
}

async function onStatusChange(record: UserRecord, checked: boolean) {
  try {
    await changeUserStatus(record.id, checked ? 1 : 0)
    message.success('状态已更新')
    loadData()
  } catch {
    // 错误提示已由 request 拦截器统一弹出，仅刷新列表还原状态
    loadData()
  }
}

onMounted(() => loadData())
</script>

<style scoped>
.text-muted {
  color: rgba(0, 0, 0, 0.45);
  font-size: 12px;
}
</style>
