import request from './request'
import type { PageResult } from './master'

export interface StockReportRow {
  name: string
  sku_count: number
  total_qty: number
  qty_0_30: number
  qty_31_90: number
  qty_90_plus: number
}

export interface MovementRow {
  id: number
  create_time: string
  biz_type: string
  order_no: string
  sku_code: string
  sku_name: string
  location_code: string
  change_qty: number
  balance_qty: number
  operator: string
}

export interface IoTrendRow {
  d: string
  in_qty: number
  out_qty: number
  put_qty: number
}

export interface IoStat {
  days: number
  grain: string
  trend: IoTrendRow[]
  topSkus: { sku_code: string; sku_name: string; out_qty: number }[]
  owners: { owner_name: string; in_qty: number; out_qty: number }[]
}

export interface MovementQuery {
  pageNum: number
  pageSize: number
  bizType?: string
  keyword?: string
  orderNo?: string
  startDate?: string
  endDate?: string
}

export const BIZ_TYPE_TEXT: Record<string, string> = {
  IN: '入库',
  RCV: '收货入暂存',
  PUT: '上架',
  MV: '暂存移出',
  OUT: '出库',
  TR_OUT: '历史调拨出',
  TR_IN: '历史调拨入',
  PD: '盘点调整'
}

export function stockReport(dimension: 'category' | 'owner' | 'zone') {
  return request.get<any, StockReportRow[]>('/report/stock', { params: { dimension } })
}

export function movementReport(params: MovementQuery) {
  return request.get<any, PageResult<MovementRow>>('/report/movement', { params })
}

export function ioStat(days = 7, grain: 'day' | 'month' = 'day') {
  return request.get<any, IoStat>('/report/io-stat', { params: { days, grain } })
}

/** 触发浏览器下载 CSV（带登录态，故用 fetch 而非直接打开链接） */
export async function exportCsv(kind: 'stock' | 'movement', params: Record<string, string>) {
  const base = '/api'
  const qs = new URLSearchParams(params).toString()
  const resp = await fetch(`${base}/report/${kind}/export${qs ? `?${qs}` : ''}`, {
    headers: { Authorization: localStorage.getItem('wms_token') || '' }
  })
  if (!resp.ok) throw new Error('导出失败')
  const blob = await resp.blob()
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = kind === 'stock' ? '库存报表.csv' : '出入库明细.csv'
  a.click()
  URL.revokeObjectURL(url)
}
