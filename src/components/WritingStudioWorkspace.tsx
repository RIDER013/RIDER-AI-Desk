import React, { useState } from 'react';
import { StorageService } from '../services/storageService';
import { callAiModel } from '../services/aiService';
import { PenTool, Sparkles, Copy, Check, Bookmark } from 'lucide-react';

export const WritingStudioWorkspace: React.FC = () => {
  const [task, setTask] = useState('Draft an email');
  const [outputLanguage, setOutputLanguage] = useState('Same as input');
  const [input, setInput] = useState('');
  const [result, setResult] = useState('');
  const [status, setStatus] = useState('Uses the installed on-device AI model.');
  const [busy, setBusy] = useState(false);
  const [copied, setCopied] = useState(false);

  const tasksList = ['Draft an email', 'Draft a message', 'Improve text', 'Grammar check', 'Make it shorter'];
  const languagesList = ['Same as input', 'English', 'Hindi', 'Marathi'];

  const handleGenerate = async () => {
    if (!input.trim() || busy) return;
    setBusy(true);
    setResult('');
    setStatus('Generating draft with local AI…');

    const taskPrompt = 
      task === 'Draft an email' ? 'Write a clear, polite email based on these instructions. Do not invent facts.' :
      task === 'Draft a message' ? 'Write a natural, concise message based on these instructions. Do not invent facts.' :
      task === 'Improve text' ? 'Improve clarity and flow while preserving the original meaning.' :
      task === 'Grammar check' ? 'Correct grammar and spelling, preserving meaning. Briefly list important corrections.' :
      'Make this text concise while preserving all important information.';

    const langPrompt = outputLanguage === 'Same as input' ? "Use the same language as the input." : `Write the result in ${outputLanguage}.`;
    const prompt = `${langPrompt}\n\n${taskPrompt}\n\n${input}`;

    try {
      const res = await callAiModel(prompt, (chunk) => setResult(prev => prev + chunk));
      setResult(res);
      setStatus('Completed on device.');
    } catch (err: any) {
      setStatus(err.message || 'Generation failed.');
    } finally {
      setBusy(false);
    }
  };

  const handleSave = () => {
    StorageService.saveItem({ type: 'writing', title: task, content: result });
    setStatus('Draft saved on this device.');
  };

  return (
    <div className="max-w-3xl mx-auto space-y-6 pb-12">
      <div className="bg-white rounded-2xl p-6 border border-slate-200 shadow-sm space-y-6">
        <div>
          <h2 className="text-xl font-bold text-slate-900">Writing Studio</h2>
          <p className="text-slate-600 text-sm mt-1">Choose a writing task and describe what you need.</p>
        </div>

        <div className="space-y-3">
          <label className="text-xs font-bold text-slate-500 uppercase">Writing task</label>
          <div className="flex flex-wrap gap-2">
            {tasksList.map(t => (
              <button
                key={t}
                onClick={() => setTask(t)}
                className={`px-4 py-2 rounded-xl text-xs font-semibold border transition-colors ${task === t ? 'bg-indigo-600 text-white border-indigo-600 shadow-sm' : 'bg-white text-slate-700 border-slate-200 hover:bg-slate-50'}`}
              >
                {task === t ? `✓ ${t}` : t}
              </button>
            ))}
          </div>
        </div>

        <div className="space-y-3">
          <label className="text-xs font-bold text-slate-500 uppercase">Output language</label>
          <div className="flex flex-wrap gap-2">
            {languagesList.map(l => (
              <button
                key={l}
                onClick={() => setOutputLanguage(l)}
                className={`px-4 py-2 rounded-xl text-xs font-semibold border transition-colors ${outputLanguage === l ? 'bg-indigo-600 text-white border-indigo-600 shadow-sm' : 'bg-white text-slate-700 border-slate-200 hover:bg-slate-50'}`}
              >
                {outputLanguage === l ? `✓ ${l}` : l}
              </button>
            ))}
          </div>
        </div>

        <div className="space-y-2">
          <label className="text-xs font-bold text-slate-500 uppercase">Your text or instructions</label>
          <textarea
            value={input}
            onChange={(e) => setInput(e.target.value)}
            placeholder="Type your notes, bullet points or prompt here…"
            rows={5}
            disabled={busy}
            className="w-full p-4 bg-white border border-slate-300 rounded-xl text-sm focus:outline-none focus:border-indigo-500 shadow-xs"
          />
        </div>

        <button
          onClick={handleGenerate}
          disabled={!input.trim() || busy}
          className="w-full py-3.5 bg-indigo-600 text-white rounded-xl font-semibold text-sm hover:bg-indigo-700 disabled:opacity-50 transition-colors shadow-sm flex items-center justify-center gap-2"
        >
          <Sparkles className="w-4 h-4" />
          <span>{busy ? 'Working…' : 'Generate'}</span>
        </button>

        <div className="text-xs text-slate-500 font-medium text-center">{status}</div>
      </div>

      {result && (
        <div className="bg-white rounded-2xl p-6 border border-slate-200 shadow-sm space-y-4">
          <div className="text-xs font-bold text-indigo-600 uppercase tracking-wider">Result</div>
          <div className="p-4 bg-slate-50 rounded-xl border border-slate-200/60 text-sm text-slate-900 whitespace-pre-wrap leading-relaxed">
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
              <Bookmark className="w-4 h-4" /> Save draft
            </button>
          </div>
        </div>
      )}
    </div>
  );
};
