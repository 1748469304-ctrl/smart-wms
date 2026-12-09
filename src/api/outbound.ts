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
  ownerId?: number
  dockId?: number
  carrier?: string
  remark?: string
  lines: OutboundLine[]
}

export interface OutboundOrder {
  id: number
  orderNo: string
  warehouseId: number
  customer?: string
  ownerId?: number
  dockId?: number
  carrier?: string
  waveId?: number
  bizTime?: string
  status: number
  totalQty: number
  pickedQty?: number
  remark?: string
  createTime?: string
}

/**
 * 出库单状态：0 待拣货 → 3 拣货中 → 4 待打包 → 5 待发货(已打包) → 1 已发货；2 已取消。
 * 未加入波次时可用「快速发货」从 0 直接到 1。
 */
export const OUTBOUND_STATUS = {
  PENDING_PICK: 0,
  PICKING: 3,
  PENDING_PACK: 4,
  PENDING_SHIP: 5,
  SHIPPED: 1,
  CANCELLED: 2
}

export interface OutboundPackage {
  id: number
  packageNo: string
  lengthCm?: number
  widthCm?: number
  heightCm?: number
  weightKg?: number
  carrier?: string
  trackingNo?: string
  status: number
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
  pickedQty?: number
  packedQty?: number
}

export interface OutboundOrderDetail extends OutboundOrder {
  ownerName?: string
  dockName?: string
  waveNo?: string
  packages: OutboundPackage[]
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

/** 发货：待拣货的单据按计划数量快速拣货发货；已打包的单据做发货确认 */
export function shipOutbound(id: number) {
  return request.post(`/outbound/${id}/ship`)
}

/** 打包：登记包裹与承运商，出库单进入待发货 */
export function packOutbound(
  id: number,
  data: { lengthCm?: number; widthCm?: number; heightCm?: number; weightKg?: number; carrier?: string; trackingNo?: string }
) {
  return request.post(`/outbound/${id}/pack`, data)
}

export function cancelOutbound(id: number) {
  return request.post(`/outbound/${id}/cancel`)
}

export function deleteOutbound(id: number) {
  return request.delete(`/outbound/${id}`)
}
