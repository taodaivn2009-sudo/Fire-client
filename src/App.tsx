import React, { useState } from 'react';
import { Download } from 'lucide-react';
import { FireClientPreview } from './components/FireClientPreview';
import { SourceExplorer } from './components/SourceExplorer';
import { BuildGuide } from './components/BuildGuide';
import { downloadModZip, MOD_FILES } from './data/modFiles';

type TabId = 'preview' | 'source' | 'pipeline';

export default function App() {
  const [activeTab, setActiveTab] = useState<TabId>('preview');
  const [downloading, setDownloading] = useState(false);

  const handleDownload = async () => {
    setDownloading(true);
    try {
      await downloadModZip();
    } finally {
      setDownloading(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#0B0B0F] text-white flex flex-col">
      {/* 3-Zone Top Bar Contract */}
      <header className="sticky top-0 z-30 bg-[#0B0B0F]/95 backdrop-blur border-b border-[#2A2A32]">
        <div className="max-w-[1280px] mx-auto px-6 h-16 flex items-center justify-between gap-8">
          <a
            href="#top"
            onClick={(e) => {
              e.preventDefault();
              setActiveTab('preview');
            }}
            className="font-display text-lg font-bold tracking-wider text-white whitespace-nowrap shrink-0"
          >
            FIRECLIENT
          </a>

          <nav className="flex items-center gap-6 text-sm font-medium">
            {(
              [
                ['preview', 'Interactive Preview'],
                ['source', 'Source Explorer'],
                ['pipeline', 'Build Pipeline'],
              ] as const
            ).map(([id, label]) => (
              <button
                key={id}
                onClick={() => setActiveTab(id)}
                className={`py-1 transition-colors whitespace-nowrap shrink-0 cursor-pointer border-b-2 ${
                  activeTab === id
                    ? 'text-white border-[#D92B3A]'
                    : 'text-[#A0A0AA] border-transparent hover:text-white'
                }`}
              >
                {label}
              </button>
            ))}
          </nav>

          <button
            onClick={handleDownload}
            disabled={downloading}
            className="inline-flex items-center gap-2 px-4 py-2 text-xs font-semibold text-white bg-gradient-to-r from-[#D92B3A] to-[#B81F2D] hover:brightness-110 transition-all whitespace-nowrap shrink-0 cursor-pointer disabled:opacity-60"
          >
            <Download className="w-3.5 h-3.5" />
            <span>{downloading ? 'Packaging...' : 'Download Mod ZIP'}</span>
          </button>
        </div>
      </header>

      {/* Main Content Container */}
      <main id="top" className="flex-1 max-w-[1280px] w-full mx-auto px-6 py-8 space-y-6">
        <div className="flex flex-col md:flex-row md:items-end justify-between gap-4 pb-6 border-b border-[#22222A]">
          <div className="space-y-2 max-w-2xl">
            <h1 className="font-display text-3xl font-bold tracking-tight text-white [text-wrap:balance]">
              FireClient Fabric Mod for Minecraft 1.21.4
            </h1>
            <p className="text-sm text-[#A0A0AA] leading-relaxed">
              Complete client-side Java 21 Fabric PvP &amp; Survival client featuring 20+ modules (CPS,
              Keystrokes, Combo, Armor, Potion, Crosshair, Hit Sound, Target HUD, Coordinates, Durability,
              Auto Tool, Item Counter, FPS Boost, Dynamic FPS, Entity Culling, Particle Optimizer),
              draggable HUD Editor, Dark/Light Theme Manager, and JSON Profiles.
            </p>
          </div>
          <div className="flex items-center gap-2 text-xs text-[#A0A0AA] font-mono tabular-nums shrink-0">
            <span>Minecraft 1.21.4</span>
            <span aria-hidden="true">·</span>
            <span>Java 21</span>
            <span aria-hidden="true">·</span>
            <span>{MOD_FILES.length} source files</span>
          </div>
        </div>

        {activeTab === 'preview' && <FireClientPreview />}
        {activeTab === 'source' && <SourceExplorer />}
        {activeTab === 'pipeline' && <BuildGuide />}
      </main>
    </div>
  );
}
