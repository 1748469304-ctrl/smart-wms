import request from './request'

export interface InboundLine {
  _key?: number
  skuId: number | undefined
  locationId: number | undefined
  planQty: number | undefined
}

export interface InboundOrderForm {
  id?: number
  warehouseId?: number
  supplier?: string
  remark?: string
  lines: InboundLine[]
}

export interface InboundOrder {
  id: number
  orderNo: string
  warehouseId: number
  supplier?: string
  bizTime?: string
  status: number
  totalQty: number
  remark?: string
  createTime?: string
}

export interface InboundDetailLine {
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

export interface InboundOrderDetail extends InboundOrder {
  details: InboundDetailLine[]
}

export interface InboundQuery {
  pageNum: number
  pageSize: number
  orderNo?: string
  status?: number | undefined
}

export function pageInbound(params: InboundQuery) {
  return request.get<any, { records: InboundOrder[]; total: number; current: number; size: number }>(
    '/inbound/page',
    { params }
  )
}

export function getInbound(id: number) {
  return request.get<any, InboundOrderDetail>(`/inbound/${id}`)
}

export function createInbound(data: InboundOrderForm) {
  return request.post<any, number>('/inbound', data)
}

export function receiveInbound(id: number) {
  return request.post(`/inbound/${id}/receive`)
}

export function cancelInbound(id: number) {
  return request.post(`/inbound/${id}/cancel`)
}

export function deleteInbound(id: number) {
  return request.delete(`/inbound/${id}`)
}
