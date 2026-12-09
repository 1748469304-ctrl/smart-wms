import request from './request'

export interface StocktakeDetailLine {
  detailId: number
  skuId: number
  skuCode: string
  skuName: string
  unit?: string
  locationId: number
  locationCode: string
  bookQty: number
  countQty: number | null
  diffQty: number
}

export interface Stocktake {
  id: number
  stocktakeNo: string
  warehouseId: number
  status: number
  totalDiffQty: number
  remark?: string
  createBy?: string
  createTime: string
  auditTime?: string
  auditBy?: string
  details?: StocktakeDetailLine[]
}

export interface StocktakeQuery {
  pageNum: number
  pageSize: number
  stocktakeNo?: string
  status?: number | undefined
}

interface PageResult<T> {
  records: T[]
  total: number
  current: number
  size: number
}

export function pageStocktake(params: StocktakeQuery) {
  return request.get<any, PageResult<Stocktake>>('/stocktake/page', { params })
}

export function getStocktake(id: number) {
  return request.get<any, Stocktake>(`/stocktake/${id}`)
}

export function createStocktake(data: {
  warehouseId?: number
  remark?: string
  lines: { skuId: number; locationId: number }[]
}) {
  return request.post<any, number>('/stocktake', data)
}

export function recordStocktakeCount(id: number, data: { lines: { detailId: number; countQty: number }[] }) {
  return request.put(`/stocktake/${id}/count`, data)
}

export function submitStocktake(id: number) {
  return request.put(`/stocktake/${id}/submit`)
}

export function auditStocktake(id: number) {
  return request.put(`/stocktake/${id}/audit`)
}

export function cancelStocktake(id: number) {
  return request.put(`/stocktake/${id}/cancel`)
}

export const STOCKTAKE_STATUS: Record<number, { text: string; color: string }> = {
  0: { text: '待盘点', color: 'blue' },
  1: { text: '已盘点待审核', color: 'orange' },
  2: { text: '已审核', color: 'green' },
  3: { text: '已取消', color: 'default' }
}
