import React, { useMemo, useState } from 'react';
import { Check, Copy, FileCode2, FileJson, FileText, Search, Workflow } from 'lucide-react';
import { MOD_FILES, type ModFileEntry } from '../data/modFiles';

export const SourceExplorer: React.FC = () => {
  const [selectedPath, setSelectedPath] = useState<string>(MOD_FILES[0]?.path ?? '');
  const [query, setQuery] = useState('');
  const [categoryFilter, setCategoryFilter] = useState<'all' | ModFileEntry['category']>('all');
  const [copied, setCopied] = useState(false);

  const filteredFiles = useMemo(() => {
    const q = query.trim().toLowerCase();
    return MOD_FILES.filter((f) => {
      if (categoryFilter !== 'all' && f.category !== categoryFilter) return false;
      if (q && !f.path.toLowerCase().includes(q)) return false;
      return true;
    });
  }, [query, categoryFilter]);

  const activeFile = useMemo(
    () => MOD_FILES.find((f) => f.path === selectedPath) ?? filteredFiles[0] ?? MOD_FILES[0],
    [selectedPath, filteredFiles]
  );

  const handleCopy = async () => {
    if (!activeFile) return;
    await navigator.clipboard.writeText(activeFile.content);
    setCopied(true);
    setTimeout(() => setCopied(false), 1800);
  };

  const renderIcon = (category: ModFileEntry['category']) => {
    if (category === 'workflow') return <Workflow className="w-3.5 h-3.5 text-[#FF5500] shrink-0" />;
    if (category === 'resources') return <FileJson className="w-3.5 h-3.5 text-[#A0A0AA] shrink-0" />;
    if (category === 'java') return <FileCode2 className="w-3.5 h-3.5 text-[#FF7A33] shrink-0" />;
    return <FileText className="w-3.5 h-3.5 text-[#A0A0AA] shrink-0" />;
  };

  const lines = useMemo(() => (activeFile ? activeFile.content.split('\n') : []), [activeFile]);

  return (
    <div className="border border-[#2A2A32] bg-[#121216] grid grid-cols-1 lg:grid-cols-[290px_1fr] min-h-[600px]">
      {/* Left Sidebar File Tree */}
      <aside className="border-b lg:border-b-0 lg:border-r border-[#2A2A32] flex flex-col bg-[#0E0E12]">
        <div className="p-3 border-b border-[#2A2A32] space-y-2.5">
          <div className="relative">
            <Search className="w-3.5 h-3.5 text-[#A0A0AA] absolute left-2.5 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Filter mod files..."
              className="w-full h-8 pl-8 pr-2.5 bg-[#14141A] border border-[#2A2A32] focus:border-[#FF5500] focus:outline-none text-xs text-white placeholder:text-[#72727E]"
            />
          </div>
          <div className="flex items-center gap-1">
            {(
              [
                ['all', 'All'],
                ['build', 'Build'],
                ['resources', 'Res'],
                ['java', 'Java'],
              ] as const
            ).map(([cat, label]) => (
              <button
                key={cat}
                onClick={() => setCategoryFilter(cat)}
                className={`flex-1 py-1 text-[11px] font-medium transition-colors cursor-pointer ${
                  categoryFilter === cat
                    ? 'bg-[#FF5500] text-white'
                    : 'bg-[#14141A] text-[#A0A0AA] hover:text-white'
                }`}
              >
                {label}
              </button>
            ))}
          </div>
        </div>

        <div className="flex-1 overflow-y-auto max-h-[540px] py-1">
          {filteredFiles.length === 0 ? (
            <div className="p-4 text-xs text-[#A0A0AA] text-center">No files match &ldquo;{query}&rdquo;</div>
          ) : (
            filteredFiles.map((file) => {
              const isSelected = activeFile?.path === file.path;
              const shortLabel = file.path.replace(/^src\/main\/java\/com\/fireclient\//, 'com.fireclient/');
              return (
                <button
                  key={file.path}
                  onClick={() => setSelectedPath(file.path)}
                  className={`w-full px-3 py-2 text-left flex items-center gap-2 text-xs transition-colors cursor-pointer ${
                    isSelected
                      ? 'bg-[#1E1918] text-white border-r-2 border-[#FF5500]'
                      : 'text-[#A0A0AA] hover:text-white hover:bg-[#16161D]'
                  }`}
                >
                  {renderIcon(file.category)}
                  <span className="truncate font-mono text-[11px]">{shortLabel}</span>
                </button>
              );
            })
          )}
        </div>
      </aside>

      {/* Right Code Viewer */}
      <div className="flex flex-col min-w-0">
        {activeFile && (
          <>
            <div className="h-11 px-4 border-b border-[#2A2A32] bg-[#14141A] flex items-center justify-between gap-4">
              <div className="flex items-center gap-2.5 min-w-0">
                <span className="font-mono text-xs text-white truncate">{activeFile.path}</span>
                <span className="text-xs text-[#72727E] font-mono tabular-nums shrink-0">
                  {activeFile.lines} lines
                </span>
              </div>
              <button
                onClick={handleCopy}
                className="inline-flex items-center gap-1.5 px-3 h-7 text-xs bg-[#18181F] hover:bg-[#22222C] border border-[#2A2A32] hover:border-[#FF5500] text-white transition-colors cursor-pointer shrink-0"
              >
                {copied ? <Check className="w-3.5 h-3.5 text-[#FF5500]" /> : <Copy className="w-3.5 h-3.5" />}
                <span>{copied ? 'Copied' : 'Copy File'}</span>
              </button>
            </div>

            <div className="flex-1 overflow-auto max-h-[560px] p-4 bg-[#0C0C10]">
              <pre className="font-mono text-xs leading-5 text-[#E2E2EA]">
                {lines.map((line, i) => (
                  <div key={i} className="grid grid-cols-[44px_1fr] hover:bg-[#16161E]">
                    <span className="text-right pr-4 text-[#525260] select-none tabular-nums">
                      {i + 1}
                    </span>
                    <span className="whitespace-pre">{line || ' '}</span>
                  </div>
                ))}
              </pre>
            </div>
          </>
        )}
      </div>
    </div>
  );
};
