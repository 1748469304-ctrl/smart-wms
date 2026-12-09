import request from './request'
import type { PageResult } from './master'

export interface SysNotification {
  id: number
  type: string
  level: number
  title: string
  content: string
  isRead: number
  bizKey?: string
  createTime?: string
}

export const notificationPage = (params: Record<string, unknown>) =>
  request.get<any, PageResult<SysNotification>>('/notification/page', { params })

export const unreadCount = () => request.get<any, { unread: number }>('/notification/unread-count')

export const markNotificationRead = (ids: number[]) =>
  request.put<any, void>('/notification/read', { ids })

export const markAllNotificationRead = () => request.put<any, void>('/notification/read-all')
