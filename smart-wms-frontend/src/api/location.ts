import request from './request'

export interface WmsLocation {
  id?: number
  warehouseId?: number
  locationCode: string
  zone?: string
  rowNo?: string
  shelfNo?: string
  capacity?: number
  status: number
  remark?: string
  createTime?: string
}

export interface LocationQuery {
  pageNum: number
  pageSize: number
  locationCode?: string
  zone?: string
  status?: number | undefined
}

export function pageLocation(params: LocationQuery) {
  return request.get<any, { records: WmsLocation[]; total: number; current: number; size: number }>(
    '/location/page',
    { params }
  )
}

export function listEnabledLocation() {
  return request.get<any, WmsLocation[]>('/location/list')
}

export function addLocation(data: WmsLocation) {
  return request.post('/location', data)
}

export function updateLocation(data: WmsLocation) {
  return request.put('/location', data)
}

export function changeLocationStatus(id: number, status: number) {
  return request.put(`/location/${id}/status/${status}`)
}

export function deleteLocation(id: number) {
  return request.delete(`/location/${id}`)
}
