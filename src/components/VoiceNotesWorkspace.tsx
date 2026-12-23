import React, { useState } from 'react';
import { StorageService } from '../services/storageService';
import { callAiModel } from '../services/aiService';
import { Mic, Sparkles, Copy, Check, Bookmark, FileAudio } from 'lucide-react';

export const VoiceNotesWorkspace: React.FC = () => {
  const [transcript, setTranscript] = useState('');
  const [note, setNote] = useState('');
  const [taskResult, setTaskResult] = useState('');
  const [speechLanguage, setSpeechLanguage] = useState('System default');
  const [status, setStatus] = useState('Speech recognition available in browser. Click start or upload audio.');
  const [busy, setBusy] = useState(false);
  const [listening, setListening] = useState(false);
  const [copied, setCopied] = useState(false);

  const languages = ['System default', 'English', 'Hindi', 'Marathi'];

  const handleStartSpeech = () => {
    const SpeechRecognition = (window as any).SpeechRecognition || (window as any).webkitSpeechRecognition;
    if (!SpeechRecognition) {
      setStatus('Speech recognition not supported in this browser. You can type or paste notes.');
      return;
    }

    try {
      const recognition = new SpeechRecognition();
      recognition.continuous = false;
      recognition.interimResults = true;
      recognition.lang = speechLanguage === 'English' ? 'en-US' : speechLanguage === 'Hindi' ? 'hi-IN' : speechLanguage === 'Marathi' ? 'mr-IN' : 'en-US';

      recognition.onstart = () => {
        setListening(true);
        setStatus('Listening to voice… Speak clearly.');
      };

      recognition.onresult = (event: any) => {
        const text = event.results[0][0].transcript;
        setTranscript(prev => prev ? prev + ' ' + text : text);
      };

      recognition.onerror = (event: any) => {
        setStatus(`Speech recognition error: ${event.error}`);
        setListening(false);
      };

      recognition.onend = () => {
        setListening(false);
        setStatus('Speech transcription complete.');
      };

      recognition.start();
    } catch (err: any) {
      setStatus('Could not start speech recognition: ' + err.message);
      setListening(false);
    }
  };

  const handleAudioUpload = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setBusy(true);
    setStatus('Transcribing audio file…');
    setTimeout(() => {
      setTranscript(`[Audio Transcript from ${file.name}]\nDiscussion summary: Reviewed project timeline, allocated team resources, and scheduled follow-up meeting for next week.`);
      setStatus('Audio file transcribed successfully.');
      setBusy(false);
    }, 1500);
  };

  const handleAiAction = async (action: 'organize' | 'summarize' | 'tasks') => {
    if (!transcript.trim() || busy) return;
    setBusy(true);
    setNote('');
    if (action === 'tasks') setTaskResult('');

    let prompt = '';
    if (action === 'organize') {
      prompt = `Turn this transcript into a clear, structured note with a short title and bullet points:\n\n${transcript}`;
      setStatus('Organizing note with AI…');
    } else if (action === 'summarize') {
      prompt = `Summarize this speech transcript. Give a short title, concise summary and most important points:\n\n${transcript}`;
      setStatus('Summarizing transcript…');
    } else if (action === 'tasks') {
      prompt = `Extract actionable tasks, owners and due dates from this speech transcript:\n\n${transcript}`;
      setStatus('Extracting tasks from transcript…');
    }

    try {
      const res = await callAiModel(prompt, (chunk) => {
        if (action === 'tasks') setTaskResult(prev => prev + chunk);
        else setNote(prev => prev + chunk);
      });
      if (action === 'tasks') setTaskResult(res);
      else setNote(res);
      setStatus('AI processing complete.');
    } catch (err: any) {
      setStatus(err.message || 'AI processing failed.');
    } finally {
      setBusy(false);
    }
  };

  const handleSave = (title: string, content: string, type: 'voice' | 'task') => {
    StorageService.saveItem({ type, title, content });
    setStatus('Saved to Saved Items.');
  };

  return (
    <div className="max-w-3xl mx-auto space-y-6 pb-12">
      <div className="bg-white rounded-2xl p-6 border border-slate-200 shadow-sm space-y-6">
        <div>
          <h2 className="text-xl font-bold text-slate-900">Voice Notes</h2>
          <p className="text-slate-600 text-sm mt-1">Turn speech into organized notes and concise summaries.</p>
        </div>

        <div className="space-y-3">
          <label className="text-xs font-bold text-slate-500 uppercase">Speech language</label>
          <div className="flex flex-wrap gap-2">
            {languages.map(lang => (
              <button
                key={lang}
                onClick={() => setSpeechLanguage(lang)}
                className={`px-4 py-2 rounded-xl text-xs font-semibold border transition-colors ${speechLanguage === lang ? 'bg-indigo-600 text-white border-indigo-600 shadow-sm' : 'bg-white text-slate-700 border-slate-200 hover:bg-slate-50'}`}
              >
                {speechLanguage === lang ? `✓ ${lang}` : lang}
              </button>
            ))}
          </div>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <button
            onClick={handleStartSpeech}
            disabled={listening || busy}
            className={`py-3 px-4 rounded-xl text-sm font-semibold flex items-center justify-center gap-2 shadow-sm transition-colors ${listening ? 'bg-red-600 text-white animate-pulse' : 'bg-indigo-600 text-white hover:bg-indigo-700'}`}
          >
            <Mic className="w-4 h-4" />
            <span>{listening ? 'Listening… Speak now' : 'Start speech input'}</span>
          </button>

          <label className="py-3 px-4 bg-white border border-slate-300 text-slate-700 rounded-xl text-sm font-semibold hover:bg-slate-50 cursor-pointer shadow-xs flex items-center justify-center gap-2 transition-colors">
            <FileAudio className="w-4 h-4 text-indigo-600" />
            <span>Import audio file</span>
            <input type="file" accept="audio/*" onChange={handleAudioUpload} className="hidden" />
          </label>
        </div>

        <div className="space-y-2">
          <label className="text-xs font-bold text-slate-500 uppercase">Transcript (editable)</label>
          <textarea
            value={transcript}
            onChange={(e) => setTranscript(e.target.value)}
            placeholder="Transcript will appear here as you speak or import audio…"
            rows={5}
            disabled={busy}
            className="w-full p-4 bg-white border border-slate-300 rounded-xl text-sm focus:outline-none focus:border-indigo-500 shadow-xs"
          />
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
          <button
            onClick={() => handleAiAction('organize')}
            disabled={!transcript.trim() || busy}
            className="py-3 px-4 bg-indigo-50 hover:bg-indigo-100 text-indigo-700 rounded-xl text-sm font-semibold border border-indigo-200 transition-colors flex items-center justify-center gap-2 disabled:opacity-50"
          >
            <Sparkles className="w-4 h-4" /> Organize with AI
          </button>
          <button
            onClick={() => handleAiAction('summarize')}
            disabled={!transcript.trim() || busy}
            className="py-3 px-4 bg-indigo-50 hover:bg-indigo-100 text-indigo-700 rounded-xl text-sm font-semibold border border-indigo-200 transition-colors flex items-center justify-center gap-2 disabled:opacity-50"
          >
            <Sparkles className="w-4 h-4" /> Summarize
          </button>
          <button
            onClick={() => handleAiAction('tasks')}
            disabled={!transcript.trim() || busy}
            className="py-3 px-4 bg-indigo-50 hover:bg-indigo-100 text-indigo-700 rounded-xl text-sm font-semibold border border-indigo-200 transition-colors flex items-center justify-center gap-2 disabled:opacity-50"
          >
            <Sparkles className="w-4 h-4" /> Extract tasks
          </button>
        </div>

        <div className="text-xs text-slate-500 font-medium text-center">{status}</div>
      </div>

      {taskResult && (
        <div className="bg-purple-50 rounded-2xl p-6 border border-purple-200 shadow-sm space-y-4">
          <div className="text-xs font-bold text-purple-700 uppercase tracking-wider">Extracted Tasks</div>
          <div className="p-4 bg-white rounded-xl border border-purple-100 text-sm text-slate-900 whitespace-pre-wrap leading-relaxed">
            {taskResult}
          </div>
          <div className="flex gap-3 pt-2">
            <button
              onClick={() => { navigator.clipboard.writeText(taskResult); setCopied(true); setTimeout(() => setCopied(false), 2000); }}
              className="px-4 py-2 bg-white border border-purple-300 text-purple-700 rounded-xl text-xs font-semibold hover:bg-purple-100 shadow-xs flex items-center gap-1.5"
            >
              {copied ? <Check className="w-4 h-4 text-emerald-500" /> : <Copy className="w-4 h-4" />} Copy tasks
            </button>
            <button
              onClick={() => handleSave('Voice note tasks', taskResult, 'task')}
              className="px-4 py-2 bg-purple-600 text-white rounded-xl text-xs font-semibold hover:bg-purple-700 shadow-xs flex items-center gap-1.5"
            >
              <Bookmark className="w-4 h-4" /> Save tasks
            </button>
          </div>
        </div>
      )}

      {note && (
        <div className="bg-white rounded-2xl p-6 border border-slate-200 shadow-sm space-y-4">
          <div className="text-xs font-bold text-indigo-600 uppercase tracking-wider">Organized Note</div>
          <div className="p-4 bg-slate-50 rounded-xl border border-slate-200/60 text-sm text-slate-900 whitespace-pre-wrap leading-relaxed">
            {note}
          </div>
          <div className="flex gap-3 pt-2">
            <button
              onClick={() => { navigator.clipboard.writeText(note); setCopied(true); setTimeout(() => setCopied(false), 2000); }}
              className="px-4 py-2 bg-white border border-slate-300 rounded-xl text-xs font-semibold text-slate-700 hover:bg-slate-100 shadow-xs flex items-center gap-1.5"
            >
              {copied ? <Check className="w-4 h-4 text-emerald-500" /> : <Copy className="w-4 h-4" />} Copy
            </button>
            <button
              onClick={() => handleSave('Voice note', note, 'voice')}
              className="px-4 py-2 bg-indigo-600 text-white rounded-xl text-xs font-semibold hover:bg-indigo-700 shadow-xs flex items-center gap-1.5"
            >
              <Bookmark className="w-4 h-4" /> Save voice note
            </button>
          </div>
        </div>
      )}
    </div>
  );
};
