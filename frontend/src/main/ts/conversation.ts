import { MessageDto } from './types.js';

export const MAX_TEXT_LENGTH = 4096;
export const GREETING_TEXT = "Hi, I'm AIgeny. How can I help?";
export const ERROR_NOTICE_TEXT = 'Something went wrong. Please try again.';
export const KEY_REJECTED_TEXT = 'Your API key was rejected. Please check it in the settings.';
export const KEY_HINT_TEXT = 'Enter your Anthropic API key in the settings to start chatting.';
export const TAGLINE_READY_TEXT = 'Ready, Comrade.';
export const TAGLINE_PENDING_TEXT = 'AIgeny is thinking...';

export function textOf(message: MessageDto): string {
  return message.parts.filter((p) => p.type === 'TEXT').map((p) => p.text).join('');
}

/**
 * The messages exchanged with the backend. Lives only in browser memory.
 * The greeting and error notices are UI state and never part of it.
 */
export class Conversation {
  private readonly items: MessageDto[] = [];

  get messages(): readonly MessageDto[] {
    return this.items;
  }

  addUserMessage(text: string, now: Date = new Date()): MessageDto {
    const message: MessageDto = {
      sender: 'USER',
      timestamp: now.toISOString(),
      parts: [{ type: 'TEXT', text }],
    };
    this.items.push(message);
    return message;
  }

  add(message: MessageDto): void {
    this.items.push(message);
  }

  clear(): void {
    this.items.length = 0;
  }
}
