import React, { useState } from 'react';
import { StorageService } from '../services/storageService';
import { callAiModel } from '../services/aiService';
import { CheckSquare, Sparkles, Copy, Check, Bookmark } from 'lucide-react';

export const TaskExtractionWorkspace: React.FC = () => {
  const [source, setSource] = useState('');
  const [result, setResult] = useState('');
  const [status, setStatus] = useState('Paste notes, meeting minutes or document text to find actionable tasks.');
  const [busy, setBusy] = useState(false);
  const [copied, setCopied] = useState(false);

  const handleExtract = async () => {
    if (!source.trim() || busy) return;
    setBusy(true);
    setResult('');
    setStatus('Extracting tasks with local AI…');

    const prompt = `Extract all actionable tasks, owners, and due dates from the following source text. Format as a clean checklist with Markdown:\n\n${source}`;

    try {
      const res = await callAiModel(prompt, (chunk) => setResult(prev => prev + chunk));
      setResult(res);
      setStatus('Task extraction complete. Verify owners and dates against the source.');
    } catch (err: any) {
      setStatus(err.message || 'Task extraction failed.');
    } finally {
      setBusy(false);
    }
  };

  const handleSave = () => {
    StorageService.saveItem({ type: 'task', title: 'Extracted tasks', content: result });
    setStatus('Tasks saved on this device.');
  };

  return (
    <div className="max-w-3xl mx-auto space-y-6 pb-12">
      <div className="bg-white rounded-2xl p-6 border border-slate-200 shadow-sm space-y-6">
        <div>
          <h2 className="text-xl font-bold text-slate-900">Task Extractor</h2>
          <p className="text-slate-600 text-sm mt-1">Extract tasks, owners and due dates from notes or pasted text using your local AI model.</p>
        </div>

        <div className="space-y-2">
          <label className="text-xs font-bold text-slate-500 uppercase">Source text</label>
          <textarea
            value={source}
            onChange={(e) => setSource(e.target.value)}
            placeholder="Paste meeting notes, plans, messages or requirements…"
            rows={6}
            disabled={busy}
            className="w-full p-4 bg-white border border-slate-300 rounded-xl text-sm focus:outline-none focus:border-indigo-500 shadow-xs"
          />
        </div>

        <button
          onClick={handleExtract}
          disabled={!source.trim() || busy}
          className="w-full py-3.5 bg-indigo-600 text-white rounded-xl font-semibold text-sm hover:bg-indigo-700 disabled:opacity-50 transition-colors shadow-sm flex items-center justify-center gap-2"
        >
          <Sparkles className="w-4 h-4" />
          <span>{busy ? 'Extracting…' : 'Extract tasks'}</span>
        </button>

        <div className="text-xs text-slate-500 font-medium text-center">{status}</div>
      </div>

      {result && (
        <div className="bg-purple-50 rounded-2xl p-6 border border-purple-200 shadow-sm space-y-4">
          <div className="text-xs font-bold text-purple-700 uppercase tracking-wider flex items-center gap-1.5">
            <CheckSquare className="w-4 h-4" /> Extracted Tasks
          </div>
          <div className="p-4 bg-white rounded-xl border border-purple-100 text-sm text-slate-900 whitespace-pre-wrap leading-relaxed">
            {result}
          </div>
          <div className="flex gap-3 pt-2">
            <button
              onClick={() => { navigator.clipboard.writeText(result); setCopied(true); setTimeout(() => setCopied(false), 2000); }}
              className="px-4 py-2 bg-white border border-purple-300 text-purple-700 rounded-xl text-xs font-semibold hover:bg-purple-100 shadow-xs flex items-center gap-1.5"
            >
              {copied ? <Check className="w-4 h-4 text-emerald-500" /> : <Copy className="w-4 h-4" />} Copy
            </button>
            <button
              onClick={handleSave}
              className="px-4 py-2 bg-purple-600 text-white rounded-xl text-xs font-semibold hover:bg-purple-700 shadow-xs flex items-center gap-1.5"
            >
              <Bookmark className="w-4 h-4" /> Save tasks
            </button>
          </div>
        </div>
      )}
    </div>
  );
};
