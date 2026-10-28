import request from './request'

export interface OutboundLine {
  _key?: number
  skuId: number | undefined
  locationId: number | undefined
  planQty: number | undefined
}

export interface OutboundOrderForm {
  id?: number
  warehouseId?: number
  customer?: string
  remark?: string
  lines: OutboundLine[]
}

export interface OutboundOrder {
  id: number
  orderNo: string
  warehouseId: number
  customer?: string
  bizTime?: string
  status: number
  totalQty: number
  remark?: string
  createTime?: string
}

export interface OutboundDetailLine {
  detailId: number
  skuId: number
  skuCode: string
  skuName: string
  unit?: string
  locationId: number
  locationCode: string
  planQty: number
  actualQty: number
}

export interface OutboundOrderDetail extends OutboundOrder {
  details: OutboundDetailLine[]
}

export interface OutboundQuery {
  pageNum: number
  pageSize: number
  orderNo?: string
  status?: number | undefined
}

export function pageOutbound(params: OutboundQuery) {
  return request.get<any, { records: OutboundOrder[]; total: number; current: number; size: number }>(
    '/outbound/page',
    { params }
  )
}

export function getOutbound(id: number) {
  return request.get<any, OutboundOrderDetail>(`/outbound/${id}`)
}

export function createOutbound(data: OutboundOrderForm) {
  return request.post<any, number>('/outbound', data)
}

export function shipOutbound(id: number) {
  return request.post(`/outbound/${id}/ship`)
}

export function cancelOutbound(id: number) {
  return request.post(`/outbound/${id}/cancel`)
}

export function deleteOutbound(id: number) {
  return request.delete(`/outbound/${id}`)
}
