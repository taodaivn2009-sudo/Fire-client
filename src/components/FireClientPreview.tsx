import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  Backpack,
  Box,
  Clock,
  Compass,
  Crosshair,
  EyeOff,
  Flame,
  FlaskConical,
  Gauge,
  Globe,
  Grid2x2,
  Hammer,
  Heart,
  Keyboard,
  Layers,
  LayoutGrid,
  Minus,
  Moon,
  MousePointerClick,
  Move,
  Palette,
  Pickaxe,
  Power,
  RotateCcw,
  Search,
  Settings,
  Shield,
  SlidersHorizontal,
  Sparkles,
  Target,
  User,
  Users,
  Volume2,
  Wind,
  X,
  Zap,
  ZoomIn,
} from 'lucide-react';
import { getLangBundle } from '../data/modFiles';

type ScreenView = 'title' | 'gui' | 'hud_editor' | 'pause';
type GuiTab = 'mods' | 'theme' | 'profiles' | 'settings';
type LangMode = 'auto' | 'en_us' | 'vi_vn';
type CategoryFilter = 'all' | 'combat' | 'survival' | 'visual' | 'performance' | 'hud';

type ModuleId =
  | 'cps_counter'
  | 'keystrokes'
  | 'combo_counter'
  | 'armor_status'
  | 'hit_sound'
  | 'target_hud'
  | 'hitbox'
  | 'coordinates'
  | 'durability_hud'
  | 'auto_tool'
  | 'item_counter'
  | 'potion_effects'
  | 'crosshair'
  | 'zoom'
  | 'toggle_sprint'
  | 'fps'
  | 'performance'
  | 'dynamic_fps'
  | 'entity_culling'
  | 'particle_optimizer';

type HudModuleId =
  | 'cps_counter'
  | 'keystrokes'
  | 'combo_counter'
  | 'armor_status'
  | 'target_hud'
  | 'coordinates'
  | 'durability_hud'
  | 'item_counter'
  | 'potion_effects'
  | 'toggle_sprint'
  | 'fps';

interface ModuleDescriptor {
  id: ModuleId;
  category: Exclude<CategoryFilter, 'all' | 'hud'>;
  isHud: boolean;
  defaultEnabled: boolean;
}

const MODULE_LIST: ModuleDescriptor[] = [
  // Combat - PvP
  { id: 'cps_counter', category: 'combat', isHud: true, defaultEnabled: true },
  { id: 'keystrokes', category: 'combat', isHud: true, defaultEnabled: true },
  { id: 'combo_counter', category: 'combat', isHud: true, defaultEnabled: false },
  { id: 'armor_status', category: 'combat', isHud: true, defaultEnabled: true },
  { id: 'hit_sound', category: 'combat', isHud: false, defaultEnabled: false },
  { id: 'target_hud', category: 'combat', isHud: true, defaultEnabled: true },
  { id: 'hitbox', category: 'combat', isHud: false, defaultEnabled: true },
  // Survival
  { id: 'coordinates', category: 'survival', isHud: true, defaultEnabled: true },
  { id: 'durability_hud', category: 'survival', isHud: true, defaultEnabled: false },
  { id: 'auto_tool', category: 'survival', isHud: false, defaultEnabled: false },
  { id: 'item_counter', category: 'survival', isHud: true, defaultEnabled: false },
  { id: 'potion_effects', category: 'survival', isHud: true, defaultEnabled: true },
  // Visual & Core HUD
  { id: 'crosshair', category: 'visual', isHud: false, defaultEnabled: true },
  { id: 'zoom', category: 'visual', isHud: false, defaultEnabled: true },
  { id: 'toggle_sprint', category: 'visual', isHud: true, defaultEnabled: true },
  { id: 'fps', category: 'visual', isHud: true, defaultEnabled: true },
  // Performance
  { id: 'performance', category: 'performance', isHud: false, defaultEnabled: true },
  { id: 'dynamic_fps', category: 'performance', isHud: false, defaultEnabled: true },
  { id: 'entity_culling', category: 'performance', isHud: false, defaultEnabled: true },
  { id: 'particle_optimizer', category: 'performance', isHud: false, defaultEnabled: true },
];

const ACCENT_PRESETS = ['#D92B3A', '#FF6B2B', '#2B8AFF', '#22B8CF', '#2DB862', '#9B5DE5', '#EAB308'];

const DEFAULT_HUD_POS: Record<HudModuleId, { x: number; y: number }> = {
  toggle_sprint: { x: 0.02, y: 0.04 },
  cps_counter: { x: 0.02, y: 0.13 },
  keystrokes: { x: 0.02, y: 0.23 },
  combo_counter: { x: 0.02, y: 0.48 },
  potion_effects: { x: 0.02, y: 0.57 },
  coordinates: { x: 0.02, y: 0.80 },
  fps: { x: 0.84, y: 0.04 },
  durability_hud: { x: 0.80, y: 0.18 },
  armor_status: { x: 0.84, y: 0.62 },
  target_hud: { x: 0.41, y: 0.68 },
  item_counter: { x: 0.36, y: 0.85 },
};

const FireEmblem: React.FC<{ accent: string; className?: string }> = ({ accent, className = 'w-8 h-8' }) => (
  <svg viewBox="0 0 40 40" fill="none" className={className} aria-hidden="true">
    <path
      d="M27.5 4.5C20.5 7.2 14.5 14 13.5 22.8C13.2 25.4 13.8 28 15 30.2C18.5 26 22.8 22.2 27.2 16.5C28.8 14.3 29.8 11.4 29.5 8.5C29.3 6.8 28.6 5.4 27.5 4.5Z"
      fill="currentColor"
    />
    <path
      d="M15.4 30.6C17.8 33.4 21.8 34.4 25.4 32.8C28.6 31.3 30.6 28.1 30.6 24.4C29.4 27.1 27 29.4 23.8 30.2C20.7 31 17.8 30.8 15.4 30.6Z"
      fill="currentColor"
      fillOpacity="0.85"
    />
    <path d="M14.2 31.5L11.5 35.2" stroke={accent} strokeWidth="2.4" strokeLinecap="round" />
    <circle cx="20.5" cy="24.5" r="1.4" fill={accent} />
  </svg>
);

const ModuleIconView: React.FC<{ id: ModuleId; enabled: boolean; dark: boolean }> = ({ id, enabled, dark }) => {
  const cls = `w-7 h-7 transition-colors ${
    enabled ? (dark ? 'text-white' : 'text-[#111827]') : dark ? 'text-[#676B78]' : 'text-[#94A3B8]'
  }`;
  switch (id) {
    case 'cps_counter':
      return <MousePointerClick className={cls} strokeWidth={1.75} />;
    case 'keystrokes':
      return <Keyboard className={cls} strokeWidth={1.75} />;
    case 'combo_counter':
      return <Flame className={cls} strokeWidth={1.75} />;
    case 'armor_status':
      return <Shield className={cls} strokeWidth={1.75} />;
    case 'hit_sound':
      return <Volume2 className={cls} strokeWidth={1.75} />;
    case 'target_hud':
      return <Target className={cls} strokeWidth={1.75} />;
    case 'hitbox':
      return <Box className={cls} strokeWidth={1.75} />;
    case 'coordinates':
      return <Compass className={cls} strokeWidth={1.75} />;
    case 'durability_hud':
      return <Hammer className={cls} strokeWidth={1.75} />;
    case 'auto_tool':
      return <Pickaxe className={cls} strokeWidth={1.75} />;
    case 'item_counter':
      return <Backpack className={cls} strokeWidth={1.75} />;
    case 'potion_effects':
      return <FlaskConical className={cls} strokeWidth={1.75} />;
    case 'crosshair':
      return <Crosshair className={cls} strokeWidth={1.75} />;
    case 'zoom':
      return <ZoomIn className={cls} strokeWidth={1.75} />;
    case 'toggle_sprint':
      return <Wind className={cls} strokeWidth={1.75} />;
    case 'fps':
      return <Gauge className={cls} strokeWidth={1.75} />;
    case 'performance':
      return <Zap className={cls} strokeWidth={1.75} />;
    case 'dynamic_fps':
      return <Moon className={cls} strokeWidth={1.75} />;
    case 'entity_culling':
      return <EyeOff className={cls} strokeWidth={1.75} />;
    case 'particle_optimizer':
      return <Sparkles className={cls} strokeWidth={1.75} />;
  }
};

export const FireClientPreview: React.FC = () => {
  const [screen, setScreen] = useState<ScreenView>('gui');
  const [guiTab, setGuiTab] = useState<GuiTab>('mods');
  const [langMode, setLangMode] = useState<LangMode>('vi_vn');
  const [category, setCategory] = useState<CategoryFilter>('all');
  const [searchQuery, setSearchQuery] = useState('');
  const [favoritesOnly, setFavoritesOnly] = useState(false);
  const [compactGrid, setCompactGrid] = useState(false);

  // Theme Manager preview state
  const [darkMode, setDarkMode] = useState(true);
  const [accentColor, setAccentColor] = useState('#D92B3A');
  const [panelOpacity, setPanelOpacity] = useState(0.92);
  const [cornerStyle, setCornerStyle] = useState<'sharp' | 'soft' | 'outline'>('soft');

  // Profiles preview state
  const [activeProfile, setActiveProfile] = useState<'default' | 'pvp' | 'survival'>('default');
  const [profileMessage, setProfileMessage] = useState('');

  // Module enabled + favorites state
  const [enabledMap, setEnabledMap] = useState<Record<ModuleId, boolean>>(() =>
    Object.fromEntries(MODULE_LIST.map((m) => [m.id, m.defaultEnabled])) as Record<ModuleId, boolean>
  );
  const [favoritesMap, setFavoritesMap] = useState<Record<ModuleId, boolean>>({
    cps_counter: true,
    keystrokes: true,
    combo_counter: false,
    armor_status: true,
    hit_sound: false,
    target_hud: true,
    hitbox: true,
    coordinates: true,
    durability_hud: false,
    auto_tool: false,
    item_counter: false,
    potion_effects: false,
    crosshair: false,
    zoom: true,
    toggle_sprint: true,
    fps: false,
    performance: true,
    dynamic_fps: false,
    entity_culling: false,
    particle_optimizer: false,
  });

  const [hudPositions, setHudPositions] = useState(DEFAULT_HUD_POS);
  const [draggingHud, setDraggingHud] = useState<{ id: HudModuleId; offsetX: number; offsetY: number } | null>(null);
  const [clockLabel, setClockLabel] = useState('');
  const hudStageRef = useRef<HTMLDivElement | null>(null);

  const enBundle = useMemo(() => getLangBundle('en_us'), []);
  const viBundle = useMemo(() => getLangBundle('vi_vn'), []);

  const tr = (key: string, ...args: string[]): string => {
    const effective = langMode === 'vi_vn' ? 'vi_vn' : 'en_us';
    let raw = (effective === 'vi_vn' ? viBundle[key] : enBundle[key]) ?? enBundle[key] ?? key;
    for (const arg of args) {
      raw = raw.replace('%s', arg).replace('%d', arg);
    }
    return raw;
  };

  useEffect(() => {
    const updateClock = () => {
      const now = new Date();
      const yyyy = now.getFullYear();
      const mm = String(now.getMonth() + 1).padStart(2, '0');
      const dd = String(now.getDate()).padStart(2, '0');
      let hh = now.getHours();
      const ampm = hh >= 12 ? 'PM' : 'AM';
      hh = hh % 12 || 12;
      const min = String(now.getMinutes()).padStart(2, '0');
      setClockLabel(`${yyyy}/${mm}/${dd} ${String(hh).padStart(2, '0')}:${min} ${ampm}`);
    };
    updateClock();
    const t = window.setInterval(updateClock, 15000);
    return () => window.clearInterval(t);
  }, []);

  useEffect(() => {
    if (!draggingHud) return;
    const onMove = (e: PointerEvent) => {
      const stage = hudStageRef.current;
      if (!stage) return;
      const rect = stage.getBoundingClientRect();
      const nx = Math.max(0.01, Math.min(0.84, (e.clientX - rect.left - draggingHud.offsetX) / rect.width));
      const ny = Math.max(0.02, Math.min(0.80, (e.clientY - rect.top - draggingHud.offsetY) / rect.height));
      setHudPositions((prev) => ({ ...prev, [draggingHud.id]: { x: nx, y: ny } }));
    };
    const onUp = () => setDraggingHud(null);
    window.addEventListener('pointermove', onMove);
    window.addEventListener('pointerup', onUp);
    return () => {
      window.removeEventListener('pointermove', onMove);
      window.removeEventListener('pointerup', onUp);
    };
  }, [draggingHud]);

  const applyProfilePreset = (preset: 'default' | 'pvp' | 'survival') => {
    setActiveProfile(preset);
    const pvpSet = new Set<ModuleId>([
      'cps_counter', 'keystrokes', 'combo_counter', 'armor_status', 'hit_sound', 'target_hud', 'hitbox',
      'crosshair', 'zoom', 'toggle_sprint', 'fps', 'potion_effects',
      'performance', 'dynamic_fps', 'entity_culling', 'particle_optimizer',
    ]);
    const survivalSet = new Set<ModuleId>([
      'coordinates', 'durability_hud', 'auto_tool', 'item_counter', 'potion_effects', 'armor_status',
      'zoom', 'toggle_sprint', 'fps',
      'performance', 'dynamic_fps', 'entity_culling', 'particle_optimizer',
    ]);
    setEnabledMap(
      Object.fromEntries(
        MODULE_LIST.map((m) => [
          m.id,
          preset === 'default' ? m.defaultEnabled : preset === 'pvp' ? pvpSet.has(m.id) : survivalSet.has(m.id),
        ])
      ) as Record<ModuleId, boolean>
    );
    setProfileMessage(tr('fireclient.profile.status.loaded'));
  };

  const filteredModules = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return MODULE_LIST.filter((m) => {
      if (category === 'hud' && !m.isHud) return false;
      if (category !== 'all' && category !== 'hud' && m.category !== category) return false;
      if (favoritesOnly && !favoritesMap[m.id]) return false;
      if (q) {
        const name = tr(`fireclient.module.${m.id}.name`).toLowerCase();
        const desc = tr(`fireclient.module.${m.id}.desc`).toLowerCase();
        if (!name.includes(q) && !desc.includes(q) && !m.id.includes(q)) return false;
      }
      return true;
    });
  }, [category, favoritesOnly, searchQuery, favoritesMap, langMode]);

  const langLabel = tr(`fireclient.lang.${langMode}`);
  const cycleLang = () => setLangMode((m) => (m === 'vi_vn' ? 'en_us' : 'vi_vn'));

  const panelRadius = cornerStyle === 'sharp' ? 'rounded-none' : 'rounded-md';
  const surfaceBg = darkMode ? `rgba(15, 17, 23, ${panelOpacity})` : `rgba(245, 247, 251, ${panelOpacity})`;
  const cardBg = darkMode ? 'bg-[#14171F] border-[#252A36]' : 'bg-white border-[#CBD4E1]';
  const textMain = darkMode ? 'text-white' : 'text-[#111827]';
  const textSub = darkMode ? 'text-[#9BA3B4]' : 'text-[#475569]';

  const hudWidgetSamples: Record<HudModuleId, React.ReactNode> = {
    toggle_sprint: <div className="px-2.5 py-1 text-[11px] font-medium text-white">{tr('fireclient.hud.sprinting_toggled')}</div>,
    cps_counter: <div className="px-2.5 py-1 text-[11px] font-mono text-white">14 | 9 CPS</div>,
    keystrokes: (
      <div className="p-1.5 flex flex-col items-center gap-1 text-[10px] font-bold text-white">
        <div className="w-6 h-5 flex items-center justify-center rounded-xs" style={{ backgroundColor: accentColor }}>W</div>
        <div className="flex gap-1">
          <div className="w-6 h-5 bg-white/10 flex items-center justify-center rounded-xs">A</div>
          <div className="w-6 h-5 bg-white/10 flex items-center justify-center rounded-xs">S</div>
          <div className="w-6 h-5 bg-white/10 flex items-center justify-center rounded-xs">D</div>
        </div>
        <div className="flex gap-1 w-full">
          <div className="flex-1 h-4 bg-white/10 flex items-center justify-center text-[8px] rounded-xs">LMB</div>
          <div className="flex-1 h-4 bg-white/10 flex items-center justify-center text-[8px] rounded-xs">RMB</div>
        </div>
      </div>
    ),
    combo_counter: <div className="px-2.5 py-1 text-[11px] font-bold" style={{ color: accentColor }}>4 Combo</div>,
    potion_effects: (
      <div className="px-2.5 py-1.5 text-[10px] space-y-0.5 text-white">
        <div>Strength II <span className="text-[#9BA3B4]">02:45</span></div>
        <div>Speed II <span className="text-[#9BA3B4]">01:30</span></div>
      </div>
    ),
    coordinates: (
      <div className="px-2.5 py-1.5 text-[10px] font-mono text-white leading-tight">
        <div>X: 128  N (-Z)</div>
        <div>Y: 64 · Z: -256</div>
      </div>
    ),
    fps: <div className="px-2.5 py-1 text-[11px] font-mono text-white">240 FPS</div>,
    durability_hud: <div className="px-2.5 py-1 text-[10px] font-mono text-[#2DB862]">⛏ 1842 (91%)</div>,
    armor_status: (
      <div className="px-2.5 py-1.5 text-[10px] font-mono space-y-0.5">
        <div className="text-white">⛑ 363</div>
        <div className="text-white">🛡 528</div>
        <div className="text-[#FF4D5A] font-bold">👢 62!</div>
      </div>
    ),
    target_hud: (
      <div className="px-2.5 py-1.5 w-36 space-y-1">
        <div className="flex justify-between text-[10px] text-white font-semibold">
          <span>PvP Opponent</span>
          <span className="text-[#2DB862]">15.5 HP</span>
        </div>
        <div className="h-1.5 bg-black/50 overflow-hidden">
          <div className="h-full w-[77%]" style={{ backgroundColor: accentColor }} />
        </div>
      </div>
    ),
    item_counter: (
      <div className="px-2.5 py-1 text-[10px] font-mono text-white flex gap-2">
        <span>🏹48</span>
        <span>🍎12</span>
        <span>🟣16</span>
        <span>🗿2</span>
      </div>
    ),
  };

  return (
    <div className="space-y-4">
      {/* Screen switcher toolbar */}
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="inline-flex items-center gap-1 p-1 bg-[#12141B] border border-[#242834] rounded-md">
          {(
            [
              ['gui', 'Mod Menu (20 Modules)'],
              ['hud_editor', 'HUD Layout Editor'],
              ['title', 'Title Screen'],
              ['pause', 'Pause Menu'],
            ] as const
          ).map(([id, label]) => (
            <button
              key={id}
              onClick={() => setScreen(id)}
              className={`px-3.5 py-1.5 text-xs font-medium rounded transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                screen === id ? 'text-white' : 'text-[#A0A4B2] hover:text-white hover:bg-[#1C202B]'
              }`}
              style={screen === id ? { backgroundColor: accentColor } : undefined}
            >
              {label}
            </button>
          ))}
        </div>

        <div className="flex items-center gap-3 text-xs text-[#A0A4B2]">
          <span>Profile: <strong className="text-white uppercase">{activeProfile}</strong></span>
          <span aria-hidden="true">·</span>
          <button
            onClick={cycleLang}
            className="text-white hover:underline font-medium cursor-pointer"
          >
            {tr('fireclient.lang.switcher', langLabel)}
          </button>
        </div>
      </div>

      {/* Main 16:9 Viewport */}
      <div className="relative w-full min-h-[580px] bg-[#090A0E] border border-[#242834] rounded-md overflow-hidden select-none">
        {/* 1. MOD MENU + THEME + PROFILES + SETTINGS */}
        {screen === 'gui' && (
          <div className={`relative w-full min-h-[580px] flex flex-col ${darkMode ? 'bg-[#08090D]' : 'bg-[#DCE4F0]'}`}>
            {/* Top Bar */}
            <div className={`h-12 px-5 flex items-center justify-between border-b ${darkMode ? 'border-white/5 bg-[#0C0E14]/85' : 'border-slate-300 bg-white/85'}`}>
              <div className="flex items-center gap-3">
                <span className={textMain}><FireEmblem accent={accentColor} className="w-6 h-6" /></span>
                <span className={`font-display font-bold tracking-wider text-sm ${textMain}`}>
                  {guiTab === 'mods' ? tr('fireclient.tab.mods') : guiTab === 'theme' ? tr('fireclient.tab.theme') : guiTab === 'profiles' ? tr('fireclient.tab.profiles') : tr('fireclient.tab.settings')}
                </span>
                <div className={`hidden sm:flex items-center gap-1.5 px-2.5 h-6 rounded text-[11px] font-mono ${darkMode ? 'bg-[#141720] text-[#D2D6E2]' : 'bg-slate-100 text-slate-600'}`}>
                  <Clock className="w-3 h-3" />
                  <span>{clockLabel}</span>
                </div>
              </div>
              <div className="flex items-center gap-1.5">
                <button
                  onClick={cycleLang}
                  className={`h-8 px-2.5 rounded border text-xs font-medium flex items-center gap-1.5 cursor-pointer ${cardBg} ${textMain}`}
                >
                  <Globe className="w-3.5 h-3.5" />
                  <span>{langLabel}</span>
                </button>
                <button
                  onClick={() => setScreen('hud_editor')}
                  className={`w-8 h-8 rounded border flex items-center justify-center cursor-pointer ${cardBg} ${textMain}`}
                  title={tr('fireclient.tab.hud')}
                >
                  <Move className="w-3.5 h-3.5" />
                </button>
              </div>
            </div>

            {/* Centered Floating Tabs + Main Panel */}
            <div className="flex-1 flex flex-col items-center px-4 py-4">
              <div className="w-full max-w-[900px] space-y-2.5">
                <div className="flex items-center justify-between gap-2">
                  <div className="flex items-center gap-1.5 flex-wrap">
                    {(
                      [
                        ['mods', tr('fireclient.tab.mods'), LayoutGrid],
                        ['theme', tr('fireclient.tab.theme'), Palette],
                        ['profiles', tr('fireclient.tab.profiles'), Layers],
                        ['settings', tr('fireclient.tab.settings'), Settings],
                      ] as const
                    ).map(([tabId, label, Icon]) => (
                      <button
                        key={tabId}
                        onClick={() => setGuiTab(tabId)}
                        className={`h-9 px-3.5 ${panelRadius} text-xs font-bold tracking-wider flex items-center gap-2 border cursor-pointer transition-colors ${
                          guiTab === tabId ? 'text-white border-transparent' : `${cardBg} ${textSub}`
                        }`}
                        style={guiTab === tabId ? { backgroundColor: accentColor } : undefined}
                      >
                        <Icon className="w-3.5 h-3.5" />
                        <span>{label}</span>
                      </button>
                    ))}
                  </div>
                  <button
                    onClick={() => setScreen('title')}
                    className={`w-9 h-9 ${panelRadius} bg-[#231015] border text-[#F26671] hover:text-white flex items-center justify-center cursor-pointer`}
                    style={{ borderColor: accentColor }}
                  >
                    <X className="w-4 h-4" />
                  </button>
                </div>

                <div
                  className={`${panelRadius} border shadow-2xl overflow-hidden ${darkMode ? 'border-[#222633]' : 'border-slate-300'}`}
                  style={{ backgroundColor: surfaceBg }}
                >
                  {/* MODS TAB */}
                  {guiTab === 'mods' && (
                    <>
                      <div className={`px-4 py-3 border-b flex flex-wrap items-center justify-between gap-2 ${darkMode ? 'border-[#1E222E]' : 'border-slate-200'}`}>
                        <div className="flex flex-wrap items-center gap-1.5">
                          {(['all', 'combat', 'survival', 'visual', 'performance', 'hud'] as const).map((cat) => (
                            <button
                              key={cat}
                              onClick={() => setCategory(cat)}
                              className={`h-7 px-3 rounded text-xs font-semibold cursor-pointer transition-colors ${
                                category === cat ? 'text-white' : darkMode ? 'bg-[#171A24] text-[#9EA3B0]' : 'bg-slate-200 text-slate-700'
                              }`}
                              style={category === cat ? { backgroundColor: accentColor } : undefined}
                            >
                              {tr(`fireclient.category.${cat}`)}
                            </button>
                          ))}
                        </div>
                        <div className="flex items-center gap-1.5">
                          <div className="relative">
                            <Search className="w-3.5 h-3.5 text-[#7A8090] absolute left-2.5 top-1/2 -translate-y-1/2" />
                            <input
                              type="text"
                              value={searchQuery}
                              onChange={(e) => setSearchQuery(e.target.value)}
                              placeholder={tr('fireclient.ui.search_placeholder')}
                              className={`w-40 h-7 pl-8 pr-2 rounded border text-xs focus:outline-none ${cardBg} ${textMain}`}
                            />
                          </div>
                          <button
                            onClick={() => setFavoritesOnly((v) => !v)}
                            className={`w-7 h-7 rounded border flex items-center justify-center cursor-pointer ${cardBg}`}
                            style={favoritesOnly ? { borderColor: accentColor, color: accentColor } : undefined}
                          >
                            <Heart className={`w-3.5 h-3.5 ${favoritesOnly ? 'fill-current' : ''}`} />
                          </button>
                          <button
                            onClick={() => setCompactGrid((v) => !v)}
                            className={`w-7 h-7 rounded border flex items-center justify-center cursor-pointer ${cardBg} ${textSub}`}
                          >
                            <Grid2x2 className="w-3.5 h-3.5" />
                          </button>
                        </div>
                      </div>

                      <div className={`p-4 max-h-[415px] overflow-y-auto grid gap-3 ${compactGrid ? 'grid-cols-2 sm:grid-cols-3' : 'grid-cols-2 sm:grid-cols-3 md:grid-cols-4'}`}>
                        {filteredModules.map((mod) => {
                          const enabled = enabledMap[mod.id];
                          const fav = favoritesMap[mod.id];
                          return (
                            <div
                              key={mod.id}
                              className={`${panelRadius} border p-3 flex flex-col justify-between gap-2.5 transition-colors ${cardBg}`}
                              style={cornerStyle === 'outline' && enabled ? { borderColor: accentColor } : undefined}
                            >
                              <div className="flex items-start justify-between gap-2">
                                <span className={`text-xs font-semibold leading-tight ${textMain}`}>
                                  {tr(`fireclient.module.${mod.id}.name`)}
                                </span>
                                <button
                                  onClick={() => setFavoritesMap((p) => ({ ...p, [mod.id]: !p[mod.id] }))}
                                  className="cursor-pointer shrink-0"
                                  style={{ color: fav ? accentColor : '#656D80' }}
                                >
                                  <Heart className={`w-3.5 h-3.5 ${fav ? 'fill-current' : ''}`} />
                                </button>
                              </div>

                              <div className="flex flex-col items-center gap-1.5 py-1">
                                <ModuleIconView id={mod.id} enabled={enabled} dark={darkMode} />
                                <p className={`text-[10px] text-center line-clamp-2 leading-snug ${textSub}`}>
                                  {tr(`fireclient.module.${mod.id}.desc`)}
                                </p>
                              </div>

                              <button
                                onClick={() => setEnabledMap((p) => ({ ...p, [mod.id]: !p[mod.id] }))}
                                className={`w-full h-7 rounded text-xs font-semibold cursor-pointer transition-colors ${
                                  enabled
                                    ? 'bg-[#1E8242] hover:bg-[#259B4F] text-white'
                                    : darkMode
                                      ? 'bg-[#212530] text-[#9BA3B4]'
                                      : 'bg-slate-200 text-slate-600'
                                }`}
                              >
                                {tr(enabled ? 'fireclient.ui.on' : 'fireclient.ui.off')}
                              </button>
                            </div>
                          );
                        })}
                      </div>
                    </>
                  )}

                  {/* THEME TAB */}
                  {guiTab === 'theme' && (
                    <div className="p-5 space-y-4">
                      <div>
                        <h3 className={`text-sm font-bold ${textMain}`}>{tr('fireclient.theme.heading')}</h3>
                        <p className={`text-xs ${textSub}`}>{tr('fireclient.theme.desc')}</p>
                      </div>

                      <div className={`${panelRadius} border p-3.5 flex items-center justify-between ${cardBg}`}>
                        <span className={`text-xs font-medium ${textMain}`}>{tr('fireclient.theme.mode')}</span>
                        <button
                          onClick={() => setDarkMode((d) => !d)}
                          className="px-3.5 h-7 rounded text-xs font-semibold text-white cursor-pointer"
                          style={{ backgroundColor: accentColor }}
                        >
                          {tr(darkMode ? 'fireclient.theme.mode.dark' : 'fireclient.theme.mode.light')}
                        </button>
                      </div>

                      <div className={`${panelRadius} border p-3.5 space-y-2 ${cardBg}`}>
                        <div className={`text-xs font-medium ${textMain}`}>{tr('fireclient.theme.accent_color')}</div>
                        <div className="flex items-center gap-2">
                          {ACCENT_PRESETS.map((hex) => (
                            <button
                              key={hex}
                              onClick={() => setAccentColor(hex)}
                              className={`w-7 h-7 rounded cursor-pointer border-2 ${accentColor === hex ? 'border-white scale-105' : 'border-transparent'}`}
                              style={{ backgroundColor: hex }}
                            />
                          ))}
                        </div>
                      </div>

                      <div className={`${panelRadius} border p-3.5 space-y-2 ${cardBg}`}>
                        <div className="flex justify-between text-xs">
                          <span className={textMain}>{tr('fireclient.theme.opacity')}</span>
                          <span className="font-mono font-semibold" style={{ color: accentColor }}>{Math.round(panelOpacity * 100)}%</span>
                        </div>
                        <input
                          type="range"
                          min={0.4}
                          max={1.0}
                          step={0.05}
                          value={panelOpacity}
                          onChange={(e) => setPanelOpacity(Number(e.target.value))}
                          className="w-full cursor-pointer"
                          style={{ accentColor }}
                        />
                      </div>

                      <div className={`${panelRadius} border p-3.5 flex items-center justify-between ${cardBg}`}>
                        <span className={`text-xs font-medium ${textMain}`}>{tr('fireclient.theme.corner_style')}</span>
                        <button
                          onClick={() => setCornerStyle((c) => (c === 'sharp' ? 'soft' : c === 'soft' ? 'outline' : 'sharp'))}
                          className={`px-3.5 h-7 rounded border text-xs font-semibold cursor-pointer ${cardBg} ${textMain}`}
                        >
                          {tr(`fireclient.theme.corner.${cornerStyle}`)}
                        </button>
                      </div>
                    </div>
                  )}

                  {/* PROFILES TAB */}
                  {guiTab === 'profiles' && (
                    <div className="p-5 space-y-3">
                      <div>
                        <h3 className={`text-sm font-bold ${textMain}`}>{tr('fireclient.profile.heading')}</h3>
                        <p className={`text-xs ${textSub}`}>{tr('fireclient.profile.desc')}</p>
                      </div>
                      {profileMessage && (
                        <div className="px-3 py-2 rounded text-xs font-medium text-white" style={{ backgroundColor: accentColor }}>
                          {profileMessage}
                        </div>
                      )}
                      {(['default', 'pvp', 'survival'] as const).map((preset) => {
                        const isActive = activeProfile === preset;
                        return (
                          <div
                            key={preset}
                            className={`${panelRadius} border p-3.5 flex items-center justify-between ${cardBg}`}
                            style={isActive ? { borderColor: accentColor } : undefined}
                          >
                            <span className={`text-xs font-semibold ${textMain}`}>
                              {tr(`fireclient.profile.preset.${preset}`)}
                            </span>
                            <button
                              onClick={() => applyProfilePreset(preset)}
                              className={`px-3.5 h-7 rounded text-xs font-semibold cursor-pointer ${
                                isActive ? 'bg-[#1E8242] text-white' : 'text-white'
                              }`}
                              style={!isActive ? { backgroundColor: accentColor } : undefined}
                            >
                              {tr(isActive ? 'fireclient.profile.active' : 'fireclient.profile.load')}
                            </button>
                          </div>
                        );
                      })}
                    </div>
                  )}

                  {/* CLIENT SETTINGS TAB */}
                  {guiTab === 'settings' && (
                    <div className="p-5 space-y-3">
                      <h3 className={`text-sm font-bold ${textMain}`}>{tr('fireclient.ui.client_settings')}</h3>
                      <p className={`text-xs ${textSub}`}>{tr('fireclient.ui.client_settings_desc')}</p>
                      <div className={`${panelRadius} border p-3.5 flex items-center justify-between ${cardBg}`}>
                        <span className={`text-xs ${textMain}`}>{tr('fireclient.lang.switcher', '')}</span>
                        <button
                          onClick={cycleLang}
                          className="px-3.5 h-7 rounded text-xs font-semibold text-white cursor-pointer"
                          style={{ backgroundColor: accentColor }}
                        >
                          {langLabel}
                        </button>
                      </div>
                      <div className={`${panelRadius} border p-3.5 flex items-center justify-between ${cardBg}`}>
                        <span className={`text-xs ${textMain}`}>{tr('fireclient.tab.hud')}</span>
                        <button
                          onClick={() => setHudPositions(DEFAULT_HUD_POS)}
                          className={`px-3.5 h-7 rounded border text-xs font-semibold cursor-pointer ${cardBg} ${textMain}`}
                        >
                          {tr('fireclient.ui.reset_hud')}
                        </button>
                      </div>
                    </div>
                  )}
                </div>
              </div>
            </div>
          </div>
        )}

        {/* 2. DRAGGABLE HUD EDITOR */}
        {screen === 'hud_editor' && (
          <div
            ref={hudStageRef}
            className="relative w-full h-[580px] bg-[radial-gradient(ellipse_at_25%_25%,rgba(44,108,150,0.35),transparent_55%),radial-gradient(ellipse_at_75%_75%,rgba(52,126,64,0.3),transparent_55%),linear-gradient(180deg,#121923_0%,#0C1118_100%)]"
          >
            {(Object.keys(DEFAULT_HUD_POS) as HudModuleId[]).map((id) => {
              if (!enabledMap[id]) return null;
              const pos = hudPositions[id];
              return (
                <div
                  key={id}
                  onPointerDown={(e) => {
                    const rect = (e.currentTarget as HTMLElement).getBoundingClientRect();
                    setDraggingHud({ id, offsetX: e.clientX - rect.left, offsetY: e.clientY - rect.top });
                  }}
                  style={{ left: `${pos.x * 100}%`, top: `${pos.y * 100}%` }}
                  className="absolute z-20 cursor-grab active:cursor-grabbing"
                >
                  <div className="text-[10px] text-white/85 mb-0.5">{tr(`fireclient.module.${id}.name`)}</div>
                  <div className="bg-[#10131A]/85 border border-white/30 hover:border-white/70 rounded-xs pb-4 relative">
                    {hudWidgetSamples[id]}
                    <button
                      onPointerDown={(e) => e.stopPropagation()}
                      onClick={() => setEnabledMap((p) => ({ ...p, [id]: false }))}
                      className="absolute bottom-0.5 right-0.5 w-3.5 h-3.5 rounded-full bg-[#D92B3A] text-white flex items-center justify-center cursor-pointer"
                    >
                      <Minus className="w-2.5 h-2.5" />
                    </button>
                  </div>
                </div>
              );
            })}

            <div className="absolute inset-0 flex flex-col items-center justify-center pointer-events-none">
              <div className="pointer-events-auto flex flex-col items-center gap-2.5">
                <span className="text-white"><FireEmblem accent={accentColor} className="w-10 h-10" /></span>
                <button
                  onClick={() => { setGuiTab('mods'); setScreen('gui'); }}
                  className="px-5 h-9 rounded bg-[#12151D]/95 border border-[#3E475C] text-xs font-bold tracking-wider text-white cursor-pointer"
                >
                  {tr('fireclient.ui.hud_hub_title')}
                </button>
                <div className="flex items-center gap-1.5">
                  <button onClick={() => { setGuiTab('mods'); setScreen('gui'); }} className="w-8 h-8 rounded bg-[#12151D]/90 border border-[#2A3040] text-white flex items-center justify-center cursor-pointer"><LayoutGrid className="w-3.5 h-3.5" /></button>
                  <button onClick={() => { setGuiTab('theme'); setScreen('gui'); }} className="w-8 h-8 rounded bg-[#12151D]/90 border border-[#2A3040] text-white flex items-center justify-center cursor-pointer"><Palette className="w-3.5 h-3.5" /></button>
                  <button onClick={() => { setGuiTab('profiles'); setScreen('gui'); }} className="w-8 h-8 rounded bg-[#12151D]/90 border border-[#2A3040] text-white flex items-center justify-center cursor-pointer"><Layers className="w-3.5 h-3.5" /></button>
                  <button onClick={() => setHudPositions(DEFAULT_HUD_POS)} className="w-8 h-8 rounded bg-[#12151D]/90 border border-[#2A3040] text-white flex items-center justify-center cursor-pointer"><RotateCcw className="w-3.5 h-3.5" /></button>
                </div>
              </div>
            </div>
            <div className="absolute bottom-3 inset-x-0 text-center text-[11px] text-[#9BA3B4] px-4">
              {tr('fireclient.ui.hud_drag_hint')}
            </div>
          </div>
        )}

        {/* 3. TITLE SCREEN */}
        {screen === 'title' && (
          <div className="relative w-full h-[580px] flex flex-col items-center justify-center bg-[linear-gradient(180deg,#090A0F_0%,#140C10_100%)]">
            <div className="flex flex-col items-center w-full max-w-[260px] space-y-2.5">
              <div className="flex items-center gap-3 mb-4 text-white">
                <FireEmblem accent={accentColor} className="w-10 h-10" />
                <span className="font-display text-2xl font-bold tracking-widest">FIRECLIENT</span>
              </div>
              {[
                [User, tr('fireclient.title.singleplayer'), () => setScreen('hud_editor')],
                [Users, tr('fireclient.title.multiplayer'), () => setScreen('hud_editor')],
                [SlidersHorizontal, tr('fireclient.title.options'), () => setScreen('pause')],
                [Globe, tr('fireclient.title.language', langLabel), cycleLang],
              ].map(([Icon, label, action], idx) => {
                const Comp = Icon as React.FC<{ className?: string }>;
                return (
                  <button
                    key={idx}
                    onClick={action as () => void}
                    className="w-full h-10 rounded bg-[#14171F]/90 hover:bg-[#222836] border border-[#252A36] text-xs font-semibold text-white flex items-center justify-center gap-2 cursor-pointer"
                  >
                    <Comp className="w-3.5 h-3.5" />
                    <span>{label as string}</span>
                  </button>
                );
              })}
              <button
                onClick={() => { setGuiTab('mods'); setScreen('gui'); }}
                className="w-full h-10 rounded text-xs font-bold tracking-wider text-white flex items-center justify-center gap-2 cursor-pointer"
                style={{ backgroundColor: accentColor }}
              >
                <LayoutGrid className="w-3.5 h-3.5" />
                <span>{tr('fireclient.title.settings')}</span>
              </button>
            </div>
            <div className="absolute bottom-4 flex items-center gap-2 text-[11px] text-[#8E93A2]">
              <Power className="w-3 h-3" />
              <span>{tr('fireclient.watermark')} · {tr('fireclient.copyright')}</span>
            </div>
          </div>
        )}

        {/* 4. PAUSE MENU */}
        {screen === 'pause' && (
          <div className="w-full h-[580px] flex flex-col items-center justify-center bg-[#0B0D14] space-y-3">
            <div className="text-sm font-semibold text-white mb-2">Game Menu</div>
            <div className="w-64 space-y-2">
              <button onClick={() => setScreen('hud_editor')} className="w-full h-9 rounded bg-[#181B24] border border-[#2A2F3D] text-xs text-white cursor-pointer">
                Back to Game
              </button>
              <button
                onClick={() => { setGuiTab('mods'); setScreen('gui'); }}
                className="w-full h-9 rounded text-xs font-bold text-white cursor-pointer"
                style={{ backgroundColor: accentColor }}
              >
                {tr('fireclient.pause.settings')}
              </button>
              <button onClick={() => setScreen('title')} className="w-full h-9 rounded bg-[#181B24] border border-[#2A2F3D] text-xs text-[#9BA3B4] cursor-pointer">
                Save and Quit to Title
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};
