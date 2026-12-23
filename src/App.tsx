import React, { useState } from 'react';
import { Dashboard, deskTools } from './components/Dashboard';
import { ChatWorkspace } from './components/ChatWorkspace';
import { DocumentAiWorkspace } from './components/DocumentAiWorkspace';
import { WritingStudioWorkspace } from './components/WritingStudioWorkspace';
import { VoiceNotesWorkspace } from './components/VoiceNotesWorkspace';
import { TranslatorWorkspace } from './components/TranslatorWorkspace';
import { LocalModelsWorkspace } from './components/LocalModelsWorkspace';
import { SavedItemsWorkspace } from './components/SavedItemsWorkspace';
import { TaskExtractionWorkspace } from './components/TaskExtractionWorkspace';
import { ArrowLeft, Sparkles } from 'lucide-react';

export function App() {
  const [selectedToolId, setSelectedToolId] = useState<string | null>(null);

  const activeTool = deskTools.find(t => t.id === selectedToolId);

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900 flex flex-col font-sans">
      {/* Top Navbar */}
      <header className="bg-white border-b border-slate-200 sticky top-0 z-30 shadow-xs">
        <div className="max-w-6xl mx-auto px-4 h-16 flex items-center justify-between">
          <div className="flex items-center gap-3">
            {selectedToolId ? (
              <button
                onClick={() => setSelectedToolId(null)}
                className="p-2 hover:bg-slate-100 rounded-xl text-slate-600 transition-colors flex items-center gap-1.5 text-sm font-semibold"
              >
                <ArrowLeft className="w-4 h-4" />
                <span>Back to Desk</span>
              </button>
            ) : (
              <div className="flex items-center gap-2.5">
                <div className="w-9 h-9 bg-indigo-600 text-white rounded-xl flex items-center justify-center font-bold text-lg shadow-sm">
                  ✦
                </div>
                <div>
                  <span className="font-extrabold text-slate-900 tracking-tight text-base">RIDER AI Desk</span>
                  <span className="hidden sm:inline-block ml-2 px-2 py-0.5 bg-indigo-50 text-indigo-700 text-[10px] font-bold uppercase rounded-md tracking-wider">
                    Private AI Workspace
                  </span>
                </div>
              </div>
            )}
          </div>

          {activeTool && (
            <div className="flex items-center gap-2">
              <div className="w-7 h-7 bg-indigo-50 text-indigo-600 rounded-lg flex items-center justify-center font-bold text-sm">
                {activeTool.symbol}
              </div>
              <span className="font-bold text-slate-900 text-sm">{activeTool.title}</span>
            </div>
          )}

          <div className="flex items-center gap-2">
            <span className="text-xs text-slate-500 font-medium hidden md:inline">Secure & On-Device</span>
            <div className="w-2.5 h-2.5 rounded-full bg-emerald-500" title="Ready" />
          </div>
        </div>
      </header>

      {/* Main Content Area */}
      <main className="flex-1 max-w-6xl w-full mx-auto px-4 py-6">
        {!selectedToolId && <Dashboard onSelectTool={setSelectedToolId} />}

        {selectedToolId === 'chat' && <ChatWorkspace />}
        {selectedToolId === 'document' && <DocumentAiWorkspace />}
        {selectedToolId === 'writing' && <WritingStudioWorkspace />}
        {selectedToolId === 'voice' && <VoiceNotesWorkspace />}
        {selectedToolId === 'translator' && <TranslatorWorkspace />}
        {selectedToolId === 'models' && <LocalModelsWorkspace />}
        {selectedToolId === 'saved' && <SavedItemsWorkspace />}
        {selectedToolId === 'tasks' && <TaskExtractionWorkspace />}
      </main>
    </div>
  );
}

export default App;
