import request from './request'

export interface PrintData {
  type: 'INBOUND' | 'OUTBOUND' | 'WAVE' | 'SKU_LABEL' | 'LOCATION_LABEL'
  title: string
  [key: string]: any
}

export function printInbound(id: number) {
  return request.get<any, PrintData>(`/print/inbound/${id}`)
}

export function printOutbound(id: number) {
  return request.get<any, PrintData>(`/print/outbound/${id}`)
}

export function printWave(id: number) {
  return request.get<any, PrintData>(`/print/wave/${id}`)
}

export function printSkuLabels(ids: number[]) {
  return request.get<any, PrintData>('/print/sku-label', { params: { ids: ids.join(',') } })
}

export function printLocationLabels(ids: number[]) {
  return request.get<any, PrintData>('/print/location-label', { params: { ids: ids.join(',') } })
}

/** 打开打印页；新标签页通过 URL 携带单据类型与 ID */
export function openPrintPage(kind: 'inbound' | 'outbound' | 'wave', id: number) {
  window.open(`/print?kind=${kind}&id=${id}`, '_blank')
}
