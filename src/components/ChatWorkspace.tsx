import React, { useState, useEffect, useRef } from 'react';
import { StorageService, ChatSession, ChatMessage, SavedItem } from '../services/storageService';
import { callAiModel } from '../services/aiService';
import { Send, Plus, History, Bookmark, Copy, Trash2, Check } from 'lucide-react';

export const ChatWorkspace: React.FC = () => {
  const [sessions, setSessions] = useState<ChatSession[]>([]);
  const [currentSessionId, setCurrentSessionId] = useState<string | null>(null);
  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [input, setInput] = useState('');
  const [streamingText, setStreamingText] = useState('');
  const [busy, setBusy] = useState(false);
  const [status, setStatus] = useState('Local AI model ready for chat.');
  const [historyOpen, setHistoryOpen] = useState(false);
  const [savedPickerOpen, setSavedPickerOpen] = useState(false);
  const [savedItems, setSavedItems] = useState<SavedItem[]>([]);
  const [copiedId, setCopiedId] = useState<string | null>(null);

  const messagesEndRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const loadedSessions = StorageService.getSessions();
    setSessions(loadedSessions);
    if (loadedSessions.length > 0) {
      setCurrentSessionId(loadedSessions[0].id);
    } else {
      const fresh: ChatSession = { id: 'session-' + Date.now(), title: 'New chat', createdAt: Date.now() };
      StorageService.saveSessions([fresh]);
      setSessions([fresh]);
      setCurrentSessionId(fresh.id);
    }
  }, []);

  useEffect(() => {
    if (currentSessionId) {
      const loadedMessages = StorageService.getMessages(currentSessionId);
      setMessages(loadedMessages);
      setStreamingText('');
    }
  }, [currentSessionId]);

  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages, streamingText]);

  const handleNewChat = () => {
    if (busy) return;
    const fresh: ChatSession = { id: 'session-' + Date.now(), title: 'New chat', createdAt: Date.now() };
    const updated = [fresh, ...sessions];
    StorageService.saveSessions(updated);
    setSessions(updated);
    setCurrentSessionId(fresh.id);
    setStatus('New chat started.');
  };

  const handleSendMessage = async () => {
    const prompt = input.trim();
    if (!prompt || !currentSessionId || busy) return;

    setInput('');
    setBusy(true);
    setStreamingText('');

    const userMsg: ChatMessage = {
      id: 'msg-' + Date.now() + '-u',
      sessionId: currentSessionId,
      role: 'user',
      content: prompt,
      createdAt: Date.now(),
    };
    StorageService.saveMessage(userMsg);
    setMessages(prev => [...prev, userMsg]);

    // Update session title if first message
    const currentSession = sessions.find(s => s.id === currentSessionId);
    if (currentSession && currentSession.title === 'New chat') {
      const newTitle = prompt.slice(0, 32) || 'New chat';
      const updatedSessions = sessions.map(s => s.id === currentSessionId ? { ...s, title: newTitle } : s);
      StorageService.saveSessions(updatedSessions);
      setSessions(updatedSessions);
    }

    try {
      const historyContext = messages.slice(-10).map(m => `${m.role === 'user' ? 'User' : 'RIDER AI'}: ${m.content}`).join('\n');
      const contextualPrompt = historyContext ? `Previous conversation:\n${historyContext}\n\nCurrent user: ${prompt}` : prompt;

      const answer = await callAiModel(contextualPrompt, (chunk) => {
        setStreamingText(prev => prev + chunk);
      });

      const assistantMsg: ChatMessage = {
        id: 'msg-' + Date.now() + '-a',
        sessionId: currentSessionId,
        role: 'assistant',
        content: answer,
        createdAt: Date.now(),
      };
      StorageService.saveMessage(assistantMsg);
      setMessages(prev => [...prev, assistantMsg]);
      setStatus('On-device reply complete.');
    } catch (err: any) {
      setStatus(err.message || 'AI generation failed.');
    } finally {
      setStreamingText('');
      setBusy(false);
    }
  };

  const handleSaveReply = (content: string) => {
    StorageService.saveItem({ type: 'chat', title: 'Chat reply', content });
    setStatus('AI reply saved to Saved Items.');
  };

  const handleCopy = (text: string, id: string) => {
    navigator.clipboard.writeText(text);
    setCopiedId(id);
    setTimeout(() => setCopiedId(null), 2000);
  };

  return (
    <div className="flex flex-col h-[calc(100vh-140px)] bg-white rounded-2xl border border-slate-200 shadow-sm overflow-hidden">
      {/* Top bar */}
      <div className="p-4 border-b border-slate-200 flex flex-wrap items-center justify-between gap-3 bg-slate-50">
        <div className="flex items-center gap-2">
          <button
            onClick={handleNewChat}
            disabled={busy}
            className="px-3 py-1.5 bg-white border border-slate-300 rounded-lg text-xs font-semibold text-slate-700 hover:bg-slate-100 flex items-center gap-1.5 shadow-xs transition-colors"
          >
            <Plus className="w-3.5 h-3.5" /> New chat
          </button>
          <button
            onClick={() => { setSessions(StorageService.getSessions()); setHistoryOpen(true); }}
            disabled={busy}
            className="px-3 py-1.5 bg-white border border-slate-300 rounded-lg text-xs font-semibold text-slate-700 hover:bg-slate-100 flex items-center gap-1.5 shadow-xs transition-colors"
          >
            <History className="w-3.5 h-3.5" /> History
          </button>
          <button
            onClick={() => { setSavedItems(StorageService.getSavedItems()); setSavedPickerOpen(true); }}
            disabled={busy}
            className="px-3 py-1.5 bg-indigo-50 border border-indigo-200 rounded-lg text-xs font-semibold text-indigo-700 hover:bg-indigo-100 flex items-center gap-1.5 transition-colors"
          >
            <Bookmark className="w-3.5 h-3.5" /> Insert saved work
          </button>
        </div>
        <div className="text-xs text-slate-500 font-medium">
          {status}
        </div>
      </div>

      {/* Messages area */}
      <div className="flex-1 overflow-y-auto p-4 space-y-4">
        {messages.length === 0 && !streamingText && (
          <div className="text-center py-16">
            <div className="w-12 h-12 bg-indigo-50 text-indigo-600 rounded-2xl mx-auto flex items-center justify-center font-bold text-xl mb-3">✦</div>
            <h3 className="font-semibold text-slate-800">Start a private chat</h3>
            <p className="text-slate-500 text-xs mt-1">Ask questions, translate, or brainstorm with your local model.</p>
          </div>
        )}

        {messages.map((msg) => {
          const isUser = msg.role === 'user';
          return (
            <div key={msg.id} className={`flex flex-col ${isUser ? 'items-end' : 'items-start'}`}>
              <div className={`max-w-2xl rounded-2xl p-4 shadow-xs ${isUser ? 'bg-indigo-600 text-white' : 'bg-slate-100 text-slate-800 border border-slate-200/60'}`}>
                <div className={`text-[10px] font-bold uppercase tracking-wider mb-1 ${isUser ? 'text-indigo-200' : 'text-slate-500'}`}>
                  {isUser ? 'You' : 'RIDER AI'}
                </div>
                <div className="text-sm whitespace-pre-wrap leading-relaxed">{msg.content}</div>
                <div className="mt-2 flex items-center gap-3 pt-2 border-t border-black/5">
                  <button
                    onClick={() => handleCopy(msg.content, msg.id)}
                    className={`text-xs flex items-center gap-1 font-medium ${isUser ? 'text-indigo-100 hover:text-white' : 'text-slate-600 hover:text-indigo-600'}`}
                  >
                    {copiedId === msg.id ? <Check className="w-3 h-3 text-emerald-500" /> : <Copy className="w-3 h-3" />}
                    {copiedId === msg.id ? 'Copied' : 'Copy'}
                  </button>
                  {!isUser && (
                    <button
                      onClick={() => handleSaveReply(msg.content)}
                      className="text-xs flex items-center gap-1 font-medium text-slate-600 hover:text-indigo-600"
                    >
                      <Bookmark className="w-3 h-3" /> Save reply
                    </button>
                  )}
                </div>
              </div>
            </div>
          );
        })}

        {streamingText && (
          <div className="flex flex-col items-start">
            <div className="max-w-2xl rounded-2xl p-4 bg-indigo-50 text-indigo-900 border border-indigo-100 shadow-xs">
              <div className="text-[10px] font-bold uppercase tracking-wider text-indigo-600 mb-1">RIDER AI (Generating…)</div>
              <div className="text-sm whitespace-pre-wrap leading-relaxed">{streamingText}</div>
            </div>
          </div>
        )}
        <div ref={messagesEndRef} />
      </div>

      {/* Input footer */}
      <div className="p-4 border-t border-slate-200 bg-slate-50">
        <form
          onSubmit={(e) => { e.preventDefault(); handleSendMessage(); }}
          className="flex items-center gap-2"
        >
          <input
            type="text"
            value={input}
            onChange={(e) => setInput(e.target.value)}
            placeholder="Marathi, Hindi or English madhye vichara…"
            disabled={busy}
            className="flex-1 px-4 py-3 bg-white border border-slate-300 rounded-xl text-sm focus:outline-none focus:border-indigo-500 focus:ring-2 focus:ring-indigo-100 shadow-xs"
          />
          <button
            type="submit"
            disabled={!input.trim() || busy}
            className="px-5 py-3 bg-indigo-600 text-white rounded-xl font-semibold text-sm hover:bg-indigo-700 disabled:opacity-50 disabled:cursor-not-allowed flex items-center gap-2 shadow-sm transition-colors"
          >
            <span>{busy ? 'Generating…' : 'Send'}</span>
            <Send className="w-4 h-4" />
          </button>
        </form>
      </div>

      {/* History modal */}
      {historyOpen && (
        <div className="fixed inset-0 bg-black/50 z-50 flex items-center justify-center p-4">
          <div className="bg-white rounded-2xl max-w-md w-full p-6 shadow-xl space-y-4">
            <h3 className="text-lg font-bold text-slate-900">Chat history</h3>
            <div className="max-h-64 overflow-y-auto space-y-2">
              {sessions.length === 0 && <p className="text-sm text-slate-500">No saved chats yet.</p>}
              {sessions.map(s => (
                <div key={s.id} className="flex items-center justify-between p-2 rounded-xl hover:bg-slate-50 border border-slate-200/80">
                  <button
                    onClick={() => { setCurrentSessionId(s.id); setHistoryOpen(false); }}
                    className="text-sm font-medium text-slate-800 text-left truncate flex-1 pr-2"
                  >
                    {s.title}
                  </button>
                  <button
                    onClick={() => {
                      StorageService.deleteSession(s.id);
                      const updated = StorageService.getSessions();
                      setSessions(updated);
                      if (currentSessionId === s.id && updated.length > 0) {
                        setCurrentSessionId(updated[0].id);
                      }
                    }}
                    className="text-slate-400 hover:text-red-600 p-1 rounded-lg"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
              ))}
            </div>
            <button
              onClick={() => setHistoryOpen(false)}
              className="w-full py-2.5 bg-slate-100 text-slate-700 rounded-xl font-semibold text-sm hover:bg-slate-200"
            >
              Close
            </button>
          </div>
        </div>
      )}

      {/* Saved items picker modal */}
      {savedPickerOpen && (
        <div className="fixed inset-0 bg-black/50 z-50 flex items-center justify-center p-4">
          <div className="bg-white rounded-2xl max-w-md w-full p-6 shadow-xl space-y-4">
            <h3 className="text-lg font-bold text-slate-900">Insert saved work into chat</h3>
            <div className="max-h-64 overflow-y-auto space-y-2">
              {savedItems.length === 0 && <p className="text-sm text-slate-500">No saved work items yet.</p>}
              {savedItems.map(item => (
                <div
                  key={item.id}
                  onClick={() => {
                    const excerpt = item.content.slice(0, 4000);
                    setInput(prev => prev ? prev + '\n\n' + excerpt : excerpt);
                    setSavedPickerOpen(false);
                  }}
                  className="p-3 rounded-xl hover:bg-indigo-50 border border-slate-200/80 cursor-pointer transition-colors"
                >
                  <div className="text-xs font-bold text-indigo-600 uppercase">{item.type}</div>
                  <div className="text-sm font-semibold text-slate-800 truncate mt-0.5">{item.title}</div>
                  <div className="text-xs text-slate-500 truncate mt-1">{item.content}</div>
                </div>
              ))}
            </div>
            <button
              onClick={() => setSavedPickerOpen(false)}
              className="w-full py-2.5 bg-slate-100 text-slate-700 rounded-xl font-semibold text-sm hover:bg-slate-200"
            >
              Close
            </button>
          </div>
        </div>
      )}
    </div>
  );
};
