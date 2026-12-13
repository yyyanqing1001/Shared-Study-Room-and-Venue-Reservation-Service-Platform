/**
 * 归属：C 同学 · AI 预约助手
 * 后端接口：POST /agent/chat · GET /agent/conversations
 *
 * 维护约定：页面组件只从这里 import 函数，不直接写 URL。
 * 后端改路径 / 改字段时，只改本文件即可，界面无需调整。
 */
import { get, post } from './request'

export interface ChatDTO {
  conversationId?: number
  message: string
}

export interface ChatVO {
  conversationId: number
  reply: string
  usedTools: string
}

export const chatApi = (data: ChatDTO) => post<ChatVO>('/agent/chat', data)
export const getConversationsApi = () => get<unknown[]>('/agent/conversations')
