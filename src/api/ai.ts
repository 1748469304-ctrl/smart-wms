import request from './request'

export interface ChatHistoryMessage {
  role: 'user' | 'assistant'
  content: string
}

export function chat(message: string, history: ChatHistoryMessage[]) {
  return request.post<any, string>('/ai/chat', { message, history })
}
