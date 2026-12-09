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
  ownerId?: number
  dockId?: number
  remark?: string
  lines: InboundLine[]
}

export interface InboundOrder {
  id: number
  orderNo: string
  warehouseId: number
  supplier?: string
  ownerId?: number
  dockId?: number
  bizTime?: string
  status: number
  totalQty: number
  receivedQty?: number
  remark?: string
  createTime?: string
}

/** 入库单状态：0 待收货 → 3 已收货待上架 → 1 已上架；2 已取消 */
export const INBOUND_STATUS = { PENDING_RECEIVE: 0, PUTTING: 3, DONE: 1, CANCELLED: 2 }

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
  receivedQty?: number
  putQty?: number
}

export interface InboundOrderDetail extends InboundOrder {
  ownerName?: string
  dockName?: string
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

/** 一步到位：收货并全部上架 */
export function receiveInbound(id: number) {
  return request.post(`/inbound/${id}/receive`)
}

/** 仅收货：商品先进入收货暂存区 */
export function receiveToStaging(id: number) {
  return request.post(`/inbound/${id}/receive-to-staging`)
}

/** 上架：逐行指定目标库位与数量 */
export function putAwayInbound(id: number, lines: { detailId: number; locationId?: number; putQty: number }[]) {
  return request.post(`/inbound/${id}/put-away`, { lines })
}

export function cancelInbound(id: number) {
  return request.post(`/inbound/${id}/cancel`)
}

export function deleteInbound(id: number) {
  return request.delete(`/inbound/${id}`)
}
