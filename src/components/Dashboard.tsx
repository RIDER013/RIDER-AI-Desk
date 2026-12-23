import React from 'react';
import { MessageSquare, FileText, PenTool, Mic, Languages, Cpu, Bookmark, CheckSquare, Sparkles, ChevronRight } from 'lucide-react';

export interface DeskTool {
  id: string;
  title: string;
  subtitle: string;
  symbol: string;
  detail: string;
  icon: React.ReactNode;
}

export const deskTools: DeskTool[] = [
  { id: 'chat', title: 'AI Chat', subtitle: 'Ask, explore and think', symbol: '✦', detail: 'Chat privately with your on-device AI assistant.', icon: <MessageSquare className="w-6 h-6 text-indigo-600" /> },
  { id: 'document', title: 'Document AI', subtitle: 'Understand your files', symbol: '▤', detail: 'Import PDF or text documents, create summaries and ask questions about their content.', icon: <FileText className="w-6 h-6 text-indigo-600" /> },
  { id: 'writing', title: 'Writing Studio', subtitle: 'Write with more clarity', symbol: '✎', detail: 'Create and improve emails, messages, notes and other everyday writing.', icon: <PenTool className="w-6 h-6 text-indigo-600" /> },
  { id: 'voice', title: 'Voice Notes', subtitle: 'Capture spoken ideas', symbol: '◉', detail: 'Turn speech into organized notes and concise summaries.', icon: <Mic className="w-6 h-6 text-indigo-600" /> },
  { id: 'translator', title: 'Translator', subtitle: 'Translate your text', symbol: '文', detail: 'Translate text between supported languages with local processing where available.', icon: <Languages className="w-6 h-6 text-indigo-600" /> },
  { id: 'models', title: 'Local AI Models', subtitle: 'Manage on-device AI', symbol: '⬡', detail: 'Check device compatibility and manage supported local AI models.', icon: <Cpu className="w-6 h-6 text-indigo-600" /> },
  { id: 'saved', title: 'Saved Items', subtitle: 'Your saved work in one place', symbol: '▣', detail: 'Open, copy and delete saved drafts, voice notes and translations.', icon: <Bookmark className="w-6 h-6 text-indigo-600" /> },
  { id: 'tasks', title: 'Task Extractor', subtitle: 'Turn text into clear action items', symbol: '☑', detail: 'Extract tasks, owners and due dates from notes or pasted text using your local AI model.', icon: <CheckSquare className="w-6 h-6 text-indigo-600" /> },
];

interface DashboardProps {
  onSelectTool: (toolId: string) => void;
}

export const Dashboard: React.FC<DashboardProps> = ({ onSelectTool }) => {
  return (
    <div className="max-w-5xl mx-auto px-4 py-8">
      <div className="mb-8">
        <h1 className="text-3xl font-extrabold text-slate-900 tracking-tight">RIDER AI Desk</h1>
        <p className="text-slate-600 mt-1 text-base">Your private AI productivity workspace</p>
        
        <div className="mt-6 bg-gradient-to-r from-indigo-500 to-purple-600 rounded-2xl p-6 text-white shadow-lg flex items-center justify-between">
          <div>
            <h2 className="text-xl font-semibold">One desk. Many ways to create.</h2>
            <p className="text-indigo-100 text-sm mt-1">Choose a workspace to get started with complete privacy.</p>
          </div>
          <Sparkles className="w-12 h-12 text-indigo-200 hidden sm:block opacity-90" />
        </div>

        <h3 className="text-xs font-bold text-slate-500 tracking-wider uppercase mt-8 mb-4">Workspaces</h3>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        {deskTools.map((tool) => (
          <div
            key={tool.id}
            onClick={() => onSelectTool(tool.id)}
            className="bg-white rounded-2xl p-5 border border-slate-200 shadow-sm hover:shadow-md hover:border-indigo-300 transition-all cursor-pointer flex items-center group"
          >
            <div className="w-12 h-12 rounded-xl bg-slate-100 flex items-center justify-center shrink-0 group-hover:bg-indigo-50 transition-colors">
              {tool.icon}
            </div>
            <div className="ml-4 flex-1 min-w-0">
              <h4 className="font-semibold text-slate-900 text-base group-hover:text-indigo-600 transition-colors">{tool.title}</h4>
              <p className="text-slate-500 text-xs mt-0.5 truncate">{tool.subtitle}</p>
            </div>
            <ChevronRight className="w-5 h-5 text-slate-400 group-hover:text-indigo-600 group-hover:translate-x-0.5 transition-all shrink-0 ml-2" />
          </div>
        ))}
      </div>

      <div className="mt-12 text-center text-xs text-slate-400 font-medium">
        Privacy-first by design • RIDER
      </div>
    </div>
  );
};
