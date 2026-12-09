import request from './request'

export interface ChatHistoryMessage {
  role: 'user' | 'assistant'
  content: string
}

export function chat(message: string, history: ChatHistoryMessage[]) {
  return request.post<any, string>('/ai/chat', { message, history })
}

/** AI 推荐上架库位的结果（规则打分，不经过对话模型） */
export interface LocationRecommendation {
  locationId: number
  locationCode: string
  zone?: string
  score: number
  reasons: string[]
}

export interface RecommendLocationResult {
  skuId: number
  skuCode?: string
  skuName?: string
  qty: number
  recommendations: LocationRecommendation[]
  bestLocationCode?: string | null
  summary: string
}

export interface PickRouteStep {
  order: number
  taskId: number
  locationCode: string
  skuCode: string
  skuName: string
  qty: number
}

export interface PickRouteResult {
  waveId: number
  steps: PickRouteStep[]
  stepCount: number
  estimatedMeters: number
  pendingQty: number
  summary: string
}

export interface AbcItem {
  skuId: number
  skuCode: string
  skuName: string
  category?: string
  outQty: number
  outTimes: number
  abcClass: string
  ratio: number
}

export interface TurnoverItem {
  skuCode: string
  skuName: string
  outQty: number
  endQty: number
  avgStock: number
  turnoverRate: number
}

export const recommendLocation = (skuId: number, qty?: number) =>
  request.get<any, RecommendLocationResult>('/ai/assist/recommend-location', { params: { skuId, qty } })

export const pickRoute = (waveId: number) =>
  request.get<any, PickRouteResult>(`/ai/assist/pick-route/${waveId}`)

export const abcAnalysis = (days = 30) =>
  request.get<
    any,
    { days: number; totalOutQty: number; classCount: Record<string, number>; items: AbcItem[]; summary: string }
  >('/ai/assist/abc', { params: { days } })

export const turnoverAnalysis = (days = 30) =>
  request.get<
    any,
    {
      days: number
      avgTurnoverRate: number
      items: TurnoverItem[]
      staleItems: TurnoverItem[]
      summary: string
    }
  >('/ai/assist/turnover', { params: { days } })

export const lowStockList = () =>
  request.get<
    any,
    { skuId: number; skuCode: string; skuName: string; qty: number; safetyStock: number; gap: number }[]
  >('/ai/assist/low-stock')

/** 识别入库单图片，返回入库单草稿（需人工确认后才可建单） */
export const parseInboundNote = (file: File) => {
  const form = new FormData()
  form.append('file', file)
  return request.post<
    any,
    {
      supplier: string
      remark: string
      items: { skuName: string; skuCode: string; qty: number; skuId: number | null; matched: boolean }[]
      notice: string
    }
  >('/ai/assist/vision/inbound-note', form, {
    headers: { 'Content-Type': 'multipart/form-data' },
    timeout: 60000
  })
}

/** 用浏览器语音合成朗读文本 */
export function speak(text: string) {
  try {
    window.speechSynthesis?.cancel()
    const u = new SpeechSynthesisUtterance(text.replace(/[#*`>]/g, ''))
    u.lang = 'zh-CN'
    u.rate = 1
    window.speechSynthesis?.speak(u)
  } catch {
    // 浏览器不支持语音合成时静默忽略
  }
}
