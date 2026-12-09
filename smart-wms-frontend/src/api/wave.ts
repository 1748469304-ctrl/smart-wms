import request from './request'
import type { PageResult } from './master'

export interface WmsWave {
  id: number
  waveNo: string
  dockId?: number
  status: number
  orderCount: number
  totalQty: number
  remark?: string
  createTime?: string
}

/** 拣货任务：出库明细在波次中的作业单元，已按拣货顺序排列 */
export interface PickTask {
  id: number
  waveId: number
  outboundId: number
  detailId: number
  orderNo: string
  skuId: number
  skuCode: string
  skuName: string
  unit?: string
  locationId: number
  locationCode: string
  pickQty: number
  pickedQty?: number
  pickSeq?: number
  status: number
  picker?: string
  pickTime?: string
}

export interface WaveDetail extends WmsWave {
  dockName?: string
  tasks: PickTask[]
}

export const WAVE_STATUS = { PENDING: 0, PICKING: 1, DONE: 2, CANCELLED: 3 }
export const TASK_STATUS = { PENDING: 0, PICKED: 1, SHORTAGE: 2 }

export function pageWave(params: { pageNum: number; pageSize: number; status?: number; waveNo?: string }) {
  return request.get<any, PageResult<WmsWave>>('/wave/page', { params })
}

export function getWave(id: number) {
  return request.get<any, WaveDetail>(`/wave/${id}`)
}

export function listWaveTasks(id: number, status?: number) {
  return request.get<any, PickTask[]>(`/wave/${id}/tasks`, { params: status === undefined ? {} : { status } })
}

export function createWave(data: { outboundIds: number[]; dockId?: number; remark?: string }) {
  return request.post<any, number>('/wave', data)
}

export function startWave(id: number) {
  return request.post(`/wave/${id}/start`)
}

export function cancelWave(id: number) {
  return request.post(`/wave/${id}/cancel`)
}

export function listPendingTasks() {
  return request.get<any, PickTask[]>('/wave/pending-tasks')
}

export function confirmPick(taskId: number, pickedQty: number) {
  return request.post(`/wave/tasks/${taskId}/confirm`, { pickedQty })
}
