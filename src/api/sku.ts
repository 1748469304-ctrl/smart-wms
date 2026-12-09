import request from './request'

export interface Sku {
  id?: number
  skuCode: string
  skuName: string
  category?: string
  spec?: string
  unit?: string
  barcode?: string
  safetyStock?: number
  status: number
  remark?: string
  createTime?: string
}

export interface SkuQuery {
  pageNum: number
  pageSize: number
  skuCode?: string
  skuName?: string
  status?: number | undefined
}

export function pageSku(params: SkuQuery) {
  return request.get<any, { records: Sku[]; total: number; current: number; size: number }>(
    '/sku/page',
    { params }
  )
}

export function listEnabledSku() {
  return request.get<any, Sku[]>('/sku/list')
}

export function addSku(data: Sku) {
  return request.post('/sku', data)
}

export function updateSku(data: Sku) {
  return request.put('/sku', data)
}

export function changeSkuStatus(id: number, status: number) {
  return request.put(`/sku/${id}/status/${status}`)
}

export function deleteSku(id: number) {
  return request.delete(`/sku/${id}`)
}
