export interface ChatSession {
  id: string;
  title: string;
  createdAt: number;
}

export interface ChatMessage {
  id: string;
  sessionId: string;
  role: 'user' | 'assistant';
  content: string;
  createdAt: number;
}

export interface SavedItem {
  id: string;
  type: 'chat' | 'file' | 'document' | 'task' | 'translation' | 'voice' | 'writing';
  title: string;
  content: string;
  createdAt: number;
}

export interface LocalModelInfo {
  fileName: string;
  displayName: string;
  sizeBytes: number;
  isActive: boolean;
}

const STORAGE_KEYS = {
  SESSIONS: 'rider_ai_desk_sessions',
  MESSAGES: 'rider_ai_desk_messages',
  SAVED_ITEMS: 'rider_ai_desk_saved_items',
  MODELS: 'rider_ai_desk_models',
  ACTIVE_MODEL: 'rider_ai_desk_active_model',
};

export const StorageService = {
  getSessions(): ChatSession[] {
    try {
      const data = localStorage.getItem(STORAGE_KEYS.SESSIONS);
      if (!data) {
        const initial: ChatSession[] = [{ id: 'default-session', title: 'New chat', createdAt: Date.now() }];
        localStorage.setItem(STORAGE_KEYS.SESSIONS, JSON.stringify(initial));
        return initial;
      }
      return JSON.parse(data);
    } catch {
      return [{ id: 'default-session', title: 'New chat', createdAt: Date.now() }];
    }
  },

  saveSessions(sessions: ChatSession[]): void {
    localStorage.setItem(STORAGE_KEYS.SESSIONS, JSON.stringify(sessions));
  },

  getMessages(sessionId: string): ChatMessage[] {
    try {
      const data = localStorage.getItem(STORAGE_KEYS.MESSAGES);
      if (!data) return [];
      const all: ChatMessage[] = JSON.parse(data);
      return all.filter(m => m.sessionId === sessionId);
    } catch {
      return [];
    }
  },

  saveMessage(message: ChatMessage): void {
    try {
      const data = localStorage.getItem(STORAGE_KEYS.MESSAGES);
      const all: ChatMessage[] = data ? JSON.parse(data) : [];
      all.push(message);
      localStorage.setItem(STORAGE_KEYS.MESSAGES, JSON.stringify(all));
    } catch (e) {
      console.error('Error saving message:', e);
    }
  },

  clearSessionMessages(sessionId: string): void {
    try {
      const data = localStorage.getItem(STORAGE_KEYS.MESSAGES);
      if (!data) return;
      const all: ChatMessage[] = JSON.parse(data);
      const filtered = all.filter(m => m.sessionId !== sessionId);
      localStorage.setItem(STORAGE_KEYS.MESSAGES, JSON.stringify(filtered));
    } catch (e) {
      console.error('Error clearing session messages:', e);
    }
  },

  deleteSession(sessionId: string): void {
    try {
      const sessions = this.getSessions().filter(s => s.id !== sessionId);
      this.saveSessions(sessions);
      this.clearSessionMessages(sessionId);
    } catch (e) {
      console.error('Error deleting session:', e);
    }
  },

  getSavedItems(): SavedItem[] {
    try {
      const data = localStorage.getItem(STORAGE_KEYS.SAVED_ITEMS);
      if (!data) {
        const sample: SavedItem[] = [
          {
            id: 'sample-1',
            type: 'document',
            title: 'Welcome to RIDER AI Desk',
            content: 'RIDER AI Desk is your secure, private AI productivity assistant. All notes, chats, and extracted tasks are stored locally on your device.',
            createdAt: Date.now() - 3600000,
          }
        ];
        localStorage.setItem(STORAGE_KEYS.SAVED_ITEMS, JSON.stringify(sample));
        return sample;
      }
      return JSON.parse(data);
    } catch {
      return [];
    }
  },

  saveItem(item: Omit<SavedItem, 'id' | 'createdAt'>): SavedItem {
    const items = this.getSavedItems();
    const newItem: SavedItem = {
      ...item,
      id: 'item-' + Math.random().toString(36).substring(2, 9),
      createdAt: Date.now(),
    };
    items.unshift(newItem);
    localStorage.setItem(STORAGE_KEYS.SAVED_ITEMS, JSON.stringify(items));
    return newItem;
  },

  deleteSavedItem(id: string): void {
    const items = this.getSavedItems().filter(i => i.id !== id);
    localStorage.setItem(STORAGE_KEYS.SAVED_ITEMS, JSON.stringify(items));
  },

  clearSavedItems(): void {
    localStorage.setItem(STORAGE_KEYS.SAVED_ITEMS, JSON.stringify([]));
  },

  getModels(): LocalModelInfo[] {
    try {
      const data = localStorage.getItem(STORAGE_KEYS.MODELS);
      if (!data) {
        const defaultModels: LocalModelInfo[] = [
          { fileName: 'rider-gemma-3b-q4.litertlm', displayName: 'Rider Gemma 3B (Quantized Q4)', sizeBytes: 2147483648, isActive: true },
          { fileName: 'rider-phi-3.5-mini.litertlm', displayName: 'Rider Phi-3.5 Mini On-Device', sizeBytes: 2400000000, isActive: false }
        ];
        localStorage.setItem(STORAGE_KEYS.MODELS, JSON.stringify(defaultModels));
        return defaultModels;
      }
      return JSON.parse(data);
    } catch {
      return [];
    }
  },

  saveModels(models: LocalModelInfo[]): void {
    localStorage.setItem(STORAGE_KEYS.MODELS, JSON.stringify(models));
  },

  selectModel(fileName: string): void {
    const models = this.getModels().map(m => ({ ...m, isActive: m.fileName === fileName }));
    this.saveModels(models);
  },

  deleteModel(fileName: string): boolean {
    const models = this.getModels();
    const target = models.find(m => m.fileName === fileName);
    if (target?.isActive) return false;
    const filtered = models.filter(m => m.fileName !== fileName);
    this.saveModels(filtered);
    return true;
  },

  addModel(name: string, sizeBytes: number): LocalModelInfo {
    const models = this.getModels();
    const newModel: LocalModelInfo = {
      fileName: name.toLowerCase().replace(/\s+/g, '-') + '.litertlm',
      displayName: name,
      sizeBytes,
      isActive: false,
    };
    models.push(newModel);
    this.saveModels(models);
    return newModel;
  }
};
