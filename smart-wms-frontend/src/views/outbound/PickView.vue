<template>
  <div class="page-container">
    <div class="page-header">
      <div class="ph-titles">
        <h1>拣货管理</h1>
        <p>按拣货顺序处理「拣货中」波次的待拣任务；确认时按实拣数量扣减库位库存，实拣 0 记为缺货</p>
      </div>
      <div class="ph-actions">
        <a-button :loading="loading" @click="loadData">
          <template #icon><ReloadOutlined /></template>
          刷新
        </a-button>
        <a-button :loading="routeLoading" :disabled="!taskData.length" @click="onPlanRoute">
          <template #icon><RobotOutlined /></template>
          AI 拣货路线
        </a-button>
      </div>
    </div>

    <a-card class="wms-card table-card" :bordered="false">
      <a-alert
        style="margin-bottom: 12px"
        type="info"
        show-icon
        message="列表只显示已开始拣货的波次中的待拣任务，并按库位拣货顺序排列"
      />
      <a-table
        class="wms-table"
        row-key="id"
        :columns="columns"
        :data-source="taskData"
        :loading="loading"
        :pagination="false"
        :scroll="{ x: 'max-content' }"
        :locale="{ emptyText: '当前没有待拣任务' }"
      >
        <template #bodyCell="{ column, record, index }">
          <template v-if="column.key === 'index'">{{ index + 1 }}</template>
          <template v-else-if="column.key === 'action'">
            <a-button type="primary" size="small" @click="openConfirm(record)">拣货确认</a-button>
          </template>
        </template>
      </a-table>
    </a-card>

    <a-modal v-model:open="routeOpen" title="AI 拣货路线" :footer="null" width="640px">
      <a-alert style="margin-bottom: 12px" type="info" show-icon :message="route?.summary" />
      <a-descriptions :column="3" size="small" style="margin-bottom: 12px">
        <a-descriptions-item label="拣货步骤">{{ route?.stepCount }}</a-descriptions-item>
        <a-descriptions-item label="待拣数量">{{ route?.pendingQty }}</a-descriptions-item>
        <a-descriptions-item label="预计步行">{{ route?.estimatedMeters }} 米</a-descriptions-item>
      </a-descriptions>
      <a-timeline>
        <a-timeline-item v-for="s in route?.steps || []" :key="s.taskId">
          第 {{ s.order }} 步：前往库位 <b>{{ s.locationCode }}</b>，拣取 {{ s.skuName }}（{{ s.skuCode }}）× {{ s.qty }}
        </a-timeline-item>
      </a-timeline>
    </a-modal>

    <a-modal
      class="wms-modal"
      v-model:open="confirmOpen"
      title="拣货确认"
      :confirm-loading="submitting"
      width="460px"
      @ok="handleConfirm"
    >
      <a-descriptions v-if="current" :column="1" size="small" bordered>
        <a-descriptions-item label="库位">{{ current.locationCode }}</a-descriptions-item>
        <a-descriptions-item label="商品">{{ current.skuCode }} {{ current.skuName }}</a-descriptions-item>
        <a-descriptions-item label="应拣数量">{{ current.pickQty }} {{ current.unit || '' }}</a-descriptions-item>
      </a-descriptions>
      <a-form layout="vertical" style="margin-top: 16px">
        <a-form-item label="实拣数量" required>
          <a-input-number v-model:value="pickedQty" :min="0" :max="current?.pickQty ?? 0" style="width: 100%" />
        </a-form-item>
        <a-space>
          <a-button @click="pickedQty = current?.pickQty ?? 0">全部拣到</a-button>
          <a-button danger @click="pickedQty = 0">缺货</a-button>
        </a-space>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { message } from 'ant-design-vue'
import { ReloadOutlined, RobotOutlined } from '@ant-design/icons-vue'
import { listPendingTasks, confirmPick, type PickTask } from '@/api/wave'
import { pickRoute, type PickRouteResult } from '@/api/ai'

const loading = ref(false)
const submitting = ref(false)
const confirmOpen = ref(false)
const taskData = ref<PickTask[]>([])
const current = ref<PickTask | null>(null)
const pickedQty = ref<number>(0)
const routeOpen = ref(false)
const routeLoading = ref(false)
const route = ref<PickRouteResult | null>(null)

const columns = [
  { title: '顺序', key: 'index', width: 64 },
  { title: '库位', dataIndex: 'locationCode', key: 'locationCode' },
  { title: '商品编码', dataIndex: 'skuCode', key: 'skuCode' },
  { title: '商品名称', dataIndex: 'skuName', key: 'skuName' },
  { title: '应拣', dataIndex: 'pickQty', key: 'pickQty', width: 80 },
  { title: '单位', dataIndex: 'unit', key: 'unit', width: 70 },
  { title: '出库单号', dataIndex: 'orderNo', key: 'orderNo' },
  { title: '操作', key: 'action', width: 120 }
]

async function loadData() {
  loading.value = true
  try {
    taskData.value = await listPendingTasks()
  } finally {
    loading.value = false
  }
}

/** AI 拣货路线：按库位拣货顺序列出当前波次的拣货步骤 */
async function onPlanRoute() {
  const waveId = taskData.value[0]?.waveId
  if (!waveId) {
    message.warning('当前没有待拣任务')
    return
  }
  routeLoading.value = true
  try {
    route.value = await pickRoute(waveId)
    routeOpen.value = true
  } finally {
    routeLoading.value = false
  }
}

function openConfirm(record: PickTask) {
  current.value = record
  pickedQty.value = record.pickQty
  confirmOpen.value = true
}

async function handleConfirm() {
  if (!current.value || pickedQty.value === null || pickedQty.value === undefined) {
    message.warning('请填写实拣数量')
    return
  }
  submitting.value = true
  try {
    await confirmPick(current.value.id, pickedQty.value)
    message.success(pickedQty.value > 0 ? '拣货已确认，库存已扣减' : '已记录为缺货')
    confirmOpen.value = false
    loadData()
  } finally {
    submitting.value = false
  }
}

onMounted(() => loadData())
</script>
