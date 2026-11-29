export const API_KEY_STORAGE_NAME = 'aigeny.anthropicApiKey';
export const MODEL_ID = 'claude-sonnet-5-5';
export const STORAGE_ERROR_TEXT = 'The key could not be saved in this browser.';
export const STATUS_CONNECTED_TEXT = 'connected';
export const STATUS_MISSING_TEXT = 'token missing';
export const SET_TOKEN_TEXT = 'Set token';
export const EDIT_TOKEN_TEXT = 'Edit token';

export type StorageProvider = () => Storage;

function byId<T extends HTMLElement>(root: Document, id: string): T {
  const element = root.getElementById(id);
  if (!element) {
    throw new Error(`Missing element #${id}`);
  }
  return element as T;
}

/**
 * The "LLM" and "Model" rows of the sidebar and the key dialog (UC-003). The key lives
 * only in the browser's local storage and is never rendered after saving.
 */
export class ApiKeySettings {
  private readonly status: HTMLElement;
  private readonly tokenButton: HTMLButtonElement;
  private readonly overlay: HTMLElement;
  private readonly keyInput: HTMLInputElement;
  private readonly saveButton: HTMLButtonElement;
  private readonly cancelButton: HTMLButtonElement;
  private readonly removeButton: HTMLButtonElement;
  private readonly errorMessage: HTMLElement;
  private pending = false;
  private listener: (saved: boolean) => void = () => {};

  constructor(
    root: Document,
    private readonly storage: StorageProvider,
  ) {
    this.status = byId(root, 'llm-status');
    this.tokenButton = byId(root, 'token-button');
    this.overlay = byId(root, 'key-dialog');
    this.keyInput = byId(root, 'key-input');
    this.saveButton = byId(root, 'key-save-button');
    this.cancelButton = byId(root, 'key-cancel-button');
    this.removeButton = byId(root, 'key-remove-button');
    this.errorMessage = byId(root, 'key-error');

    byId(root, 'llm-model').textContent = MODEL_ID;
    this.tokenButton.addEventListener('click', () => this.open());
    this.cancelButton.addEventListener('click', () => this.close());
    this.removeButton.addEventListener('click', () => this.remove());
    this.keyInput.addEventListener('input', () => this.update());
    this.overlay.addEventListener('submit', (event) => {
      event.preventDefault();
      this.save();
    });
    this.overlay.addEventListener('keydown', (event) => {
      if (event.key === 'Escape') {
        this.close();
      }
    });
    this.update();
  }

  /** The saved key, or null if none is saved or the storage cannot be read. */
  get key(): string | null {
    try {
      const value = this.storage().getItem(API_KEY_STORAGE_NAME);
      return value !== null && value.trim() !== '' ? value : null;
    } catch {
      return null;
    }
  }

  /** Called after the key was saved (true) or removed (false). */
  onKeyChange(listener: (saved: boolean) => void): void {
    this.listener = listener;
  }

  setPending(pending: boolean): void {
    this.pending = pending;
    this.update();
  }

  private open(): void {
    if (this.pending) {
      return;
    }
    this.keyInput.value = '';
    this.errorMessage.hidden = true;
    this.overlay.hidden = false;
    this.update();
    this.keyInput.focus();
  }

  private close(): void {
    this.keyInput.value = '';
    this.errorMessage.hidden = true;
    this.overlay.hidden = true;
    this.update();
    this.tokenButton.focus();
  }

  private save(): void {
    const value = this.keyInput.value.trim();
    if (this.pending || value === '') {
      return;
    }
    if (!this.change(() => this.storage().setItem(API_KEY_STORAGE_NAME, value))) {
      return;
    }
    this.finish(true);
  }

  private remove(): void {
    if (this.pending || !this.change(() => this.storage().removeItem(API_KEY_STORAGE_NAME))) {
      return;
    }
    this.finish(false);
  }

  private change(action: () => void): boolean {
    try {
      action();
      return true;
    } catch {
      this.errorMessage.textContent = STORAGE_ERROR_TEXT;
      this.errorMessage.hidden = false;
      return false;
    }
  }

  private finish(saved: boolean): void {
    this.keyInput.value = '';
    this.overlay.hidden = true;
    this.update();
    this.listener(saved);
  }

  private update(): void {
    const configured = this.key !== null;
    this.status.textContent = configured ? STATUS_CONNECTED_TEXT : STATUS_MISSING_TEXT;
    this.status.classList.toggle('llm__status--connected', configured);
    this.status.classList.toggle('llm__status--missing', !configured);
    this.tokenButton.textContent = configured ? EDIT_TOKEN_TEXT : SET_TOKEN_TEXT;
    this.tokenButton.classList.toggle('llm__token-button--set', !configured);
    this.tokenButton.disabled = this.pending;
    this.removeButton.hidden = !configured;
    this.removeButton.disabled = this.pending;
    this.saveButton.disabled = this.pending || this.keyInput.value.trim() === '';
  }
}
