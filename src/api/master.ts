import request from './request'

export interface PageResult<T> {
  records: T[]
  total: number
  current: number
  size: number
}

/** 货主：商品与单据的归属方 */
export interface WmsOwner {
  id?: number
  ownerCode: string
  ownerName: string
  contact?: string
  phone?: string
  status: number
  remark?: string
  createTime?: string
}

/** 口岸：仓库的装卸作业口（月台/道口），dockType 1 收货口 2 发货口 */
export interface WmsDock {
  id?: number
  warehouseId?: number
  dockCode: string
  dockName: string
  dockType: number
  status: number
  remark?: string
  createTime?: string
}

export function listOwner() {
  return request.get<any, WmsOwner[]>('/owner/list')
}

export function listDock(dockType?: number) {
  return request.get<any, WmsDock[]>('/dock/list', { params: dockType ? { dockType } : {} })
}

