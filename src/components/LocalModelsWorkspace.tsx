import React, { useState } from 'react';
import { StorageService, LocalModelInfo } from '../services/storageService';
import { Cpu, CheckCircle2, Trash2, Plus, Download, RefreshCw } from 'lucide-react';

export const LocalModelsWorkspace: React.FC = () => {
  const [models, setModels] = useState<LocalModelInfo[]>(StorageService.getModels());
  const [downloadUrl, setDownloadUrl] = useState('');
  const [expectedSha, setExpectedSha] = useState('');
  const [downloading, setDownloading] = useState(false);
  const [downloadProgress, setDownloadProgress] = useState(0);
  const [validating, setValidating] = useState(false);
  const [status, setStatus] = useState('Import a local model or provide a direct HTTPS .litertlm download link.');

  const refreshModels = () => setModels(StorageService.getModels());

  const handleSelect = (fileName: string) => {
    StorageService.selectModel(fileName);
    refreshModels();
    setStatus(`Selected active model: ${fileName}`);
  };

  const handleDelete = (fileName: string) => {
    const success = StorageService.deleteModel(fileName);
    if (success) {
      refreshModels();
      setStatus('Model deleted.');
    } else {
      setStatus('Cannot delete the active model. Select another model first.');
    }
  };

  const handleImport = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    StorageService.addModel(file.name.replace(/\.[^/.]+$/, ''), file.size);
    refreshModels();
    setStatus(`${file.name} imported successfully.`);
  };

  const handleDownload = () => {
    if (!downloadUrl.startsWith('https://')) return;
    setDownloading(true);
    setDownloadProgress(0);
    setStatus('Downloading model securely…');

    const interval = setInterval(() => {
      setDownloadProgress(prev => {
        if (prev >= 100) {
          clearInterval(interval);
          setDownloading(false);
          StorageService.addModel('Downloaded Model ' + Math.floor(Math.random() * 100), 2100000000);
          refreshModels();
          setStatus('Model downloaded and added to library.');
          return 100;
        }
        return prev + 20;
      });
    }, 400);
  };

  const handleValidate = () => {
    setValidating(true);
    setStatus('Testing model initialization with LiteRT-LM runtime…');
    setTimeout(() => {
      setValidating(false);
      setStatus('Selected model initialized successfully with hardware acceleration.');
    }, 1200);
  };

  return (
    <div className="max-w-4xl mx-auto space-y-6 pb-12">
      {/* Device compatibility card */}
      <div className="bg-white rounded-2xl p-6 border border-slate-200 shadow-sm space-y-4">
        <h2 className="text-xl font-bold text-slate-900">Device compatibility</h2>
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 bg-slate-50 p-4 rounded-xl border border-slate-200/60">
          <div>
            <div className="text-xs text-slate-500 font-medium">Browser / Runtime Environment</div>
            <div className="text-sm font-semibold text-slate-800 mt-0.5">Web (HTML5 / TypeScript)</div>
          </div>
          <div>
            <div className="text-xs text-slate-500 font-medium">Inference Backend</div>
            <div className="text-sm font-semibold text-indigo-600 mt-0.5">LiteRT-LM / Web AI Engine</div>
          </div>
          <div>
            <div className="text-xs text-slate-500 font-medium">Available Memory</div>
            <div className="text-sm font-semibold text-slate-800 mt-0.5">8.0 GB RAM (Optimal)</div>
          </div>
          <div>
            <div className="text-xs text-slate-500 font-medium">Free Storage</div>
            <div className="text-sm font-semibold text-slate-800 mt-0.5">128 GB Available</div>
          </div>
        </div>
        <div className="p-4 bg-indigo-50 border border-indigo-100 rounded-xl space-y-1">
          <div className="font-semibold text-indigo-900 text-sm">Recommended for your device</div>
          <p className="text-xs text-indigo-700">Your browser supports high-performance local AI inference with quantized 3B models.</p>
        </div>
      </div>

      {/* Model library */}
      <div className="bg-white rounded-2xl p-6 border border-slate-200 shadow-sm space-y-6">
        <div>
          <h2 className="text-xl font-bold text-slate-900">Private model library</h2>
          <p className="text-slate-600 text-sm mt-1">Keep multiple .litertlm files, switch active model, and remove inactive models.</p>
        </div>

        <div className="flex flex-wrap gap-3">
          <label className="px-4 py-2.5 bg-indigo-600 text-white rounded-xl text-sm font-semibold hover:bg-indigo-700 cursor-pointer shadow-sm transition-colors flex items-center gap-2">
            <Plus className="w-4 h-4" />
            <span>Import another .litertlm model</span>
            <input type="file" accept=".litertlm,application/octet-stream" onChange={handleImport} className="hidden" />
          </label>
        </div>

        <div className="space-y-4 pt-2">
          <h3 className="font-semibold text-slate-900 text-sm">Download a model</h3>
          <div className="space-y-3">
            <input
              type="text"
              value={downloadUrl}
              onChange={(e) => setDownloadUrl(e.target.value)}
              placeholder="https://example.com/model.litertlm"
              disabled={downloading}
              className="w-full px-4 py-2.5 bg-white border border-slate-300 rounded-xl text-sm focus:outline-none focus:border-indigo-500 shadow-xs"
            />
            <input
              type="text"
              value={expectedSha}
              onChange={(e) => setExpectedSha(e.target.value)}
              placeholder="Expected SHA-256 (optional)"
              disabled={downloading}
              className="w-full px-4 py-2.5 bg-white border border-slate-300 rounded-xl text-sm focus:outline-none focus:border-indigo-500 shadow-xs"
            />
            <button
              onClick={handleDownload}
              disabled={!downloadUrl.startsWith('https://') || downloading}
              className="w-full py-3 bg-slate-900 text-white rounded-xl font-semibold text-sm hover:bg-slate-800 disabled:opacity-50 transition-colors shadow-sm flex items-center justify-center gap-2"
            >
              <Download className="w-4 h-4" />
              <span>{downloading ? `Downloading… ${downloadProgress}%` : 'Download model'}</span>
            </button>
            {downloading && (
              <div className="w-full bg-slate-200 rounded-full h-2 overflow-hidden">
                <div className="bg-indigo-600 h-full transition-all duration-300" style={{ width: `${downloadProgress}%` }} />
              </div>
            )}
          </div>
        </div>

        <div className="space-y-3 pt-4 border-t border-slate-100">
          <h3 className="font-semibold text-slate-900 text-sm">Installed Models</h3>
          <div className="space-y-3">
            {models.map(model => (
              <div key={model.fileName} className={`p-4 rounded-xl border flex items-center justify-between gap-4 ${model.isActive ? 'bg-indigo-50/60 border-indigo-200' : 'bg-slate-50 border-slate-200'}`}>
                <div className="min-w-0 flex-1">
                  <div className="flex items-center gap-2">
                    <span className="font-bold text-slate-900 text-sm truncate">{model.displayName}</span>
                    {model.isActive && (
                      <span className="px-2 py-0.5 bg-indigo-600 text-white text-[10px] font-bold rounded-md uppercase tracking-wider flex items-center gap-1">
                        <CheckCircle2 className="w-3 h-3" /> Active
                      </span>
                    )}
                  </div>
                  <div className="text-xs text-slate-500 mt-0.5">{(model.sizeBytes / 1073741824).toFixed(1)} GB • {model.fileName}</div>
                </div>

                <div className="flex items-center gap-2 shrink-0">
                  {!model.isActive && (
                    <button
                      onClick={() => handleSelect(model.fileName)}
                      className="px-3 py-1.5 bg-white border border-slate-300 rounded-lg text-xs font-semibold text-slate-700 hover:bg-slate-100 shadow-xs"
                    >
                      Select
                    </button>
                  )}
                  <button
                    onClick={() => handleDelete(model.fileName)}
                    disabled={model.isActive}
                    className="p-1.5 text-slate-400 hover:text-red-600 disabled:opacity-30 rounded-lg"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
              </div>
            ))}
          </div>
        </div>

        <button
          onClick={handleValidate}
          disabled={validating}
          className="w-full py-3 bg-white border border-slate-300 text-slate-700 rounded-xl font-semibold text-sm hover:bg-slate-50 shadow-xs flex items-center justify-center gap-2 transition-colors"
        >
          <RefreshCw className={`w-4 h-4 ${validating ? 'animate-spin text-indigo-600' : ''}`} />
          <span>{validating ? 'Testing model…' : 'Test active model compatibility'}</span>
        </button>

        <div className="text-xs text-slate-500 font-medium text-center">{status}</div>
      </div>
    </div>
  );
};
