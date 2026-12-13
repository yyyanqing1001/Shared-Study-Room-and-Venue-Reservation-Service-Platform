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
