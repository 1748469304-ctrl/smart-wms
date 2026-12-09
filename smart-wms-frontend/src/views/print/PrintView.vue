<template>
  <div class="print-page">
    <div class="print-toolbar">
      <span class="print-title">{{ data?.title || '打印' }}</span>
      <a-space>
        <a-button @click="router.back()">返回</a-button>
        <a-button type="primary" @click="doPrint">
          <template #icon><PrinterOutlined /></template>
          打印
        </a-button>
      </a-space>
    </div>

    <a-spin :spinning="loading">
      <!-- 单据：入库单 / 出库单 / 拣货单 -->
      <div v-if="data && data.type !== 'SKU_LABEL' && data.type !== 'LOCATION_LABEL'" class="paper">
        <h1 class="doc-title">{{ data.title }}</h1>
        <div class="doc-meta">
          <span>单号：{{ data.orderNo || data.waveNo }}</span>
          <span v-if="data.ownerName">货主：{{ data.ownerName }}</span>
          <span v-if="data.dockName">口岸：{{ data.dockName }}</span>
          <span v-if="data.supplier">供应商：{{ data.supplier }}</span>
          <span v-if="data.customer">客户：{{ data.customer }}</span>
          <span v-if="data.carrier">承运商：{{ data.carrier }}</span>
          <span>状态：{{ data.status }}</span>
          <span v-if="data.totalQty !== undefined">总数量：{{ data.totalQty }}</span>
        </div>
        <table class="doc-table">
          <thead>
            <tr>
              <th>序号</th>
              <th v-if="data.type === 'WAVE'">顺序</th>
              <th>库位</th>
              <th>商品编码</th>
              <th>商品名称</th>
              <th v-if="data.type !== 'WAVE'">规格</th>
              <th>单位</th>
              <th v-if="data.type === 'WAVE'">出库单号</th>
              <th>计划/应拣</th>
              <th v-if="data.type === 'INBOUND'">已上架</th>
              <th v-if="data.type !== 'INBOUND'">实拣</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="(line, i) in data.lines || data.tasks || []" :key="i">
              <td>{{ i + 1 }}</td>
              <td v-if="data.type === 'WAVE'">{{ line.pickSeq }}</td>
              <td>{{ line.locationCode }}</td>
              <td class="code">{{ line.skuCode }}</td>
              <td>{{ line.skuName }}</td>
              <td v-if="data.type !== 'WAVE'">{{ line.spec || '-' }}</td>
              <td>{{ line.unit }}</td>
              <td v-if="data.type === 'WAVE'">{{ line.orderNo }}</td>
              <td>{{ line.planQty ?? line.pickQty }}</td>
              <td v-if="data.type === 'INBOUND'">{{ line.putQty }}</td>
              <td v-if="data.type !== 'INBOUND'">{{ line.pickedQty }}</td>
            </tr>
          </tbody>
        </table>

        <template v-if="data.packages && data.packages.length">
          <div class="section-title">包裹信息</div>
          <table class="doc-table">
            <thead>
              <tr>
                <th>包裹号</th>
                <th>承运商</th>
                <th>运单号</th>
                <th>重量(kg)</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="p in data.packages" :key="p.packageNo">
                <td>{{ p.packageNo }}</td>
                <td>{{ p.carrier || '-' }}</td>
                <td>{{ p.trackingNo || '-' }}</td>
                <td>{{ p.weightKg ?? '-' }}</td>
              </tr>
            </tbody>
          </table>
        </template>

        <div class="doc-footer">
          <span>打印时间：{{ data.printTime }}</span>
          <span>打印人：{{ data.printBy }}</span>
        </div>
      </div>

      <!-- 标签 -->
      <div v-else-if="data" class="label-grid">
        <div v-for="item in data.items" :key="item.id" class="label-card">
          <div class="label-name">{{ item.skuName || item.locationCode }}</div>
          <div class="label-code">{{ item.skuCode || item.locationCode }}</div>
          <div v-if="item.zone" class="label-sub">库区：{{ item.zone }}</div>
          <div v-if="item.spec" class="label-sub">规格：{{ item.spec }}</div>
        </div>
      </div>

      <a-empty v-else-if="!loading" description="没有可打印的数据" />
    </a-spin>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { PrinterOutlined } from '@ant-design/icons-vue'
import { printInbound, printOutbound, printWave, printSkuLabels, printLocationLabels, type PrintData } from '@/api/print'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const data = ref<PrintData | null>(null)

async function load() {
  const kind = String(route.query.kind || '')
  const id = Number(route.query.id)
  const ids = String(route.query.ids || '')
    .split(',')
    .map((s) => Number(s))
    .filter((n) => !Number.isNaN(n))
  loading.value = true
  try {
    if (kind === 'inbound') data.value = await printInbound(id)
    else if (kind === 'outbound') data.value = await printOutbound(id)
    else if (kind === 'wave') data.value = await printWave(id)
    else if (kind === 'sku-label') data.value = await printSkuLabels(ids)
    else if (kind === 'location-label') data.value = await printLocationLabels(ids)
    else message.warning('未知的打印类型')
  } finally {
    loading.value = false
  }
}

function doPrint() {
  window.print()
}

onMounted(load)
</script>

<style scoped>
.print-page {
  padding: 16px;
  background: #f4f6f9;
  min-height: 100vh;
}
.print-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}
.print-title {
  font-size: 16px;
  font-weight: 600;
}
.paper {
  background: #fff;
  padding: 32px 40px;
  max-width: 900px;
  margin: 0 auto;
  box-shadow: 0 2px 8px rgba(0, 21, 41, 0.08);
}
.doc-title {
  text-align: center;
  font-size: 22px;
  margin: 0 0 16px;
}
.doc-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 24px;
  font-size: 13px;
  color: #333;
  margin-bottom: 16px;
}
.doc-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 13px;
}
.doc-table th,
.doc-table td {
  border: 1px solid #333;
  padding: 6px 8px;
  text-align: left;
}
.doc-table th {
  background: #f0f2f5;
}
.code {
  font-family: 'SFMono-Regular', Menlo, Consolas, monospace;
}
.section-title {
  font-weight: 600;
  margin: 16px 0 8px;
}
.doc-footer {
  display: flex;
  justify-content: space-between;
  margin-top: 24px;
  font-size: 13px;
  color: #555;
}
.label-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
  max-width: 1000px;
  margin: 0 auto;
}
.label-card {
  background: #fff;
  border: 1px solid #333;
  padding: 12px;
  height: 120px;
}
.label-name {
  font-size: 14px;
  font-weight: 600;
}
.label-code {
  font-family: 'SFMono-Regular', Menlo, Consolas, monospace;
  font-size: 18px;
  letter-spacing: 2px;
  margin-top: 12px;
}
.label-sub {
  font-size: 12px;
  color: #666;
  margin-top: 6px;
}
@media print {
  .print-toolbar {
    display: none;
  }
  .print-page {
    padding: 0;
    background: #fff;
  }
  .paper {
    box-shadow: none;
    padding: 0;
  }
}
</style>
