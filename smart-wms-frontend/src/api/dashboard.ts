import request from './request'

export interface DayTrend {
  date: string
  inbound: number
  outbound: number
}

export interface LowStockItem {
  skuCode: string
  skuName: string
  totalQty: number
  safetyStock: number
}

export interface CategoryStock {
  category: string
  qty: number
}

export interface TopStock {
  skuCode: string
  skuName: string
  qty: number
}

export interface DashboardStats {
  skuCount: number
  locationCount: number
  totalStock: number
  todayInbound: number
  todayOutbound: number
  pendingInbound: number
  pendingOutbound: number
  trend: DayTrend[]
  lowStockCount: number
  lowStockList: LowStockItem[]
  categoryStock: CategoryStock[]
  topStockSkus: TopStock[]
}

export function getStats() {
  return request.get<any, DashboardStats>('/dashboard/stats')
}
