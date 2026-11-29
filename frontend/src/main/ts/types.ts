export type Sender = 'USER' | 'AIGENY';
export type MessagePartType = 'TEXT';
export type ErrorCode = 'INVALID_REQUEST' | 'INTERNAL_ERROR';

export interface MessagePartDto {
  type: MessagePartType;
  text: string;
}

export interface MessageDto {
  sender: Sender;
  timestamp: string;
  parts: MessagePartDto[];
}

export interface ChatRequest {
  messages: MessageDto[];
}

export interface ChatResponse {
  message: MessageDto;
}

export interface ErrorDto {
  code: ErrorCode;
  message: string;
}

export interface ErrorResponse {
  error: ErrorDto;
}
