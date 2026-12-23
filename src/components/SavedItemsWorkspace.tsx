import React, { useState, useEffect } from 'react';
import { StorageService, SavedItem } from '../services/storageService';
import { Bookmark, Copy, Trash2, Check, ExternalLink } from 'lucide-react';

export const SavedItemsWorkspace: React.FC = () => {
  const [items, setItems] = useState<SavedItem[]>([]);
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [status, setStatus] = useState('Your saved chat replies, OCR text, imported documents, and drafts appear here.');
  const [copiedId, setCopiedId] = useState<string | null>(null);

  const refresh = () => {
    setItems(StorageService.getSavedItems());
  };

  useEffect(() => {
    refresh();
  }, []);

  const handleDelete = (id: string) => {
    StorageService.deleteSavedItem(id);
    refresh();
    if (selectedId === id) setSelectedId(null);
    setStatus('Item deleted.');
  };

  const handleDeleteAll = () => {
    StorageService.clearSavedItems();
    refresh();
    setSelectedId(null);
    setStatus('All saved items deleted.');
  };

  const handleCopy = (text: string, id: string) => {
    navigator.clipboard.writeText(text);
    setCopiedId(id);
    setTimeout(() => setCopiedId(null), 2000);
    setStatus('Copied to clipboard.');
  };

  return (
    <div className="max-w-4xl mx-auto space-y-6 pb-12">
      <div className="bg-white rounded-2xl p-6 border border-slate-200 shadow-sm space-y-6">
        <div className="flex items-center justify-between">
          <div>
            <h2 className="text-xl font-bold text-slate-900">Saved Items</h2>
            <p className="text-slate-600 text-sm mt-1">{status}</p>
          </div>
          {items.length > 0 && (
            <button
              onClick={handleDeleteAll}
              className="px-4 py-2 bg-red-50 text-red-600 hover:bg-red-100 rounded-xl text-xs font-semibold transition-colors flex items-center gap-1.5"
            >
              <Trash2 className="w-4 h-4" /> Delete all
            </button>
          )}
        </div>

        {items.length === 0 ? (
          <div className="text-center py-16">
            <Bookmark className="w-12 h-12 text-slate-300 mx-auto mb-3" />
            <h3 className="font-semibold text-slate-800">No saved items yet</h3>
            <p className="text-slate-500 text-xs mt-1">Save replies, OCR text, and summaries from any workspace.</p>
          </div>
        ) : (
          <div className="space-y-4">
            {items.map(item => {
              const isOpen = selectedId === item.id;
              return (
                <div key={item.id} className="bg-slate-50 rounded-xl p-5 border border-slate-200/80 space-y-3">
                  <div className="flex items-center justify-between">
                    <div className="flex items-center gap-2">
                      <span className="px-2.5 py-0.5 bg-indigo-100 text-indigo-700 text-[10px] font-bold uppercase rounded-md tracking-wider">
                        {item.type}
                      </span>
                      <span className="text-xs text-slate-500 font-medium">
                        {new Date(item.createdAt).toLocaleString()}
                      </span>
                    </div>
                  </div>

                  <h3 className="font-semibold text-slate-900 text-base">{item.title}</h3>

                  <p className={`text-sm text-slate-700 whitespace-pre-wrap leading-relaxed ${isOpen ? '' : 'line-clamp-3'}`}>
                    {item.content}
                  </p>

                  <div className="flex items-center justify-between pt-2 border-t border-slate-200/60">
                    <button
                      onClick={() => setSelectedId(isOpen ? null : item.id)}
                      className="text-xs font-semibold text-indigo-600 hover:text-indigo-700 flex items-center gap-1"
                    >
                      <ExternalLink className="w-3.5 h-3.5" />
                      {isOpen ? 'Show less' : 'Open full view'}
                    </button>

                    <div className="flex items-center gap-2">
                      <button
                        onClick={() => handleCopy(item.content, item.id)}
                        className="px-3 py-1.5 bg-white border border-slate-300 text-slate-700 rounded-lg text-xs font-medium hover:bg-slate-100 flex items-center gap-1 shadow-xs"
                      >
                        {copiedId === item.id ? <Check className="w-3.5 h-3.5 text-emerald-500" /> : <Copy className="w-3.5 h-3.5" />}
                        {copiedId === item.id ? 'Copied' : 'Copy'}
                      </button>
                      <button
                        onClick={() => handleDelete(item.id)}
                        className="px-3 py-1.5 bg-white border border-slate-300 text-red-600 rounded-lg text-xs font-medium hover:bg-red-50 flex items-center gap-1 shadow-xs"
                      >
                        <Trash2 className="w-3.5 h-3.5" /> Delete
                      </button>
                    </div>
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
};
