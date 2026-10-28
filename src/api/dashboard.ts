import request from './request'

export interface DayTrend {
  date: string
  inbound: number
  outbound: number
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
}

export function getStats() {
  return request.get<any, DashboardStats>('/dashboard/stats')
}
