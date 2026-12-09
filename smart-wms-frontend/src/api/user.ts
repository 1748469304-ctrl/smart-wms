import request from './request'

export interface UserRecord {
  id: number
  username: string
  realName: string
  role: string
  status: number
  createTime?: string
}

export interface UserPageData {
  records: UserRecord[]
  total: number
}

export interface UserCreateParams {
  username: string
  realName: string
  password: string
  role: 'ADMIN' | 'KEEPER'
  status: 0 | 1
}

export function pageUsers(params: { pageNum: number; pageSize: number; keyword?: string; role?: string }) {
  return request.get<any, UserPageData>('/user/page', { params })
}

export function createUser(data: UserCreateParams) {
  return request.post('/user', data)
}

export function changeUserStatus(id: number, status: 0 | 1) {
  return request.put(`/user/${id}/status/${status}`)
}
