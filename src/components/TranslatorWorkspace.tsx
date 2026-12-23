import React, { useState } from 'react';
import { StorageService } from '../services/storageService';
import { callAiModel } from '../services/aiService';
import { Languages, Sparkles, Copy, Check, Bookmark } from 'lucide-react';

export const TranslatorWorkspace: React.FC = () => {
  const [source, setSource] = useState('Auto-detect');
  const [target, setTarget] = useState('English');
  const [input, setInput] = useState('');
  const [result, setResult] = useState('');
  const [status, setStatus] = useState('Translation uses your installed local AI model.');
  const [busy, setBusy] = useState(false);
  const [copied, setCopied] = useState(false);

  const sourceLanguages = ['Auto-detect', 'English', 'Hindi', 'Marathi'];
  const targetLanguages = ['English', 'Hindi', 'Marathi'];

  const handleTranslate = async () => {
    if (!input.trim() || busy || source === target) return;
    setBusy(true);
    setResult('');
    setStatus('Translating text on device…');

    const prompt = `Translate the following text from ${source} into ${target}. Preserve meaning, tone and formatting. Return only the translation. If source is Auto-detect, identify it yourself.\n\n${input}`;

    try {
      const res = await callAiModel(prompt, (chunk) => setResult(prev => prev + chunk));
      setResult(res);
      setStatus('Translation completed on device.');
    } catch (err: any) {
      setStatus(err.message || 'Translation failed.');
    } finally {
      setBusy(false);
    }
  };

  const handleSave = () => {
    StorageService.saveItem({ type: 'translation', title: `${source} to ${target}`, content: result });
    setStatus('Translation saved on this device.');
  };

  return (
    <div className="max-w-3xl mx-auto space-y-6 pb-12">
      <div className="bg-white rounded-2xl p-6 border border-slate-200 shadow-sm space-y-6">
        <div>
          <h2 className="text-xl font-bold text-slate-900">Translator</h2>
          <p className="text-slate-600 text-sm mt-1">Translate text between supported languages with local processing.</p>
        </div>

        <div className="space-y-3">
          <label className="text-xs font-bold text-slate-500 uppercase">Source language: {source}</label>
          <div className="flex flex-wrap gap-2">
            {sourceLanguages.map(lang => (
              <button
                key={lang}
                onClick={() => setSource(lang)}
                className={`px-4 py-2 rounded-xl text-xs font-semibold border transition-colors ${source === lang ? 'bg-indigo-600 text-white border-indigo-600 shadow-sm' : 'bg-white text-slate-700 border-slate-200 hover:bg-slate-50'}`}
              >
                {source === lang ? `✓ ${lang}` : lang}
              </button>
            ))}
          </div>
        </div>

        <div className="space-y-3">
          <label className="text-xs font-bold text-slate-500 uppercase">Translate into: {target}</label>
          <div className="flex flex-wrap gap-2">
            {targetLanguages.map(lang => (
              <button
                key={lang}
                onClick={() => setTarget(lang)}
                className={`px-4 py-2 rounded-xl text-xs font-semibold border transition-colors ${target === lang ? 'bg-indigo-600 text-white border-indigo-600 shadow-sm' : 'bg-white text-slate-700 border-slate-200 hover:bg-slate-50'}`}
              >
                {target === lang ? `✓ ${lang}` : lang}
              </button>
            ))}
          </div>
        </div>

        <div className="space-y-2">
          <label className="text-xs font-bold text-slate-500 uppercase">Enter text to translate</label>
          <textarea
            value={input}
            onChange={(e) => setInput(e.target.value)}
            placeholder="Type or paste text here…"
            rows={5}
            disabled={busy}
            className="w-full p-4 bg-white border border-slate-300 rounded-xl text-sm focus:outline-none focus:border-indigo-500 shadow-xs"
          />
        </div>

        <button
          onClick={handleTranslate}
          disabled={!input.trim() || busy || source === target}
          className="w-full py-3.5 bg-indigo-600 text-white rounded-xl font-semibold text-sm hover:bg-indigo-700 disabled:opacity-50 transition-colors shadow-sm flex items-center justify-center gap-2"
        >
          <Sparkles className="w-4 h-4" />
          <span>{busy ? 'Translating…' : 'Translate'}</span>
        </button>

        <div className="text-xs text-slate-500 font-medium text-center">{status}</div>
      </div>

      {result && (
        <div className="bg-white rounded-2xl p-6 border border-slate-200 shadow-sm space-y-4">
          <div className="text-xs font-bold text-indigo-600 uppercase tracking-wider">Translation Result</div>
          <div className="p-4 bg-slate-50 rounded-xl border border-slate-200/60 text-sm text-slate-900 whitespace-pre-wrap leading-relaxed font-medium">
            {result}
          </div>
          <div className="flex gap-3 pt-2">
            <button
              onClick={() => { navigator.clipboard.writeText(result); setCopied(true); setTimeout(() => setCopied(false), 2000); }}
              className="px-4 py-2 bg-white border border-slate-300 rounded-xl text-xs font-semibold text-slate-700 hover:bg-slate-100 shadow-xs flex items-center gap-1.5"
            >
              {copied ? <Check className="w-4 h-4 text-emerald-500" /> : <Copy className="w-4 h-4" />} Copy
            </button>
            <button
              onClick={handleSave}
              className="px-4 py-2 bg-indigo-600 text-white rounded-xl text-xs font-semibold hover:bg-indigo-700 shadow-xs flex items-center gap-1.5"
            >
              <Bookmark className="w-4 h-4" /> Save translation
            </button>
          </div>
        </div>
      )}
    </div>
  );
};
