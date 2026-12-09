import request from './request'

export interface InventoryItem {
  id: number
  skuId: number
  skuCode: string
  skuName: string
  unit?: string
  locationId: number
  locationCode: string
  quantity: number
  safetyStock?: number
  lowStock?: boolean
  version: number
  updateTime?: string
}

export interface StockRecordItem {
  id: number
  bizType: string
  orderNo: string
  skuId: number
  skuCode: string
  skuName: string
  locationId: number
  locationCode: string
  changeQty: number
  balanceQty: number
  operator?: string
  createTime: string
}

interface PageResult<T> {
  records: T[]
  total: number
  current: number
  size: number
}

export function pageInventory(params: {
  pageNum: number
  pageSize: number
  skuKeyword?: string
  locationCode?: string
  lowStockOnly?: boolean
}) {
  return request.get<any, PageResult<InventoryItem>>('/inventory/page', { params })
}

export function pageStockRecords(params: {
  pageNum: number
  pageSize: number
  bizType?: string
  orderNo?: string
  skuKeyword?: string
}) {
  return request.get<any, PageResult<StockRecordItem>>('/inventory/record/page', { params })
}
