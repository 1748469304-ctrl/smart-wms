import request from './request'

export interface LoginParams {
  username: string
  password: string
}

export interface UserInfo {
  id: number
  username: string
  realName: string
  role: string
  status: number
}

export function login(data: LoginParams) {
  return request.post<any, { token: string; userInfo: UserInfo }>('/auth/login', data)
}

export function getUserInfo() {
  return request.get<any, UserInfo>('/auth/info')
}

export function logout() {
  return request.post('/auth/logout')
}
