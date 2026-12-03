import { ApiKeySettings } from './api-key-settings.js';
import { FetchFn, HttpError, sendChat } from './api.js';
import { Conversation, ERROR_NOTICE_TEXT, GREETING_TEXT, KEY_HINT_TEXT, KEY_REJECTED_TEXT, MAX_TEXT_LENGTH, TAGLINE_PENDING_TEXT, TAGLINE_READY_TEXT, textOf } from './conversation.js';
import { MessageDto, Sender } from './types.js';

function byId<T extends HTMLElement>(root: Document, id: string): T {
  const element = root.getElementById(id);
  if (!element) {
    throw new Error(`Missing element #${id}`);
  }
  return element as T;
}

export class ChatApp {
  private readonly conversation = new Conversation();
  private readonly list: HTMLElement;
  private readonly input: HTMLTextAreaElement;
  private readonly sendButton: HTMLButtonElement;
  private readonly clearButton: HTMLButtonElement;
  private readonly pendingIndicator: HTMLElement;
  private readonly tagline: HTMLElement;
  private readonly keyHint: HTMLElement;
  private pending = false;

  constructor(
    root: Document,
    private readonly fetchFn: FetchFn,
    private readonly settings: ApiKeySettings,
  ) {
    this.list = byId(root, 'message-list');
    this.input = byId(root, 'user-input');
    this.sendButton = byId(root, 'send-button');
    this.clearButton = byId(root, 'clear-button');
    this.pendingIndicator = byId(root, 'pending-indicator');
    this.tagline = byId(root, 'sidebar-tagline');
    this.keyHint = byId(root, 'key-hint');
    this.keyHint.textContent = KEY_HINT_TEXT;

    this.input.addEventListener('input', () => this.onInput());
    this.input.addEventListener('keydown', (event) => this.onKeyDown(event));
    this.sendButton.addEventListener('click', () => void this.send());
    this.clearButton.addEventListener('click', () => this.clearChat());
    this.settings.onKeyChange((saved) => {
      this.updateControls();
      if (saved) {
        this.input.focus();
      }
    });

    this.renderMessage('AIGENY', GREETING_TEXT);
    this.updateControls();
  }

  private clearChat(): void {
    if (this.clearButton.disabled) {
      return;
    }
    this.conversation.clear();
    this.list.replaceChildren();
    this.renderMessage('AIGENY', GREETING_TEXT);
    this.input.value = '';
    this.updateControls();
    this.input.focus();
  }

  private onInput(): void {
    if (this.input.value.length > MAX_TEXT_LENGTH) {
      this.input.value = this.input.value.slice(0, MAX_TEXT_LENGTH);
    }
    this.updateControls();
  }

  private onKeyDown(event: KeyboardEvent): void {
    // keyCode 229 covers browsers that report the Enter confirming an IME composition without isComposing
    if (event.key !== 'Enter' || event.shiftKey || event.isComposing || event.keyCode === 229) {
      return;
    }
    event.preventDefault();
    if (!this.sendButton.disabled) {
      void this.send();
    }
  }

  private updateControls(): void {
    const hasKey = this.settings.key !== null;
    this.input.disabled = this.pending || !hasKey;
    this.sendButton.disabled = this.pending || !hasKey || this.input.value.trim() === '';
    this.keyHint.hidden = hasKey;
    const hasContent = this.conversation.messages.length > 0 || this.list.querySelector('.message-error') !== null;
    this.clearButton.disabled = this.pending || !hasContent;
    this.pendingIndicator.hidden = !this.pending;
    this.tagline.textContent = this.pending ? TAGLINE_PENDING_TEXT : TAGLINE_READY_TEXT;
    this.settings.setPending(this.pending);
  }

  private async send(): Promise<void> {
    const text = this.input.value;
    const apiKey = this.settings.key;
    if (this.pending || apiKey === null || text.trim() === '') {
      return;
    }
    this.clearErrorNotice();
    const userMessage = this.conversation.addUserMessage(text);
    this.renderMessage(userMessage.sender, textOf(userMessage));
    this.input.value = '';
    this.pending = true;
    this.updateControls();

    try {
      const reply = await sendChat(this.conversation.messages, apiKey, this.fetchFn);
      this.conversation.add(reply);
      this.renderMessage(reply.sender, textOf(reply));
    } catch (error) {
      this.renderErrorNotice(error instanceof HttpError && error.status === 401 ? KEY_REJECTED_TEXT : ERROR_NOTICE_TEXT);
    } finally {
      this.pending = false;
      this.updateControls();
      this.input.focus();
    }
  }

  private renderMessage(sender: Sender, text: string): void {
    const message = document.createElement('div');
    message.className = `message message--${sender.toLowerCase()}`;
    message.dataset.sender = sender;
    message.dataset.testid = 'message';

    const label = document.createElement('div');
    label.className = 'message__sender';
    label.textContent = sender === 'USER' ? 'You' : 'AIgeny';

    const bubble = document.createElement('div');
    bubble.className = 'message__bubble';
    bubble.textContent = text;

    message.append(label, bubble);
    this.append(message);
  }

  private renderErrorNotice(text: string): void {
    const notice = document.createElement('div');
    notice.className = 'message-error';
    notice.setAttribute('role', 'alert');
    notice.dataset.testid = 'error-notice';
    notice.textContent = text;
    this.append(notice);
  }

  private clearErrorNotice(): void {
    this.list.querySelectorAll('.message-error').forEach((e) => e.remove());
  }

  private append(element: HTMLElement): void {
    this.list.appendChild(element);
    this.list.scrollTop = this.list.scrollHeight;
  }
}

export type { MessageDto };
