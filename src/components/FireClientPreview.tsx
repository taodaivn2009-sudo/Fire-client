import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  Box,
  Clock,
  Crosshair,
  FlaskConical,
  Gauge,
  Globe,
  Grid2x2,
  Heart,
  LayoutGrid,
  Minus,
  Move,
  Power,
  RotateCcw,
  Search,
  Settings,
  Shield,
  SlidersHorizontal,
  User,
  Users,
  Wind,
  X,
  Zap,
  ZoomIn,
} from 'lucide-react';
import { getLangBundle } from '../data/modFiles';

type ScreenView = 'title' | 'gui' | 'hud_editor' | 'pause';
type GuiTab = 'mods' | 'settings';
type LangMode = 'auto' | 'en_us' | 'vi_vn';
type CategoryFilter = 'all' | 'pvp' | 'hud' | 'visual' | 'misc';
type ModuleId =
  | 'zoom'
  | 'hitbox'
  | 'crosshair'
  | 'toggle_sprint'
  | 'armor_status'
  | 'potion_effects'
  | 'fps'
  | 'performance';
type HudModuleId = 'toggle_sprint' | 'armor_status' | 'potion_effects' | 'fps';

interface RgbaColor {
  r: number;
  g: number;
  b: number;
  a: number;
}

interface HudPos {
  x: number; // normalized 0..1
  y: number; // normalized 0..1
}

interface PreviewState {
  langMode: LangMode;
  customTitleScreen: boolean;
  defaultMenuView: 'hud_editor' | 'mod_menu';
  compactGrid: boolean;
  menuKeybind: string;
  favorites: Record<ModuleId, boolean>;
  hudPositions: Record<HudModuleId, HudPos>;
  modules: {
    zoom: {
      enabled: boolean;
      keybind: string;
      mode: 'hold' | 'toggle';
      factor: number;
      smoothZoom: boolean;
      smoothSpeed: number;
      scrollZoom: boolean;
      smoothCamera: boolean;
    };
    hitbox: {
      enabled: boolean;
      keybind: string;
      target: 'players' | 'all';
      color: RgbaColor;
      aimHighlight: boolean;
      aimColor: RgbaColor;
      hideEyeLook: boolean;
      damageHighlight: boolean;
      damageColor: RgbaColor;
    };
    crosshair: {
      enabled: boolean;
      keybind: string;
      style: 'cross' | 'dot' | 'circle' | 't_shape' | 'cross_dot';
      size: number;
      thickness: number;
      gap: number;
      outline: boolean;
      color: RgbaColor;
      targetHighlight: boolean;
      targetColor: RgbaColor;
      showThirdPerson: boolean;
    };
    toggle_sprint: {
      enabled: boolean;
      keybind: string;
      showHud: boolean;
      showBackground: boolean;
      scale: number;
      textColor: RgbaColor;
    };
    armor_status: {
      enabled: boolean;
      keybind: string;
      showDurability: boolean;
      percentage: boolean;
      showBackground: boolean;
      scale: number;
    };
    potion_effects: {
      enabled: boolean;
      keybind: string;
      showName: boolean;
      compact: boolean;
      showBackground: boolean;
      scale: number;
    };
    fps: {
      enabled: boolean;
      keybind: string;
      showBackground: boolean;
      scale: number;
      textColor: RgbaColor;
    };
    performance: {
      enabled: boolean;
      keybind: string;
      disableAllParticles: boolean;
      particleDistanceLimit: boolean;
      particleMaxDistance: number;
      hideBlockBreakParticles: boolean;
      hideEntityShadows: boolean;
      hideEnchantGlint: boolean;
      hideWeather: boolean;
      limitUnfocusedFps: boolean;
      unfocusedFpsCap: number;
    };
  };
}

interface ModuleMeta {
  id: ModuleId;
  category: Exclude<CategoryFilter, 'all'>;
  isHud: boolean;
}

const MODULE_META: ModuleMeta[] = [
  { id: 'zoom', category: 'pvp', isHud: false },
  { id: 'hitbox', category: 'pvp', isHud: false },
  { id: 'crosshair', category: 'visual', isHud: false },
  { id: 'toggle_sprint', category: 'hud', isHud: true },
  { id: 'armor_status', category: 'hud', isHud: true },
  { id: 'potion_effects', category: 'hud', isHud: true },
  { id: 'fps', category: 'hud', isHud: true },
  { id: 'performance', category: 'misc', isHud: false },
];

const DEFAULT_HUD_POSITIONS: Record<HudModuleId, HudPos> = {
  toggle_sprint: { x: 0.025, y: 0.04 },
  potion_effects: { x: 0.025, y: 0.34 },
  armor_status: { x: 0.84, y: 0.64 },
  fps: { x: 0.84, y: 0.04 },
};

const DEFAULT_STATE: PreviewState = {
  langMode: 'en_us',
  customTitleScreen: true,
  defaultMenuView: 'hud_editor',
  compactGrid: false,
  menuKeybind: 'RSHIFT',
  favorites: {
    zoom: true,
    hitbox: true,
    crosshair: false,
    toggle_sprint: true,
    armor_status: false,
    potion_effects: false,
    fps: false,
    performance: true,
  },
  hudPositions: { ...DEFAULT_HUD_POSITIONS },
  modules: {
    zoom: {
      enabled: true,
      keybind: 'C',
      mode: 'hold',
      factor: 4.0,
      smoothZoom: true,
      smoothSpeed: 10.0,
      scrollZoom: true,
      smoothCamera: false,
    },
    hitbox: {
      enabled: true,
      keybind: 'NONE',
      target: 'all',
      color: { r: 255, g: 255, b: 255, a: 230 },
      aimHighlight: true,
      aimColor: { r: 255, g: 34, b: 34, a: 255 },
      hideEyeLook: true,
      damageHighlight: true,
      damageColor: { r: 255, g: 42, b: 0, a: 255 },
    },
    crosshair: {
      enabled: true,
      keybind: 'NONE',
      style: 'cross',
      size: 6,
      thickness: 2,
      gap: 3,
      outline: true,
      color: { r: 255, g: 255, b: 255, a: 255 },
      targetHighlight: true,
      targetColor: { r: 232, g: 59, b: 72, a: 255 },
      showThirdPerson: false,
    },
    toggle_sprint: {
      enabled: true,
      keybind: 'NONE',
      showHud: true,
      showBackground: true,
      scale: 1.0,
      textColor: { r: 255, g: 255, b: 255, a: 255 },
    },
    armor_status: {
      enabled: true,
      keybind: 'NONE',
      showDurability: true,
      percentage: false,
      showBackground: true,
      scale: 1.0,
    },
    potion_effects: {
      enabled: true,
      keybind: 'NONE',
      showName: true,
      compact: false,
      showBackground: true,
      scale: 1.0,
    },
    fps: {
      enabled: true,
      keybind: 'NONE',
      showBackground: true,
      scale: 1.0,
      textColor: { r: 255, g: 255, b: 255, a: 255 },
    },
    performance: {
      enabled: true,
      keybind: 'NONE',
      disableAllParticles: false,
      particleDistanceLimit: false,
      particleMaxDistance: 24,
      hideBlockBreakParticles: false,
      hideEntityShadows: false,
      hideEnchantGlint: false,
      hideWeather: false,
      limitUnfocusedFps: true,
      unfocusedFpsCap: 20,
    },
  },
};

function rgbaCss(c: RgbaColor): string {
  return `rgba(${c.r}, ${c.g}, ${c.b}, ${(c.a / 255).toFixed(3)})`;
}

function toHex(c: RgbaColor): string {
  const h = (n: number) => n.toString(16).padStart(2, '0').toUpperCase();
  return `#${h(c.r)}${h(c.g)}${h(c.b)}`;
}

function drawCrosshairToCanvas(
  ctx: CanvasRenderingContext2D,
  cx: number,
  cy: number,
  cfg: PreviewState['modules']['crosshair'],
  useTarget: boolean,
  scale: number
) {
  const c = useTarget ? cfg.targetColor : cfg.color;
  if (c.a === 0) return;

  const fillStyle = rgbaCss(c);
  const outlineStyle = `rgba(0, 0, 0, ${(c.a / 255).toFixed(3)})`;

  const sz = Math.round(cfg.size * scale);
  const th = Math.max(1, Math.round(cfg.thickness * scale));
  const gp = Math.round(cfg.gap * scale);
  const halfLow = Math.floor(th / 2);
  const halfHigh = th - halfLow;
  const outPx = Math.max(1, Math.round(scale));

  const rect = (x1: number, y1: number, x2: number, y2: number) => {
    if (x2 <= x1 || y2 <= y1) return;
    if (cfg.outline) {
      ctx.fillStyle = outlineStyle;
      ctx.fillRect(x1 - outPx, y1 - outPx, x2 - x1 + outPx * 2, y2 - y1 + outPx * 2);
    }
    ctx.fillStyle = fillStyle;
    ctx.fillRect(x1, y1, x2 - x1, y2 - y1);
  };

  if (cfg.style === 'dot') {
    const dotSize = Math.max(th, Math.min(sz, Math.round(10 * scale)));
    const dLow = Math.floor(dotSize / 2);
    const dHigh = dotSize - dLow;
    rect(cx - dLow, cy - dLow, cx + dHigh, cy + dHigh);
    return;
  }

  if (cfg.style === 'circle') {
    const r = Math.max(2 * scale, sz);
    if (cfg.outline) {
      ctx.beginPath();
      ctx.arc(cx, cy, r, 0, Math.PI * 2);
      ctx.strokeStyle = outlineStyle;
      ctx.lineWidth = th + outPx * 2;
      ctx.stroke();
    }
    ctx.beginPath();
    ctx.arc(cx, cy, r, 0, Math.PI * 2);
    ctx.strokeStyle = fillStyle;
    ctx.lineWidth = th;
    ctx.stroke();
    return;
  }

  rect(cx - gp - sz, cy - halfLow, cx - gp, cy + halfHigh);
  rect(cx + gp, cy - halfLow, cx + gp + sz, cy + halfHigh);
  rect(cx - halfLow, cy + gp, cx + halfHigh, cy + gp + sz);
  if (cfg.style !== 't_shape') {
    rect(cx - halfLow, cy - gp - sz, cx + halfHigh, cy - gp);
  }
  if (cfg.style === 'cross_dot') {
    rect(cx - halfLow, cy - halfLow, cx + halfHigh, cy + halfHigh);
  }
}

/** Crisp Feather-inspired flame-wing emblem matching FireTheme.drawEmblem */
const FireEmblem: React.FC<{ className?: string }> = ({ className = 'w-9 h-9' }) => (
  <svg viewBox="0 0 40 40" fill="none" className={className} aria-hidden="true">
    <path
      d="M27.5 4.5C20.5 7.2 14.5 14 13.5 22.8C13.2 25.4 13.8 28 15 30.2C18.5 26 22.8 22.2 27.2 16.5C28.8 14.3 29.8 11.4 29.5 8.5C29.3 6.8 28.6 5.4 27.5 4.5Z"
      fill="#FFFFFF"
    />
    <path
      d="M15.4 30.6C17.8 33.4 21.8 34.4 25.4 32.8C28.6 31.3 30.6 28.1 30.6 24.4C29.4 27.1 27 29.4 23.8 30.2C20.7 31 17.8 30.8 15.4 30.6Z"
      fill="#FFFFFF"
      fillOpacity="0.88"
    />
    <path
      d="M14.2 31.5L11.5 35.2"
      stroke="#E83B48"
      strokeWidth="2.2"
      strokeLinecap="round"
    />
    <circle cx="20.5" cy="24.5" r="1.3" fill="#E83B48" />
    <circle cx="24" cy="27" r="1" fill="#FFFFFF" />
    <circle cx="17.8" cy="27.2" r="0.9" fill="#FFFFFF" fillOpacity="0.7" />
  </svg>
);

const PlayerAvatar: React.FC = () => (
  <div className="w-5 h-5 bg-[#8E654B] border border-[#2C303D] grid grid-cols-4 grid-rows-4 overflow-hidden shrink-0">
    <div className="col-span-4 bg-[#3B2618]" />
    <div className="bg-[#3B2618]" />
    <div className="col-span-2 bg-[#C89B7B]" />
    <div className="bg-[#3B2618]" />
    <div className="bg-[#C89B7B]" />
    <div className="bg-[#23262F]" />
    <div className="bg-[#23262F]" />
    <div className="bg-[#C89B7B]" />
    <div className="col-span-4 bg-[#A8795B]" />
  </div>
);

const ModuleVectorIcon: React.FC<{ id: ModuleId; enabled: boolean }> = ({ id, enabled }) => {
  const color = enabled ? 'text-white' : 'text-[#676B78]';
  const cls = `w-9 h-9 transition-colors ${color}`;
  switch (id) {
    case 'zoom':
      return <ZoomIn className={cls} strokeWidth={1.75} />;
    case 'hitbox':
      return <Box className={cls} strokeWidth={1.75} />;
    case 'crosshair':
      return <Crosshair className={cls} strokeWidth={1.75} />;
    case 'toggle_sprint':
      return <Wind className={cls} strokeWidth={1.75} />;
    case 'armor_status':
      return <Shield className={cls} strokeWidth={1.75} />;
    case 'potion_effects':
      return <FlaskConical className={cls} strokeWidth={1.75} />;
    case 'fps':
      return <Gauge className={cls} strokeWidth={1.75} />;
    case 'performance':
      return <Zap className={cls} strokeWidth={1.75} />;
  }
};

export const FireClientPreview: React.FC = () => {
  const [screen, setScreen] = useState<ScreenView>('gui');
  const [guiTab, setGuiTab] = useState<GuiTab>('mods');
  const [state, setState] = useState<PreviewState>(DEFAULT_STATE);
  const [category, setCategory] = useState<CategoryFilter>('all');
  const [searchQuery, setSearchQuery] = useState('');
  const [favoritesOnly, setFavoritesOnly] = useState(false);
  const [activeSettings, setActiveSettings] = useState<ModuleId | null>(null);
  const [listeningTarget, setListeningTarget] = useState<ModuleId | 'menu' | null>(null);
  const [previewTargetColor, setPreviewTargetColor] = useState(false);
  const [liveHudMode, setLiveHudMode] = useState(false);
  const [hudHurtSim, setHudHurtSim] = useState(false);
  const [hudAimSim, setHudAimSim] = useState(false);
  const [clockLabel, setClockLabel] = useState('');
  const [draggingHud, setDraggingHud] = useState<{
    id: HudModuleId;
    offsetX: number;
    offsetY: number;
  } | null>(null);

  const emberCanvasRef = useRef<HTMLCanvasElement | null>(null);
  const crosshairPreviewRef = useRef<HTMLCanvasElement | null>(null);
  const hudCrosshairRef = useRef<HTMLCanvasElement | null>(null);
  const hudStageRef = useRef<HTMLDivElement | null>(null);

  const enBundle = useMemo(() => getLangBundle('en_us'), []);
  const viBundle = useMemo(() => getLangBundle('vi_vn'), []);

  const tr = (key: string, ...args: string[]): string => {
    const effective = state.langMode === 'vi_vn' ? 'vi_vn' : 'en_us';
    let raw = (effective === 'vi_vn' ? viBundle[key] : enBundle[key]) ?? enBundle[key] ?? key;
    for (const arg of args) {
      raw = raw.replace('%s', arg).replace('%d', arg);
    }
    return raw;
  };

  const langModeLabel = tr(`fireclient.lang.${state.langMode}`);

  const cycleLang = () => {
    setState((prev) => ({
      ...prev,
      langMode: prev.langMode === 'auto' ? 'en_us' : prev.langMode === 'en_us' ? 'vi_vn' : 'auto',
    }));
  };

  // Live clock string matching Screenshot 1 (YYYY/MM/DD hh:mm AM/PM)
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
    const timer = window.setInterval(updateClock, 15000);
    return () => window.clearInterval(timer);
  }, []);

  // Real keyboard + mouse listener when rebinding
  useEffect(() => {
    if (!listeningTarget) return;

    const assign = (label: string) => {
      if (listeningTarget === 'menu') {
        setState((prev) => ({ ...prev, menuKeybind: label }));
      } else {
        setState((prev) => ({
          ...prev,
          modules: {
            ...prev.modules,
            [listeningTarget]: {
              ...prev.modules[listeningTarget],
              keybind: label,
            },
          },
        }));
      }
      setListeningTarget(null);
    };

    const onKeyDown = (e: KeyboardEvent) => {
      e.preventDefault();
      e.stopPropagation();
      if (e.key === 'Escape' || e.key === 'Delete') {
        assign('NONE');
        return;
      }
      const map: Record<string, string> = {
        ShiftRight: 'RSHIFT',
        ShiftLeft: 'LSHIFT',
        ControlRight: 'RCTRL',
        ControlLeft: 'LCTRL',
        AltRight: 'RALT',
        AltLeft: 'LALT',
        Space: 'SPACE',
      };
      const label = map[e.code] || (e.key.length === 1 ? e.key.toUpperCase() : e.code.toUpperCase());
      assign(label);
    };

    const onMouseDown = (e: MouseEvent) => {
      if (e.button >= 2) {
        e.preventDefault();
        e.stopPropagation();
        assign(e.button === 2 ? 'RMB' : `MOUSE ${e.button + 1}`);
      }
    };

    window.addEventListener('keydown', onKeyDown, true);
    window.addEventListener('mousedown', onMouseDown, true);
    return () => {
      window.removeEventListener('keydown', onKeyDown, true);
      window.removeEventListener('mousedown', onMouseDown, true);
    };
  }, [listeningTarget]);

  // HUD Widget Dragging
  useEffect(() => {
    if (!draggingHud) return;
    const onPointerMove = (e: PointerEvent) => {
      const stage = hudStageRef.current;
      if (!stage) return;
      const rect = stage.getBoundingClientRect();
      const nx = Math.max(0.01, Math.min(0.82, (e.clientX - rect.left - draggingHud.offsetX) / rect.width));
      const ny = Math.max(0.02, Math.min(0.76, (e.clientY - rect.top - draggingHud.offsetY) / rect.height));
      setState((prev) => ({
        ...prev,
        hudPositions: {
          ...prev.hudPositions,
          [draggingHud.id]: { x: nx, y: ny },
        },
      }));
    };
    const onPointerUp = () => setDraggingHud(null);

    window.addEventListener('pointermove', onPointerMove);
    window.addEventListener('pointerup', onPointerUp);
    return () => {
      window.removeEventListener('pointermove', onPointerMove);
      window.removeEventListener('pointerup', onPointerUp);
    };
  }, [draggingHud]);

  // Animated dark atmospheric crimson ember background on Title Screen
  useEffect(() => {
    if (screen !== 'title') return;
    const canvas = emberCanvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    const particles = Array.from({ length: 34 }, (_, i) => ({
      x: ((i * 73) % 100) / 100,
      y: ((i * 41) % 100) / 100,
      speed: 0.03 + (i % 6) * 0.01,
      drift: ((i % 5) - 2) * 0.006,
      phase: i * 0.9,
      size: i % 4 === 0 ? 3 : 2,
      alpha: 0.24 + (i % 5) * 0.1,
    }));

    let raf = 0;
    let last = performance.now();

    const frame = (now: number) => {
      const dt = Math.min(0.05, (now - last) / 1000);
      last = now;
      const w = canvas.width;
      const h = canvas.height;

      const bgGrad = ctx.createLinearGradient(0, 0, 0, h);
      bgGrad.addColorStop(0, '#090A0F');
      bgGrad.addColorStop(0.6, '#0E1017');
      bgGrad.addColorStop(1, '#160C10');
      ctx.fillStyle = bgGrad;
      ctx.fillRect(0, 0, w, h);

      // Subtle blurred architectural world silhouette suggestion
      const vignette = ctx.createRadialGradient(w * 0.5, h * 0.45, 40, w * 0.5, h * 0.5, w * 0.65);
      vignette.addColorStop(0, 'rgba(38, 44, 58, 0.22)');
      vignette.addColorStop(1, 'rgba(5, 6, 9, 0.85)');
      ctx.fillStyle = vignette;
      ctx.fillRect(0, 0, w, h);

      const glow = ctx.createLinearGradient(0, h * 0.62, 0, h);
      glow.addColorStop(0, 'rgba(217, 43, 58, 0)');
      glow.addColorStop(1, 'rgba(217, 43, 58, 0.16)');
      ctx.fillStyle = glow;
      ctx.fillRect(0, h * 0.62, w, h * 0.38);

      for (const p of particles) {
        p.y -= p.speed * dt;
        p.x += (p.drift + Math.sin(now / 750 + p.phase) * 0.006) * dt;
        if (p.y < -0.02) {
          p.y = 1.02;
          p.x = (p.x + 0.37) % 1;
        }
        if (p.x < 0) p.x += 1;
        if (p.x > 1) p.x -= 1;

        const a = Math.max(0, Math.min(1, p.alpha * p.y * (0.75 + 0.25 * Math.sin(now / 260 + p.phase))));
        ctx.fillStyle = `rgba(232, 59, 72, ${a.toFixed(3)})`;
        ctx.fillRect(Math.round(p.x * w), Math.round(p.y * h), p.size, p.size);
      }
      raf = requestAnimationFrame(frame);
    };

    raf = requestAnimationFrame(frame);
    return () => cancelAnimationFrame(raf);
  }, [screen]);

  // Crosshair Live Preview inside Crosshair Settings
  useEffect(() => {
    if (screen !== 'gui' || activeSettings !== 'crosshair') return;
    const canvas = crosshairPreviewRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    const w = canvas.width;
    const h = canvas.height;
    ctx.clearRect(0, 0, w, h);
    ctx.fillStyle = '#28303D';
    ctx.fillRect(0, 0, w / 2, h);
    ctx.fillStyle = '#13151B';
    ctx.fillRect(w / 2, 0, w / 2, h);
    drawCrosshairToCanvas(ctx, Math.round(w / 2), Math.round(h / 2), state.modules.crosshair, previewTargetColor, 2);
  }, [screen, activeSettings, state.modules.crosshair, previewTargetColor]);

  // Live Combat HUD Crosshair Canvas
  useEffect(() => {
    if (screen !== 'hud_editor' || !liveHudMode) return;
    const canvas = hudCrosshairRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;
    const w = canvas.width;
    const h = canvas.height;
    ctx.clearRect(0, 0, w, h);
    if (state.modules.crosshair.enabled) {
      drawCrosshairToCanvas(
        ctx,
        Math.round(w / 2),
        Math.round(h / 2),
        state.modules.crosshair,
        hudAimSim && state.modules.crosshair.targetHighlight,
        2
      );
    } else {
      ctx.fillStyle = 'rgba(255,255,255,0.9)';
      ctx.fillRect(w / 2 - 10, h / 2 - 1, 20, 2);
      ctx.fillRect(w / 2 - 1, h / 2 - 10, 2, 20);
    }
  }, [screen, liveHudMode, state.modules.crosshair, hudAimSim]);

  const formatKey = (k: string) =>
    k === 'NONE' ? tr('fireclient.ui.key_format', tr('fireclient.ui.key_none')) : tr('fireclient.ui.key_format', k);

  const toggleModule = (modId: ModuleId) => {
    setState((prev) => ({
      ...prev,
      modules: {
        ...prev.modules,
        [modId]: { ...prev.modules[modId], enabled: !prev.modules[modId].enabled },
      },
    }));
  };

  const toggleFavorite = (modId: ModuleId) => {
    setState((prev) => ({
      ...prev,
      favorites: { ...prev.favorites, [modId]: !prev.favorites[modId] },
    }));
  };

  const openModuleSettings = (modId: ModuleId) => {
    setListeningTarget(null);
    setGuiTab('mods');
    setActiveSettings(modId);
    setScreen('gui');
  };

  const resetHudPositions = () => {
    setState((prev) => ({ ...prev, hudPositions: { ...DEFAULT_HUD_POSITIONS } }));
  };

  const filteredModules = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return MODULE_META.filter((m) => {
      if (category !== 'all' && m.category !== category) return false;
      if (favoritesOnly && !state.favorites[m.id]) return false;
      if (q) {
        const name = tr(`fireclient.module.${m.id}.name`).toLowerCase();
        const desc = tr(`fireclient.module.${m.id}.desc`).toLowerCase();
        if (!name.includes(q) && !desc.includes(q) && !m.id.includes(q)) return false;
      }
      return true;
    });
  }, [category, favoritesOnly, searchQuery, state.favorites, state.langMode]);

  const renderRgbaSliders = (
    label: string,
    color: RgbaColor,
    onChange: (next: RgbaColor) => void
  ) => (
    <div className="bg-[#14171F] border border-[#242834] rounded-md p-3.5 space-y-2.5">
      <div className="flex items-center justify-between">
        <span className="text-sm font-medium text-white">{label}</span>
        <div className="flex items-center gap-2.5">
          <span className="font-mono text-xs text-[#9EA3B0] tabular-nums">
            {toHex(color)} ({color.a})
          </span>
          <span
            className="w-7 h-3.5 border border-[#2D3242] rounded-xs inline-block"
            style={{ backgroundColor: rgbaCss(color) }}
          />
        </div>
      </div>
      {(
        [
          ['r', tr('fireclient.ui.color_r'), '#E84545'],
          ['g', tr('fireclient.ui.color_g'), '#3ECF6E'],
          ['b', tr('fireclient.ui.color_b'), '#4C8DFF'],
          ['a', tr('fireclient.ui.color_a'), '#E6E6EE'],
        ] as const
      ).map(([ch, chLabel, accent]) => (
        <div key={ch} className="grid grid-cols-[28px_1fr_34px] items-center gap-3">
          <span className="text-xs text-[#9EA3B0]">{chLabel}</span>
          <input
            type="range"
            min={0}
            max={255}
            value={color[ch]}
            onChange={(e) => onChange({ ...color, [ch]: Number(e.target.value) })}
            className="w-full h-1.5 cursor-pointer"
            style={{ accentColor: accent }}
          />
          <span className="font-mono text-xs text-right text-white tabular-nums">{color[ch]}</span>
        </div>
      ))}
    </div>
  );

  const renderBooleanRow = (label: string, value: boolean, onToggle: () => void) => (
    <div className="bg-[#14171F] border border-[#242834] rounded-md px-3.5 py-2.5 flex items-center justify-between gap-4">
      <span className="text-sm text-white">{label}</span>
      <button
        onClick={onToggle}
        className={`px-3.5 h-7 rounded text-xs font-semibold transition-colors cursor-pointer ${
          value
            ? 'bg-[#1E8242] hover:bg-[#24964E] text-white'
            : 'bg-[#1E212B] hover:bg-[#272B38] text-[#9EA3B0]'
        }`}
      >
        {tr(value ? 'fireclient.ui.on' : 'fireclient.ui.off')}
      </button>
    </div>
  );

  const renderSliderRow = (
    label: string,
    value: number,
    min: number,
    max: number,
    step: number,
    display: string,
    onChange: (val: number) => void
  ) => (
    <div className="bg-[#14171F] border border-[#242834] rounded-md px-3.5 py-2.5 space-y-2">
      <div className="flex justify-between text-sm">
        <span className="text-white">{label}</span>
        <span className="font-mono text-[#E83B48] tabular-nums">{display}</span>
      </div>
      <input
        type="range"
        min={min}
        max={max}
        step={step}
        value={value}
        onChange={(e) => onChange(Number(e.target.value))}
        className="w-full accent-[#D92B3A] cursor-pointer"
      />
    </div>
  );

  const startHudDrag = (e: React.PointerEvent, id: HudModuleId) => {
    if (liveHudMode) return;
    const target = e.currentTarget as HTMLElement;
    const rect = target.getBoundingClientRect();
    setDraggingHud({
      id,
      offsetX: e.clientX - rect.left,
      offsetY: e.clientY - rect.top,
    });
  };

  const renderHudWidgetFrame = (
    id: HudModuleId,
    title: string,
    content: React.ReactNode
  ) => {
    const enabled = state.modules[id].enabled;
    if (!enabled) return null;
    const pos = state.hudPositions[id];
    const isDragging = draggingHud?.id === id;

    return (
      <div
        key={id}
        onPointerDown={(e) => startHudDrag(e, id)}
        style={{
          left: `${(pos.x * 100).toFixed(2)}%`,
          top: `${(pos.y * 100).toFixed(2)}%`,
        }}
        className={`absolute z-20 select-none ${
          liveHudMode
            ? ''
            : `cursor-grab active:cursor-grabbing group ${isDragging ? 'z-30' : ''}`
        }`}
      >
        {!liveHudMode && (
          <div className="text-[11px] font-medium text-white/90 drop-shadow mb-1 pl-0.5">
            {title}
          </div>
        )}
        <div
          className={`relative rounded-xs transition-colors ${
            liveHudMode
              ? ''
              : `border ${
                  isDragging
                    ? 'border-[#3CCBFF] bg-[#161B26]/80'
                    : 'border-white/30 bg-[#121620]/65 group-hover:border-white/60'
                } pb-5`
          }`}
        >
          {content}

          {!liveHudMode && (
            <>
              <button
                type="button"
                title={tr('fireclient.ui.settings')}
                onPointerDown={(e) => e.stopPropagation()}
                onClick={(e) => {
                  e.stopPropagation();
                  openModuleSettings(id);
                }}
                className="absolute bottom-1 left-1 w-4 h-4 rounded-xs bg-[#1E9ED8] hover:bg-[#38B6F0] text-white flex items-center justify-center cursor-pointer shadow"
              >
                <Settings className="w-2.5 h-2.5" />
              </button>
              <button
                type="button"
                title={tr('fireclient.ui.off')}
                onPointerDown={(e) => e.stopPropagation()}
                onClick={(e) => {
                  e.stopPropagation();
                  toggleModule(id);
                }}
                className="absolute bottom-1 right-1 w-4 h-4 rounded-full bg-[#D92B3A] hover:bg-[#F04352] text-white flex items-center justify-center cursor-pointer shadow"
              >
                <Minus className="w-2.5 h-2.5" strokeWidth={3} />
              </button>
            </>
          )}
        </div>
      </div>
    );
  };

  return (
    <div className="space-y-4">
      {/* Screen switcher toolbar */}
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="inline-flex items-center gap-1 p-1 bg-[#12141B] border border-[#242834] rounded-md">
          {(
            [
              ['title', 'Title Screen'],
              ['gui', 'Mod Menu'],
              ['hud_editor', 'HUD Layout Editor'],
              ['pause', 'Pause Menu'],
            ] as const
          ).map(([id, label]) => (
            <button
              key={id}
              onClick={() => setScreen(id)}
              className={`px-3.5 py-1.5 text-xs font-medium rounded transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                screen === id
                  ? 'bg-[#D92B3A] text-white'
                  : 'text-[#A0A4B2] hover:text-white hover:bg-[#1C202B]'
              }`}
            >
              {label}
            </button>
          ))}
        </div>

        <div className="flex items-center gap-3 text-xs text-[#A0A4B2]">
          <span>Interactive Feather-style client simulator</span>
          <span aria-hidden="true">·</span>
          <button
            onClick={cycleLang}
            className="text-white hover:text-[#E83B48] transition-colors font-medium cursor-pointer whitespace-nowrap"
          >
            {tr('fireclient.lang.switcher', langModeLabel)}
          </button>
        </div>
      </div>

      {/* Main 16:9 Minecraft Viewport Simulator */}
      <div className="relative w-full min-h-[580px] bg-[#090A0E] border border-[#242834] rounded-md overflow-hidden select-none">
        {/* 1. FireTitleScreen Simulator (Screenshot 2) */}
        {screen === 'title' && (
          <div className="relative w-full h-[580px] flex flex-col items-center justify-center">
            <canvas
              ref={emberCanvasRef}
              width={960}
              height={580}
              className="absolute inset-0 w-full h-full object-cover"
            />

            {/* Top-Right Profile & Utility Bar */}
            <div className="absolute top-3.5 right-4 z-20 flex items-center gap-1.5">
              <div className="h-8 px-2.5 rounded bg-[#14171F]/90 border border-[#262A36] flex items-center gap-2 text-xs font-semibold text-white">
                <PlayerAvatar />
                <span className="tracking-wide">PLAYER</span>
              </div>
              <button
                onClick={() => {
                  setGuiTab('mods');
                  setActiveSettings(null);
                  setScreen('gui');
                }}
                title={tr('fireclient.tab.mods')}
                className="w-8 h-8 rounded bg-[#14171F]/90 hover:bg-[#222836] border border-[#262A36] text-white/90 flex items-center justify-center transition-colors cursor-pointer"
              >
                <LayoutGrid className="w-3.5 h-3.5" />
              </button>
              <button
                onClick={() => {
                  setLiveHudMode(false);
                  setScreen('hud_editor');
                }}
                title={tr('fireclient.tab.hud')}
                className="w-8 h-8 rounded bg-[#14171F]/90 hover:bg-[#222836] border border-[#262A36] text-white/90 flex items-center justify-center transition-colors cursor-pointer"
              >
                <Move className="w-3.5 h-3.5" />
              </button>
              <button
                onClick={cycleLang}
                title={tr('fireclient.title.language', langModeLabel)}
                className="w-8 h-8 rounded bg-[#14171F]/90 hover:bg-[#222836] border border-[#262A36] text-white/90 flex items-center justify-center transition-colors cursor-pointer"
              >
                <Globe className="w-3.5 h-3.5" />
              </button>
              <button
                onClick={() => {
                  setGuiTab('settings');
                  setActiveSettings(null);
                  setScreen('gui');
                }}
                title={tr('fireclient.tab.settings')}
                className="w-8 h-8 rounded bg-[#14171F]/90 hover:bg-[#222836] border border-[#262A36] text-white/90 flex items-center justify-center transition-colors cursor-pointer"
              >
                <Settings className="w-3.5 h-3.5" />
              </button>
            </div>

            {/* Centered Emblem + Stack */}
            <div className="relative z-10 flex flex-col items-center w-full max-w-[270px] px-4">
              <div className="flex items-center gap-3 mb-7">
                <FireEmblem className="w-11 h-11 drop-shadow" />
                <div className="font-display text-2xl tracking-[0.1em] leading-none flex items-center gap-1.5">
                  <span className="font-bold text-white">FIRE</span>
                  <span className="font-normal text-[#C6CBD8]">CLIENT</span>
                </div>
              </div>

              <div className="w-full space-y-2.5">
                <button
                  onClick={() => {
                    setLiveHudMode(true);
                    setScreen('hud_editor');
                  }}
                  className="w-full h-11 rounded bg-[#14171F]/88 hover:bg-gradient-to-b hover:from-[#2A3342] hover:to-[#1C222D] border border-[#252A36] hover:border-[#49556B] text-xs font-semibold text-white flex items-center justify-center gap-2 transition-all cursor-pointer"
                >
                  <User className="w-3.5 h-3.5 text-white/90" />
                  <span>{tr('fireclient.title.singleplayer')}</span>
                </button>
                <button
                  onClick={() => {
                    setLiveHudMode(true);
                    setScreen('hud_editor');
                  }}
                  className="w-full h-11 rounded bg-[#14171F]/88 hover:bg-gradient-to-b hover:from-[#2A3342] hover:to-[#1C222D] border border-[#252A36] hover:border-[#49556B] text-xs font-semibold text-white flex items-center justify-center gap-2 transition-all cursor-pointer"
                >
                  <Users className="w-3.5 h-3.5 text-white/90" />
                  <span>{tr('fireclient.title.multiplayer')}</span>
                </button>
                <button
                  onClick={() => setScreen('pause')}
                  className="w-full h-11 rounded bg-[#14171F]/88 hover:bg-gradient-to-b hover:from-[#2A3342] hover:to-[#1C222D] border border-[#252A36] hover:border-[#49556B] text-xs font-semibold text-white flex items-center justify-center gap-2 transition-all cursor-pointer"
                >
                  <SlidersHorizontal className="w-3.5 h-3.5 text-white/90" />
                  <span>{tr('fireclient.title.options')}</span>
                </button>
                <button
                  onClick={cycleLang}
                  className="w-full h-11 rounded bg-[#14171F]/88 hover:bg-gradient-to-b hover:from-[#2A3342] hover:to-[#1C222D] border border-[#252A36] hover:border-[#49556B] text-xs font-semibold text-white flex items-center justify-center gap-2 transition-all cursor-pointer"
                >
                  <Globe className="w-3.5 h-3.5 text-white/90" />
                  <span>{tr('fireclient.title.language', langModeLabel)}</span>
                </button>

                {/* Primary Feather Crimson Gradient CTA */}
                <button
                  onClick={() => {
                    setGuiTab('mods');
                    setActiveSettings(null);
                    setScreen('gui');
                  }}
                  className="w-full h-11 rounded bg-gradient-to-r from-[#DF2F3E] via-[#B4212F] to-[#56141C] hover:brightness-110 border border-[#E84855]/70 text-xs font-bold tracking-wider text-white flex items-center justify-center gap-2 transition-all cursor-pointer shadow-lg shadow-[#D92B3A]/20"
                >
                  <LayoutGrid className="w-3.5 h-3.5" />
                  <span>{tr('fireclient.title.settings')}</span>
                </button>
              </div>
            </div>

            {/* Bottom Quit Game + Watermarks */}
            <div className="absolute bottom-5 left-1/2 -translate-x-1/2 z-10">
              <button
                onClick={() => setScreen('title')}
                className="px-6 h-8 rounded bg-[#231014]/90 hover:bg-[#3A161D] border border-[#6E202B] text-[11px] font-semibold tracking-wider text-[#E88A92] hover:text-white flex items-center gap-1.5 transition-colors cursor-pointer"
              >
                <Power className="w-3 h-3" />
                <span>{tr('fireclient.title.quit')}</span>
              </button>
            </div>
            <div className="absolute bottom-3 left-4 right-4 flex items-center justify-between text-[11px] text-[#8E93A2] z-10 pointer-events-none">
              <span>{tr('fireclient.watermark')}</span>
              <span>{tr('fireclient.copyright')}</span>
            </div>
          </div>
        )}

        {/* 2. Feather-Style Mod Menu & Settings Simulator (Screenshot 1) */}
        {screen === 'gui' && (
          <div className="relative w-full min-h-[580px] flex flex-col bg-[#08090D]">
            {/* Subtle blurred in-game backdrop */}
            <div className="absolute inset-0 bg-[radial-gradient(ellipse_at_20%_30%,rgba(46,98,136,0.22),transparent_55%),radial-gradient(ellipse_at_85%_70%,rgba(48,108,58,0.2),transparent_50%),linear-gradient(180deg,#0A0C12_0%,#08090D_100%)]" />

            {/* Full-Width Top Header Bar */}
            <div className="relative z-10 h-13 px-5 flex items-center justify-between border-b border-white/5 bg-[#0C0E14]/80 backdrop-blur-sm">
              <div className="flex items-center gap-3">
                <FireEmblem className="w-7 h-7" />
                <span className="font-display font-bold tracking-wider text-sm text-white">
                  {guiTab === 'mods' ? tr('fireclient.tab.mods') : tr('fireclient.tab.settings')}
                </span>
                <div className="hidden sm:flex items-center gap-1.5 px-2.5 h-6 rounded bg-[#141720] border border-[#232734] text-[11px] font-mono text-[#D2D6E2] tabular-nums">
                  <Clock className="w-3 h-3 text-[#9EA3B0]" />
                  <span>{clockLabel}</span>
                </div>
              </div>

              <div className="flex items-center gap-1.5">
                <div className="h-8 px-2.5 rounded bg-[#141720] border border-[#232734] flex items-center gap-2 text-xs font-semibold text-white">
                  <PlayerAvatar />
                  <span>PLAYER</span>
                </div>
                <button
                  onClick={cycleLang}
                  title={tr('fireclient.lang.switcher', langModeLabel)}
                  className="w-8 h-8 rounded bg-[#141720] hover:bg-[#1E2330] border border-[#232734] text-white/90 flex items-center justify-center cursor-pointer"
                >
                  <Globe className="w-3.5 h-3.5" />
                </button>
                <button
                  onClick={() => {
                    setGuiTab('settings');
                    setActiveSettings(null);
                  }}
                  title={tr('fireclient.tab.settings')}
                  className={`w-8 h-8 rounded border flex items-center justify-center cursor-pointer ${
                    guiTab === 'settings'
                      ? 'bg-[#D92B3A] border-[#E83B48] text-white'
                      : 'bg-[#141720] hover:bg-[#1E2330] border-[#232734] text-white/90'
                  }`}
                >
                  <Settings className="w-3.5 h-3.5" />
                </button>
                <button
                  onClick={() => {
                    setLiveHudMode(false);
                    setScreen('hud_editor');
                  }}
                  title={tr('fireclient.tab.hud')}
                  className="w-8 h-8 rounded bg-[#141720] hover:bg-[#1E2330] border border-[#232734] text-white/90 flex items-center justify-center cursor-pointer"
                >
                  <Move className="w-3.5 h-3.5" />
                </button>
              </div>
            </div>

            {/* Centered Floating Tab Strip + Modal Card */}
            <div className="relative z-10 flex-1 flex flex-col items-center justify-start px-4 py-5">
              <div className="w-full max-w-[860px] space-y-2.5">
                {/* Floating Top Tab Strip */}
                <div className="flex items-center justify-between gap-2">
                  <div className="flex items-center gap-1.5">
                    <button
                      onClick={() => {
                        setGuiTab('mods');
                        setActiveSettings(null);
                      }}
                      className={`h-9 px-4 rounded text-xs font-bold tracking-wider flex items-center gap-2 transition-colors cursor-pointer ${
                        guiTab === 'mods'
                          ? 'bg-[#D92B3A] text-white shadow-md shadow-[#D92B3A]/25'
                          : 'bg-[#141720] hover:bg-[#1E2330] border border-[#232734] text-[#C8CDD8]'
                      }`}
                    >
                      <LayoutGrid className="w-3.5 h-3.5" />
                      <span>{tr('fireclient.tab.mods')}</span>
                    </button>

                    <button
                      onClick={() => {
                        setGuiTab('settings');
                        setActiveSettings(null);
                      }}
                      title={tr('fireclient.tab.settings')}
                      className={`w-9 h-9 rounded border flex items-center justify-center transition-colors cursor-pointer ${
                        guiTab === 'settings'
                          ? 'bg-[#D92B3A] border-[#E83B48] text-white'
                          : 'bg-[#141720] hover:bg-[#1E2330] border-[#232734] text-[#C8CDD8]'
                      }`}
                    >
                      <Settings className="w-4 h-4" />
                    </button>

                    <button
                      onClick={() => {
                        setLiveHudMode(false);
                        setScreen('hud_editor');
                      }}
                      title={tr('fireclient.tab.hud')}
                      className="w-9 h-9 rounded bg-[#141720] hover:bg-[#1E2330] border border-[#232734] text-[#C8CDD8] flex items-center justify-center transition-colors cursor-pointer"
                    >
                      <Move className="w-4 h-4" />
                    </button>

                    <button
                      onClick={cycleLang}
                      title={tr('fireclient.lang.switcher', langModeLabel)}
                      className="h-9 px-3 rounded bg-[#141720] hover:bg-[#1E2330] border border-[#232734] text-xs font-medium text-[#C8CDD8] hover:text-white flex items-center gap-1.5 transition-colors cursor-pointer"
                    >
                      <Globe className="w-3.5 h-3.5" />
                      <span>{langModeLabel}</span>
                    </button>
                  </div>

                  {/* Crimson-bordered Close Button */}
                  <button
                    onClick={() => setScreen('title')}
                    title={tr('fireclient.ui.close')}
                    className="w-9 h-9 rounded bg-[#1F1216] hover:bg-[#3A171F] border border-[#9E2431] text-[#E85460] hover:text-white flex items-center justify-center transition-colors cursor-pointer"
                  >
                    <X className="w-4 h-4" />
                  </button>
                </div>

                {/* Main Obsidian Panel */}
                <div className="bg-[#0F1117]/95 border border-[#222633] rounded-md shadow-2xl overflow-hidden">
                  {guiTab === 'mods' && activeSettings === null && (
                    <>
                      {/* Filter Pills + Search + Favorites + Grid Density Sub-bar */}
                      <div className="px-4 py-3 border-b border-[#1E222E] flex flex-wrap items-center justify-between gap-3">
                        <div className="flex flex-wrap items-center gap-1.5">
                          {(['all', 'pvp', 'hud', 'visual', 'misc'] as const).map((cat) => (
                            <button
                              key={cat}
                              onClick={() => setCategory(cat)}
                              className={`h-7 px-3.5 rounded text-xs font-semibold transition-colors cursor-pointer ${
                                category === cat
                                  ? 'bg-[#D92B3A] text-white'
                                  : 'bg-[#171A24] hover:bg-[#222736] text-[#9EA3B0] hover:text-white'
                              }`}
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
                              className="w-40 sm:w-48 h-7 pl-8 pr-2.5 rounded bg-[#161922] border border-[#242836] focus:border-[#D92B3A] focus:outline-none text-xs text-white placeholder:text-[#6D7280]"
                            />
                          </div>
                          <button
                            onClick={() => setFavoritesOnly((v) => !v)}
                            title="Favorites"
                            className={`w-7 h-7 rounded border flex items-center justify-center transition-colors cursor-pointer ${
                              favoritesOnly
                                ? 'bg-[#D92B3A]/20 border-[#D92B3A] text-[#E83B48]'
                                : 'bg-[#161922] border-[#242836] text-[#8E93A2] hover:text-white'
                            }`}
                          >
                            <Heart className={`w-3.5 h-3.5 ${favoritesOnly ? 'fill-current' : ''}`} />
                          </button>
                          <button
                            onClick={() => setState((p) => ({ ...p, compactGrid: !p.compactGrid }))}
                            title="Grid Density"
                            className="w-7 h-7 rounded bg-[#161922] hover:bg-[#202432] border border-[#242836] text-[#8E93A2] hover:text-white flex items-center justify-center transition-colors cursor-pointer"
                          >
                            <Grid2x2 className="w-3.5 h-3.5" />
                          </button>
                        </div>
                      </div>

                      {/* 4-Column (or 3-Column) Module Cards Grid */}
                      <div className="p-4 max-h-[430px] overflow-y-auto">
                        {filteredModules.length === 0 ? (
                          <div className="py-16 text-center text-xs text-[#8E93A2]">
                            {tr('fireclient.ui.no_modules_match')}
                          </div>
                        ) : (
                          <div
                            className={`grid gap-3 ${
                              state.compactGrid
                                ? 'grid-cols-1 sm:grid-cols-2 md:grid-cols-3'
                                : 'grid-cols-1 sm:grid-cols-2 md:grid-cols-4'
                            }`}
                          >
                            {filteredModules.map((meta) => {
                              const mod = state.modules[meta.id];
                              const isFav = state.favorites[meta.id];
                              return (
                                <div
                                  key={meta.id}
                                  className="group bg-[#14171F] hover:bg-[#1B202C] border border-[#222634] hover:border-[#343C52] rounded-md p-3 flex flex-col justify-between min-h-[144px] transition-all"
                                >
                                  {/* Card Top: Name + Favorite Heart */}
                                  <div className="flex items-start justify-between gap-2">
                                    <span
                                      className={`text-xs font-semibold truncate ${
                                        mod.enabled ? 'text-white' : 'text-[#8E93A2]'
                                      }`}
                                    >
                                      {tr(`fireclient.module.${meta.id}.name`)}
                                    </span>
                                    <button
                                      onClick={() => toggleFavorite(meta.id)}
                                      className={`transition-colors cursor-pointer ${
                                        isFav ? 'text-[#E83B48]' : 'text-[#4D5262] hover:text-[#9EA3B0]'
                                      }`}
                                    >
                                      <Heart className={`w-3.5 h-3.5 ${isFav ? 'fill-current' : ''}`} />
                                    </button>
                                  </div>

                                  {/* Card Center: Large Crisp Vector Icon */}
                                  <div
                                    onClick={() => toggleModule(meta.id)}
                                    className="my-3 flex items-center justify-center cursor-pointer"
                                  >
                                    <ModuleVectorIcon id={meta.id} enabled={mod.enabled} />
                                  </div>

                                  {/* Card Bottom: Gear Settings Button + Green Enabled / Dark Disabled Pill */}
                                  <div className="flex items-center gap-1.5">
                                    <button
                                      onClick={() => openModuleSettings(meta.id)}
                                      title={tr('fireclient.ui.settings')}
                                      className="w-7 h-7 rounded bg-[#1E222E] hover:bg-[#2A3040] text-[#A0A5B4] hover:text-white flex items-center justify-center transition-colors cursor-pointer shrink-0"
                                    >
                                      <Settings className="w-3.5 h-3.5" />
                                    </button>
                                    <button
                                      onClick={() => toggleModule(meta.id)}
                                      className={`flex-1 h-7 rounded text-xs font-semibold transition-colors cursor-pointer ${
                                        mod.enabled
                                          ? 'bg-[#1E8242] hover:bg-[#24964E] text-white'
                                          : 'bg-[#1D202A] hover:bg-[#262B38] text-[#7D8291]'
                                      }`}
                                    >
                                      {tr(mod.enabled ? 'fireclient.ui.on' : 'fireclient.ui.off')}
                                    </button>
                                  </div>
                                </div>
                              );
                            })}
                          </div>
                        )}
                      </div>
                    </>
                  )}

                  {/* Dedicated Module Settings View */}
                  {guiTab === 'mods' && activeSettings !== null && (
                    <div className="p-4 max-h-[475px] overflow-y-auto space-y-4">
                      <div className="flex flex-wrap items-center justify-between gap-2 pb-3 border-b border-[#1E222E]">
                        <button
                          onClick={() => {
                            setActiveSettings(null);
                            setListeningTarget(null);
                          }}
                          className="px-3 h-7 rounded text-xs bg-[#171A24] hover:bg-[#222736] border border-[#262B3A] text-white cursor-pointer"
                        >
                          {tr('fireclient.ui.back')}
                        </button>

                        <div className="flex items-center gap-2">
                          <button
                            onClick={() =>
                              setState((prev) => ({
                                ...prev,
                                modules: {
                                  ...prev.modules,
                                  [activeSettings]: DEFAULT_STATE.modules[activeSettings],
                                },
                              }))
                            }
                            className="px-2.5 h-7 rounded text-xs bg-[#171A24] hover:bg-[#222736] border border-[#262B3A] text-[#A0A5B4] hover:text-white cursor-pointer"
                          >
                            {tr('fireclient.ui.reset_defaults')}
                          </button>
                          <button
                            onClick={() =>
                              setListeningTarget(listeningTarget === activeSettings ? null : activeSettings)
                            }
                            className={`px-2.5 h-7 rounded text-xs font-mono border cursor-pointer ${
                              listeningTarget === activeSettings
                                ? 'bg-[#D92B3A]/20 border-[#D92B3A] text-[#FF8C96]'
                                : 'bg-[#171A24] border-[#262B3A] hover:border-[#D92B3A] text-white'
                            }`}
                          >
                            {listeningTarget === activeSettings
                              ? tr('fireclient.ui.listening')
                              : formatKey(state.modules[activeSettings].keybind)}
                          </button>
                          <button
                            onClick={() => toggleModule(activeSettings)}
                            className={`px-3.5 h-7 rounded text-xs font-semibold cursor-pointer ${
                              state.modules[activeSettings].enabled
                                ? 'bg-[#1E8242] hover:bg-[#24964E] text-white'
                                : 'bg-[#1E212B] text-[#9EA3B0]'
                            }`}
                          >
                            {tr(state.modules[activeSettings].enabled ? 'fireclient.ui.on' : 'fireclient.ui.off')}
                          </button>
                        </div>
                      </div>

                      <div>
                        <div className="text-base font-semibold text-white">
                          {tr(`fireclient.module.${activeSettings}.name`)}
                        </div>
                        <div className="text-xs text-[#9EA3B0] mt-0.5">
                          {tr(`fireclient.module.${activeSettings}.desc`)}
                        </div>
                      </div>

                      {/* Zoom Settings */}
                      {activeSettings === 'zoom' && (
                        <div className="space-y-2.5">
                          <div className="bg-[#14171F] border border-[#242834] rounded-md px-3.5 py-2.5 flex items-center justify-between">
                            <span className="text-sm text-white">{tr('fireclient.setting.zoom.mode')}</span>
                            <button
                              onClick={() =>
                                setState((p) => ({
                                  ...p,
                                  modules: {
                                    ...p.modules,
                                    zoom: { ...p.modules.zoom, mode: p.modules.zoom.mode === 'hold' ? 'toggle' : 'hold' },
                                  },
                                }))
                              }
                              className="px-3 h-7 rounded text-xs bg-[#1C202B] border border-[#2C3242] hover:border-[#D92B3A] text-white cursor-pointer"
                            >
                              {tr(`fireclient.setting.zoom.mode.${state.modules.zoom.mode}`)}
                            </button>
                          </div>
                          {renderSliderRow(
                            tr('fireclient.setting.zoom.factor'),
                            state.modules.zoom.factor,
                            2,
                            10,
                            0.25,
                            `${state.modules.zoom.factor.toFixed(2)}x`,
                            (val) =>
                              setState((p) => ({
                                ...p,
                                modules: { ...p.modules, zoom: { ...p.modules.zoom, factor: val } },
                              }))
                          )}
                          {renderBooleanRow(tr('fireclient.setting.zoom.smooth'), state.modules.zoom.smoothZoom, () =>
                            setState((p) => ({
                              ...p,
                              modules: { ...p.modules, zoom: { ...p.modules.zoom, smoothZoom: !p.modules.zoom.smoothZoom } },
                            }))
                          )}
                          {renderSliderRow(
                            tr('fireclient.setting.zoom.smooth_speed'),
                            state.modules.zoom.smoothSpeed,
                            2,
                            25,
                            0.5,
                            state.modules.zoom.smoothSpeed.toFixed(1),
                            (val) =>
                              setState((p) => ({
                                ...p,
                                modules: { ...p.modules, zoom: { ...p.modules.zoom, smoothSpeed: val } },
                              }))
                          )}
                          {renderBooleanRow(tr('fireclient.setting.zoom.scroll'), state.modules.zoom.scrollZoom, () =>
                            setState((p) => ({
                              ...p,
                              modules: { ...p.modules, zoom: { ...p.modules.zoom, scrollZoom: !p.modules.zoom.scrollZoom } },
                            }))
                          )}
                          {renderBooleanRow(tr('fireclient.setting.zoom.smooth_camera'), state.modules.zoom.smoothCamera, () =>
                            setState((p) => ({
                              ...p,
                              modules: {
                                ...p.modules,
                                zoom: { ...p.modules.zoom, smoothCamera: !p.modules.zoom.smoothCamera },
                              },
                            }))
                          )}
                        </div>
                      )}

                      {/* Hitbox Settings */}
                      {activeSettings === 'hitbox' && (
                        <div className="space-y-2.5">
                          <div className="bg-[#14171F] border border-[#242834] rounded-md px-3.5 py-2.5 flex items-center justify-between">
                            <span className="text-sm text-white">{tr('fireclient.setting.hitbox.target')}</span>
                            <button
                              onClick={() =>
                                setState((p) => ({
                                  ...p,
                                  modules: {
                                    ...p.modules,
                                    hitbox: {
                                      ...p.modules.hitbox,
                                      target: p.modules.hitbox.target === 'players' ? 'all' : 'players',
                                    },
                                  },
                                }))
                              }
                              className="px-3 h-7 rounded text-xs bg-[#1C202B] border border-[#2C3242] hover:border-[#D92B3A] text-white cursor-pointer"
                            >
                              {tr(`fireclient.setting.hitbox.target.${state.modules.hitbox.target}`)}
                            </button>
                          </div>
                          {renderRgbaSliders(tr('fireclient.setting.hitbox.color'), state.modules.hitbox.color, (next) =>
                            setState((p) => ({
                              ...p,
                              modules: { ...p.modules, hitbox: { ...p.modules.hitbox, color: next } },
                            }))
                          )}
                          {renderBooleanRow(
                            tr('fireclient.setting.hitbox.aim_highlight'),
                            state.modules.hitbox.aimHighlight,
                            () =>
                              setState((p) => ({
                                ...p,
                                modules: {
                                  ...p.modules,
                                  hitbox: { ...p.modules.hitbox, aimHighlight: !p.modules.hitbox.aimHighlight },
                                },
                              }))
                          )}
                          {renderRgbaSliders(
                            tr('fireclient.setting.hitbox.aim_color'),
                            state.modules.hitbox.aimColor,
                            (next) =>
                              setState((p) => ({
                                ...p,
                                modules: { ...p.modules, hitbox: { ...p.modules.hitbox, aimColor: next } },
                              }))
                          )}
                          {renderBooleanRow(
                            tr('fireclient.setting.hitbox.hide_eye_look'),
                            state.modules.hitbox.hideEyeLook,
                            () =>
                              setState((p) => ({
                                ...p,
                                modules: {
                                  ...p.modules,
                                  hitbox: { ...p.modules.hitbox, hideEyeLook: !p.modules.hitbox.hideEyeLook },
                                },
                              }))
                          )}
                          {renderBooleanRow(
                            tr('fireclient.setting.hitbox.damage_highlight'),
                            state.modules.hitbox.damageHighlight,
                            () =>
                              setState((p) => ({
                                ...p,
                                modules: {
                                  ...p.modules,
                                  hitbox: { ...p.modules.hitbox, damageHighlight: !p.modules.hitbox.damageHighlight },
                                },
                              }))
                          )}
                          {renderRgbaSliders(
                            tr('fireclient.setting.hitbox.damage_color'),
                            state.modules.hitbox.damageColor,
                            (next) =>
                              setState((p) => ({
                                ...p,
                                modules: { ...p.modules, hitbox: { ...p.modules.hitbox, damageColor: next } },
                              }))
                          )}
                        </div>
                      )}

                      {/* Crosshair Settings + Live Preview */}
                      {activeSettings === 'crosshair' && (
                        <div className="space-y-2.5">
                          <div className="bg-[#14171F] border border-[#242834] rounded-md p-3.5 flex flex-wrap items-center justify-between gap-4">
                            <div className="space-y-2">
                              <div className="text-sm font-medium text-white">{tr('fireclient.ui.preview')}</div>
                              <button
                                onClick={() => setPreviewTargetColor((v) => !v)}
                                className={`px-3 h-7 rounded text-xs border transition-colors cursor-pointer ${
                                  previewTargetColor
                                    ? 'bg-[#D92B3A]/20 border-[#D92B3A] text-[#FF8C96]'
                                    : 'bg-[#1C202B] border-[#2C3242] text-white hover:border-[#D92B3A]'
                                }`}
                              >
                                {tr('fireclient.ui.preview_target')}
                              </button>
                            </div>
                            <canvas
                              ref={crosshairPreviewRef}
                              width={160}
                              height={76}
                              className="border border-[#2C3242] rounded"
                            />
                          </div>

                          <div className="bg-[#14171F] border border-[#242834] rounded-md px-3.5 py-2.5 flex items-center justify-between">
                            <span className="text-sm text-white">{tr('fireclient.setting.crosshair.style')}</span>
                            <button
                              onClick={() => {
                                const styles = ['cross', 'dot', 'circle', 't_shape', 'cross_dot'] as const;
                                const next = styles[(styles.indexOf(state.modules.crosshair.style) + 1) % styles.length];
                                setState((p) => ({
                                  ...p,
                                  modules: { ...p.modules, crosshair: { ...p.modules.crosshair, style: next } },
                                }));
                              }}
                              className="px-3 h-7 rounded text-xs bg-[#1C202B] border border-[#2C3242] hover:border-[#D92B3A] text-white cursor-pointer"
                            >
                              {tr(`fireclient.setting.crosshair.style.${state.modules.crosshair.style}`)}
                            </button>
                          </div>

                          {renderSliderRow(
                            tr('fireclient.setting.crosshair.size'),
                            state.modules.crosshair.size,
                            1,
                            18,
                            1,
                            `${state.modules.crosshair.size}px`,
                            (val) =>
                              setState((p) => ({
                                ...p,
                                modules: { ...p.modules, crosshair: { ...p.modules.crosshair, size: val } },
                              }))
                          )}
                          {renderSliderRow(
                            tr('fireclient.setting.crosshair.thickness'),
                            state.modules.crosshair.thickness,
                            1,
                            6,
                            1,
                            `${state.modules.crosshair.thickness}px`,
                            (val) =>
                              setState((p) => ({
                                ...p,
                                modules: { ...p.modules, crosshair: { ...p.modules.crosshair, thickness: val } },
                              }))
                          )}
                          {renderSliderRow(
                            tr('fireclient.setting.crosshair.gap'),
                            state.modules.crosshair.gap,
                            0,
                            14,
                            1,
                            `${state.modules.crosshair.gap}px`,
                            (val) =>
                              setState((p) => ({
                                ...p,
                                modules: { ...p.modules, crosshair: { ...p.modules.crosshair, gap: val } },
                              }))
                          )}
                          {renderBooleanRow(
                            tr('fireclient.setting.crosshair.outline'),
                            state.modules.crosshair.outline,
                            () =>
                              setState((p) => ({
                                ...p,
                                modules: {
                                  ...p.modules,
                                  crosshair: { ...p.modules.crosshair, outline: !p.modules.crosshair.outline },
                                },
                              }))
                          )}
                          {renderRgbaSliders(
                            tr('fireclient.setting.crosshair.color'),
                            state.modules.crosshair.color,
                            (next) =>
                              setState((p) => ({
                                ...p,
                                modules: { ...p.modules, crosshair: { ...p.modules.crosshair, color: next } },
                              }))
                          )}
                          {renderBooleanRow(
                            tr('fireclient.setting.crosshair.target_highlight'),
                            state.modules.crosshair.targetHighlight,
                            () =>
                              setState((p) => ({
                                ...p,
                                modules: {
                                  ...p.modules,
                                  crosshair: {
                                    ...p.modules.crosshair,
                                    targetHighlight: !p.modules.crosshair.targetHighlight,
                                  },
                                },
                              }))
                          )}
                          {renderRgbaSliders(
                            tr('fireclient.setting.crosshair.target_color'),
                            state.modules.crosshair.targetColor,
                            (next) =>
                              setState((p) => ({
                                ...p,
                                modules: { ...p.modules, crosshair: { ...p.modules.crosshair, targetColor: next } },
                              }))
                          )}
                          {renderBooleanRow(
                            tr('fireclient.setting.crosshair.third_person'),
                            state.modules.crosshair.showThirdPerson,
                            () =>
                              setState((p) => ({
                                ...p,
                                modules: {
                                  ...p.modules,
                                  crosshair: {
                                    ...p.modules.crosshair,
                                    showThirdPerson: !p.modules.crosshair.showThirdPerson,
                                  },
                                },
                              }))
                          )}
                        </div>
                      )}

                      {/* Toggle Sprint Settings */}
                      {activeSettings === 'toggle_sprint' && (
                        <div className="space-y-2.5">
                          {renderBooleanRow(
                            tr('fireclient.setting.toggle_sprint.show_hud'),
                            state.modules.toggle_sprint.showHud,
                            () =>
                              setState((p) => ({
                                ...p,
                                modules: {
                                  ...p.modules,
                                  toggle_sprint: {
                                    ...p.modules.toggle_sprint,
                                    showHud: !p.modules.toggle_sprint.showHud,
                                  },
                                },
                              }))
                          )}
                          {renderBooleanRow(
                            tr('fireclient.setting.hud.background'),
                            state.modules.toggle_sprint.showBackground,
                            () =>
                              setState((p) => ({
                                ...p,
                                modules: {
                                  ...p.modules,
                                  toggle_sprint: {
                                    ...p.modules.toggle_sprint,
                                    showBackground: !p.modules.toggle_sprint.showBackground,
                                  },
                                },
                              }))
                          )}
                          {renderSliderRow(
                            tr('fireclient.setting.hud.scale'),
                            state.modules.toggle_sprint.scale,
                            0.6,
                            1.8,
                            0.1,
                            `${state.modules.toggle_sprint.scale.toFixed(1)}x`,
                            (val) =>
                              setState((p) => ({
                                ...p,
                                modules: { ...p.modules, toggle_sprint: { ...p.modules.toggle_sprint, scale: val } },
                              }))
                          )}
                          {renderRgbaSliders(
                            tr('fireclient.setting.toggle_sprint.text_color'),
                            state.modules.toggle_sprint.textColor,
                            (next) =>
                              setState((p) => ({
                                ...p,
                                modules: { ...p.modules, toggle_sprint: { ...p.modules.toggle_sprint, textColor: next } },
                              }))
                          )}
                        </div>
                      )}

                      {/* Armor Status Settings */}
                      {activeSettings === 'armor_status' && (
                        <div className="space-y-2.5">
                          {renderBooleanRow(
                            tr('fireclient.setting.armor.show_durability'),
                            state.modules.armor_status.showDurability,
                            () =>
                              setState((p) => ({
                                ...p,
                                modules: {
                                  ...p.modules,
                                  armor_status: {
                                    ...p.modules.armor_status,
                                    showDurability: !p.modules.armor_status.showDurability,
                                  },
                                },
                              }))
                          )}
                          {renderBooleanRow(
                            tr('fireclient.setting.armor.percentage'),
                            state.modules.armor_status.percentage,
                            () =>
                              setState((p) => ({
                                ...p,
                                modules: {
                                  ...p.modules,
                                  armor_status: {
                                    ...p.modules.armor_status,
                                    percentage: !p.modules.armor_status.percentage,
                                  },
                                },
                              }))
                          )}
                          {renderBooleanRow(
                            tr('fireclient.setting.hud.background'),
                            state.modules.armor_status.showBackground,
                            () =>
                              setState((p) => ({
                                ...p,
                                modules: {
                                  ...p.modules,
                                  armor_status: {
                                    ...p.modules.armor_status,
                                    showBackground: !p.modules.armor_status.showBackground,
                                  },
                                },
                              }))
                          )}
                          {renderSliderRow(
                            tr('fireclient.setting.hud.scale'),
                            state.modules.armor_status.scale,
                            0.6,
                            1.8,
                            0.1,
                            `${state.modules.armor_status.scale.toFixed(1)}x`,
                            (val) =>
                              setState((p) => ({
                                ...p,
                                modules: { ...p.modules, armor_status: { ...p.modules.armor_status, scale: val } },
                              }))
                          )}
                        </div>
                      )}

                      {/* Potion Effects Settings */}
                      {activeSettings === 'potion_effects' && (
                        <div className="space-y-2.5">
                          {renderBooleanRow(
                            tr('fireclient.setting.potion.show_name'),
                            state.modules.potion_effects.showName,
                            () =>
                              setState((p) => ({
                                ...p,
                                modules: {
                                  ...p.modules,
                                  potion_effects: {
                                    ...p.modules.potion_effects,
                                    showName: !p.modules.potion_effects.showName,
                                  },
                                },
                              }))
                          )}
                          {renderBooleanRow(
                            tr('fireclient.setting.potion.compact'),
                            state.modules.potion_effects.compact,
                            () =>
                              setState((p) => ({
                                ...p,
                                modules: {
                                  ...p.modules,
                                  potion_effects: {
                                    ...p.modules.potion_effects,
                                    compact: !p.modules.potion_effects.compact,
                                  },
                                },
                              }))
                          )}
                          {renderBooleanRow(
                            tr('fireclient.setting.hud.background'),
                            state.modules.potion_effects.showBackground,
                            () =>
                              setState((p) => ({
                                ...p,
                                modules: {
                                  ...p.modules,
                                  potion_effects: {
                                    ...p.modules.potion_effects,
                                    showBackground: !p.modules.potion_effects.showBackground,
                                  },
                                },
                              }))
                          )}
                          {renderSliderRow(
                            tr('fireclient.setting.hud.scale'),
                            state.modules.potion_effects.scale,
                            0.6,
                            1.8,
                            0.1,
                            `${state.modules.potion_effects.scale.toFixed(1)}x`,
                            (val) =>
                              setState((p) => ({
                                ...p,
                                modules: { ...p.modules, potion_effects: { ...p.modules.potion_effects, scale: val } },
                              }))
                          )}
                        </div>
                      )}

                      {/* FPS Settings */}
                      {activeSettings === 'fps' && (
                        <div className="space-y-2.5">
                          {renderBooleanRow(
                            tr('fireclient.setting.hud.background'),
                            state.modules.fps.showBackground,
                            () =>
                              setState((p) => ({
                                ...p,
                                modules: {
                                  ...p.modules,
                                  fps: { ...p.modules.fps, showBackground: !p.modules.fps.showBackground },
                                },
                              }))
                          )}
                          {renderSliderRow(
                            tr('fireclient.setting.hud.scale'),
                            state.modules.fps.scale,
                            0.6,
                            1.8,
                            0.1,
                            `${state.modules.fps.scale.toFixed(1)}x`,
                            (val) =>
                              setState((p) => ({
                                ...p,
                                modules: { ...p.modules, fps: { ...p.modules.fps, scale: val } },
                              }))
                          )}
                          {renderRgbaSliders(tr('fireclient.setting.fps.text_color'), state.modules.fps.textColor, (next) =>
                            setState((p) => ({
                              ...p,
                              modules: { ...p.modules, fps: { ...p.modules.fps, textColor: next } },
                            }))
                          )}
                        </div>
                      )}

                      {/* Performance (FPS Boost) Settings */}
                      {activeSettings === 'performance' && (
                        <div className="space-y-2.5">
                          {renderBooleanRow(
                            tr('fireclient.setting.performance.disable_all_particles'),
                            state.modules.performance.disableAllParticles,
                            () =>
                              setState((p) => ({
                                ...p,
                                modules: {
                                  ...p.modules,
                                  performance: {
                                    ...p.modules.performance,
                                    disableAllParticles: !p.modules.performance.disableAllParticles,
                                  },
                                },
                              }))
                          )}
                          {renderBooleanRow(
                            tr('fireclient.setting.performance.particle_distance_limit'),
                            state.modules.performance.particleDistanceLimit,
                            () =>
                              setState((p) => ({
                                ...p,
                                modules: {
                                  ...p.modules,
                                  performance: {
                                    ...p.modules.performance,
                                    particleDistanceLimit: !p.modules.performance.particleDistanceLimit,
                                  },
                                },
                              }))
                          )}
                          {renderSliderRow(
                            tr('fireclient.setting.performance.particle_max_distance'),
                            state.modules.performance.particleMaxDistance,
                            8,
                            64,
                            1,
                            `${state.modules.performance.particleMaxDistance} blocks`,
                            (val) =>
                              setState((p) => ({
                                ...p,
                                modules: {
                                  ...p.modules,
                                  performance: { ...p.modules.performance, particleMaxDistance: val },
                                },
                              }))
                          )}
                          {renderBooleanRow(
                            tr('fireclient.setting.performance.hide_block_break_particles'),
                            state.modules.performance.hideBlockBreakParticles,
                            () =>
                              setState((p) => ({
                                ...p,
                                modules: {
                                  ...p.modules,
                                  performance: {
                                    ...p.modules.performance,
                                    hideBlockBreakParticles: !p.modules.performance.hideBlockBreakParticles,
                                  },
                                },
                              }))
                          )}
                          {renderBooleanRow(
                            tr('fireclient.setting.performance.hide_entity_shadows'),
                            state.modules.performance.hideEntityShadows,
                            () =>
                              setState((p) => ({
                                ...p,
                                modules: {
                                  ...p.modules,
                                  performance: {
                                    ...p.modules.performance,
                                    hideEntityShadows: !p.modules.performance.hideEntityShadows,
                                  },
                                },
                              }))
                          )}
                          {renderBooleanRow(
                            tr('fireclient.setting.performance.hide_enchant_glint'),
                            state.modules.performance.hideEnchantGlint,
                            () =>
                              setState((p) => ({
                                ...p,
                                modules: {
                                  ...p.modules,
                                  performance: {
                                    ...p.modules.performance,
                                    hideEnchantGlint: !p.modules.performance.hideEnchantGlint,
                                  },
                                },
                              }))
                          )}
                          {renderBooleanRow(
                            tr('fireclient.setting.performance.hide_weather'),
                            state.modules.performance.hideWeather,
                            () =>
                              setState((p) => ({
                                ...p,
                                modules: {
                                  ...p.modules,
                                  performance: {
                                    ...p.modules.performance,
                                    hideWeather: !p.modules.performance.hideWeather,
                                  },
                                },
                              }))
                          )}
                          {renderBooleanRow(
                            tr('fireclient.setting.performance.limit_unfocused_fps'),
                            state.modules.performance.limitUnfocusedFps,
                            () =>
                              setState((p) => ({
                                ...p,
                                modules: {
                                  ...p.modules,
                                  performance: {
                                    ...p.modules.performance,
                                    limitUnfocusedFps: !p.modules.performance.limitUnfocusedFps,
                                  },
                                },
                              }))
                          )}
                          {renderSliderRow(
                            tr('fireclient.setting.performance.unfocused_fps_cap'),
                            state.modules.performance.unfocusedFpsCap,
                            10,
                            60,
                            5,
                            `${state.modules.performance.unfocusedFpsCap} FPS`,
                            (val) =>
                              setState((p) => ({
                                ...p,
                                modules: {
                                  ...p.modules,
                                  performance: { ...p.modules.performance, unfocusedFpsCap: val },
                                },
                              }))
                          )}
                        </div>
                      )}
                    </div>
                  )}

                  {/* Client Settings Tab */}
                  {guiTab === 'settings' && (
                    <div className="p-5 space-y-4">
                      <div>
                        <div className="text-base font-semibold text-white">
                          {tr('fireclient.ui.client_settings')}
                        </div>
                        <div className="text-xs text-[#9EA3B0] mt-0.5">
                          {tr('fireclient.ui.client_settings_desc')}
                        </div>
                      </div>

                      <div className="bg-[#14171F] border border-[#242834] rounded-md divide-y divide-[#202432]">
                        <div className="px-4 py-3 flex items-center justify-between gap-4">
                          <div>
                            <div className="text-sm text-white font-medium">
                              {tr('fireclient.ui.custom_title_screen')}
                            </div>
                            <div className="text-xs text-[#9EA3B0]">
                              {tr('fireclient.ui.custom_title_screen_desc')}
                            </div>
                          </div>
                          <button
                            onClick={() =>
                              setState((p) => ({ ...p, customTitleScreen: !p.customTitleScreen }))
                            }
                            className={`px-3.5 h-7 rounded text-xs font-semibold cursor-pointer ${
                              state.customTitleScreen
                                ? 'bg-[#1E8242] text-white'
                                : 'bg-[#1E212B] text-[#9EA3B0]'
                            }`}
                          >
                            {tr(state.customTitleScreen ? 'fireclient.ui.on' : 'fireclient.ui.off')}
                          </button>
                        </div>

                        <div className="px-4 py-3 flex items-center justify-between gap-4">
                          <div>
                            <div className="text-sm text-white font-medium">
                              {tr('fireclient.ui.default_menu_view')}
                            </div>
                            <div className="text-xs text-[#9EA3B0]">
                              {tr('fireclient.ui.menu_keybind_desc')}
                            </div>
                          </div>
                          <button
                            onClick={() =>
                              setState((p) => ({
                                ...p,
                                defaultMenuView: p.defaultMenuView === 'hud_editor' ? 'mod_menu' : 'hud_editor',
                              }))
                            }
                            className="px-3 h-7 rounded text-xs font-medium bg-[#1C202B] border border-[#2C3242] hover:border-[#D92B3A] text-white cursor-pointer"
                          >
                            {tr(`fireclient.ui.default_menu_view.${state.defaultMenuView}`)}
                          </button>
                        </div>

                        <div className="px-4 py-3 flex items-center justify-between gap-4">
                          <div>
                            <div className="text-sm text-white font-medium">
                              {tr('fireclient.ui.menu_keybind')}
                            </div>
                            <div className="text-xs text-[#9EA3B0]">
                              {tr('fireclient.ui.menu_keybind_desc')}
                            </div>
                          </div>
                          <button
                            onClick={() => setListeningTarget(listeningTarget === 'menu' ? null : 'menu')}
                            className={`px-3 h-7 rounded text-xs font-mono border cursor-pointer ${
                              listeningTarget === 'menu'
                                ? 'bg-[#D92B3A]/20 border-[#D92B3A] text-[#FF8C96]'
                                : 'bg-[#1C202B] border-[#2C3242] hover:border-[#D92B3A] text-white'
                            }`}
                          >
                            {listeningTarget === 'menu'
                              ? tr('fireclient.ui.listening')
                              : formatKey(state.menuKeybind)}
                          </button>
                        </div>

                        <div className="px-4 py-3 flex items-center justify-between gap-4">
                          <div>
                            <div className="text-sm text-white font-medium">
                              {tr('fireclient.ui.reset_hud')}
                            </div>
                            <div className="text-xs text-[#9EA3B0]">
                              {tr('fireclient.ui.hud_drag_hint')}
                            </div>
                          </div>
                          <button
                            onClick={resetHudPositions}
                            className="px-3 h-7 rounded text-xs font-medium bg-[#1C202B] hover:bg-[#272D3D] border border-[#2C3242] text-white cursor-pointer"
                          >
                            {tr('fireclient.ui.reset_hud')}
                          </button>
                        </div>
                      </div>
                    </div>
                  )}
                </div>
              </div>
            </div>
          </div>
        )}

        {/* 3. Interactive Draggable HUD Layout Editor & Live Combat Preview (Screenshot 3) */}
        {screen === 'hud_editor' && (
          <div
            ref={hudStageRef}
            className="relative w-full h-[580px] overflow-hidden bg-gradient-to-b from-[#3E76B8] via-[#34597E] to-[#3B4C2C]"
          >
            {/* Atmospheric Minecraft river & birch-forest backdrop */}
            <div className="absolute inset-0 bg-[radial-gradient(ellipse_at_28%_52%,rgba(44,104,174,0.65),transparent_55%),radial-gradient(ellipse_at_80%_48%,rgba(54,84,42,0.75),transparent_55%)]" />
            <div className="absolute inset-0 bg-black/22" />

            {/* Top-center mode switch: Edit Layout vs Live Gameplay Preview */}
            <div className="absolute top-3 left-1/2 -translate-x-1/2 z-30 flex items-center gap-2 bg-[#0E1016]/90 border border-[#282D3B] rounded px-2 py-1">
              <button
                onClick={() => setLiveHudMode(false)}
                className={`px-2.5 py-1 rounded text-[11px] font-semibold cursor-pointer ${
                  !liveHudMode ? 'bg-[#D92B3A] text-white' : 'text-[#A0A5B4] hover:text-white'
                }`}
              >
                {tr('fireclient.tab.hud')}
              </button>
              <button
                onClick={() => setLiveHudMode(true)}
                className={`px-2.5 py-1 rounded text-[11px] font-semibold cursor-pointer ${
                  liveHudMode ? 'bg-[#1E8242] text-white' : 'text-[#A0A5B4] hover:text-white'
                }`}
              >
                Live Combat Preview
              </button>
              {liveHudMode && (
                <>
                  <button
                    onClick={() => setHudAimSim((v) => !v)}
                    className={`px-2 py-1 rounded text-[11px] border cursor-pointer ${
                      hudAimSim
                        ? 'bg-[#D92B3A]/25 border-[#D92B3A] text-[#FF8C96]'
                        : 'bg-[#171B26] border-[#2C3142] text-[#C8CDD8]'
                    }`}
                  >
                    Aim Target
                  </button>
                  <button
                    onClick={() => setHudHurtSim((v) => !v)}
                    className={`px-2 py-1 rounded text-[11px] border cursor-pointer ${
                      hudHurtSim
                        ? 'bg-[#D92B3A]/25 border-[#D92B3A] text-[#FF8C96]'
                        : 'bg-[#171B26] border-[#2C3142] text-[#C8CDD8]'
                    }`}
                  >
                    Damage Hit
                  </button>
                </>
              )}
            </div>

            {/* Draggable HUD Widget 1: Toggle Sprint */}
            {state.modules.toggle_sprint.showHud &&
              renderHudWidgetFrame(
                'toggle_sprint',
                tr('fireclient.module.toggle_sprint.name'),
                <div
                  className={`px-2.5 py-1 text-xs font-mono whitespace-nowrap ${
                    state.modules.toggle_sprint.showBackground ? 'bg-black/45' : ''
                  }`}
                  style={{ color: rgbaCss(state.modules.toggle_sprint.textColor) }}
                >
                  {tr('fireclient.hud.sprinting_toggled')}
                </div>
              )}

            {/* Draggable HUD Widget 2: Potion Effects */}
            {renderHudWidgetFrame(
              'potion_effects',
              tr('fireclient.module.potion_effects.name'),
              <div
                className={`px-2.5 py-2 space-y-2 min-w-[155px] ${
                  state.modules.potion_effects.showBackground ? 'bg-black/45' : ''
                }`}
              >
                {[
                  { name: 'Strength II', time: '07:42', color: '#C93B3B' },
                  { name: 'Speed II', time: '03:15', color: '#6AC4F0' },
                  { name: 'Fire Resistance', time: '05:00', color: '#E88A3B' },
                ].map((eff) => (
                  <div key={eff.name} className="flex items-center gap-2">
                    <span
                      className="w-4 h-4 rounded-xs flex items-center justify-center shrink-0"
                      style={{ backgroundColor: `${eff.color}33`, border: `1px solid ${eff.color}` }}
                    >
                      <FlaskConical className="w-2.5 h-2.5" style={{ color: eff.color }} />
                    </span>
                    <div className="leading-tight">
                      {state.modules.potion_effects.showName && (
                        <div className="text-[11px] font-medium text-white">{eff.name}</div>
                      )}
                      <div className="text-[10px] font-mono text-[#D2D6E2] tabular-nums">{eff.time}</div>
                    </div>
                  </div>
                ))}
              </div>
            )}

            {/* Draggable HUD Widget 3: Armor Status */}
            {renderHudWidgetFrame(
              'armor_status',
              tr('fireclient.module.armor_status.name'),
              <div
                className={`px-2.5 py-2 space-y-1.5 min-w-[82px] ${
                  state.modules.armor_status.showBackground ? 'bg-black/45' : ''
                }`}
              >
                {[
                  { val: '363', pct: '100%', color: '#55F0E0' },
                  { val: '528', pct: '100%', color: '#55F0E0' },
                  { val: '495', pct: '100%', color: '#55F0E0' },
                  { val: '429', pct: '99%', color: '#55F0E0' },
                ].map((piece, idx) => (
                  <div key={idx} className="flex items-center gap-2">
                    <Shield className="w-3.5 h-3.5 shrink-0" style={{ color: piece.color }} />
                    {state.modules.armor_status.showDurability && (
                      <span className="text-xs font-mono text-white tabular-nums">
                        {state.modules.armor_status.percentage ? piece.pct : piece.val}
                      </span>
                    )}
                  </div>
                ))}
              </div>
            )}

            {/* Draggable HUD Widget 4: FPS Counter */}
            {renderHudWidgetFrame(
              'fps',
              tr('fireclient.module.fps.name'),
              <div
                className={`px-3 py-1.5 text-xs font-mono font-semibold tabular-nums whitespace-nowrap ${
                  state.modules.fps.showBackground ? 'bg-black/45' : ''
                }`}
                style={{ color: rgbaCss(state.modules.fps.textColor) }}
              >
                {tr('fireclient.hud.fps_format', '240')}
              </div>
            )}

            {/* Centerpiece: Either Feather HUD Editor Hub (Screenshot 3) OR Live Combat Entity + Crosshair */}
            {!liveHudMode ? (
              <div className="absolute inset-0 flex flex-col items-center justify-center pointer-events-none z-10">
                <div className="pointer-events-auto flex flex-col items-center">
                  <FireEmblem className="w-11 h-11 mb-3 drop-shadow-md" />
                  <button
                    onClick={() => {
                      setGuiTab('mods');
                      setActiveSettings(null);
                      setScreen('gui');
                    }}
                    className="h-10 px-6 rounded bg-[#101218]/95 hover:bg-[#1B1F2B] border border-[#2A2F3E] hover:border-[#D92B3A] text-xs font-bold tracking-wider text-white shadow-xl transition-colors cursor-pointer"
                  >
                    {tr('fireclient.ui.hud_hub_title')}
                  </button>

                  {/* 5 Quick Square Icon Buttons (matching Screenshot 3) */}
                  <div className="flex items-center gap-2 mt-3">
                    <button
                      onClick={() => {
                        setGuiTab('mods');
                        setActiveSettings(null);
                        setScreen('gui');
                      }}
                      title={tr('fireclient.tab.mods')}
                      className="w-9 h-9 rounded bg-[#101218]/92 hover:bg-[#D92B3A] border border-[#2A2F3E] text-white flex items-center justify-center transition-colors cursor-pointer"
                    >
                      <LayoutGrid className="w-4 h-4" />
                    </button>
                    <button
                      onClick={() => {
                        setGuiTab('settings');
                        setActiveSettings(null);
                        setScreen('gui');
                      }}
                      title={tr('fireclient.tab.settings')}
                      className="w-9 h-9 rounded bg-[#101218]/92 hover:bg-[#1E2332] border border-[#2A2F3E] text-white flex items-center justify-center transition-colors cursor-pointer"
                    >
                      <Settings className="w-4 h-4" />
                    </button>
                    <button
                      onClick={cycleLang}
                      title={tr('fireclient.lang.switcher', langModeLabel)}
                      className="w-9 h-9 rounded bg-[#101218]/92 hover:bg-[#1E2332] border border-[#2A2F3E] text-white flex items-center justify-center transition-colors cursor-pointer"
                    >
                      <Globe className="w-4 h-4" />
                    </button>
                    <button
                      onClick={resetHudPositions}
                      title={tr('fireclient.ui.reset_hud')}
                      className="w-9 h-9 rounded bg-[#101218]/92 hover:bg-[#1E2332] border border-[#2A2F3E] text-white flex items-center justify-center transition-colors cursor-pointer"
                    >
                      <RotateCcw className="w-4 h-4" />
                    </button>
                    <button
                      onClick={() => setLiveHudMode(true)}
                      title={tr('fireclient.ui.close')}
                      className="w-9 h-9 rounded bg-[#1F1216]/95 hover:bg-[#D92B3A] border border-[#7A202B] text-white flex items-center justify-center transition-colors cursor-pointer"
                    >
                      <X className="w-4 h-4" />
                    </button>
                  </div>

                  <p className="mt-4 px-3 py-1 rounded bg-black/50 text-[11px] text-[#E2E6F0] text-center max-w-md">
                    {tr('fireclient.ui.hud_drag_hint')}
                  </p>
                </div>
              </div>
            ) : (
              /* Live Combat Target + Visual-Only Hitbox + Custom Crosshair */
              <div className="absolute inset-0 flex items-center justify-center pointer-events-none z-10">
                <div className="relative flex items-center justify-center">
                  {/* Simulated opponent silhouette + Visual-Only Hitbox wireframe */}
                  <div
                    className="w-24 h-44 relative flex flex-col items-center justify-center"
                    style={{
                      outline: state.modules.hitbox.enabled
                        ? `2px solid ${rgbaCss(
                            hudAimSim && state.modules.hitbox.aimHighlight
                              ? state.modules.hitbox.aimColor
                              : hudHurtSim && state.modules.hitbox.damageHighlight
                              ? state.modules.hitbox.damageColor
                              : state.modules.hitbox.color
                          )}`
                        : 'none',
                    }}
                  >
                    <div
                      className={`w-10 h-10 border border-black/40 ${
                        hudHurtSim ? 'bg-[#D94B4B]' : 'bg-[#B99276]'
                      }`}
                    />
                    <div
                      className={`w-12 h-16 mt-0.5 border border-black/40 ${
                        hudHurtSim ? 'bg-[#B63C3C]' : 'bg-[#3C6E9C]'
                      }`}
                    />
                    <div className="flex gap-1 mt-0.5">
                      <div className="w-5 h-14 bg-[#2C3B57] border border-black/40" />
                      <div className="w-5 h-14 bg-[#2C3B57] border border-black/40" />
                    </div>

                    {state.modules.hitbox.enabled && !state.modules.hitbox.hideEyeLook && (
                      <>
                        <div className="absolute top-6 left-0 right-0 h-[1.5px] bg-[#E83B48]" />
                        <div className="absolute top-6 left-1/2 w-14 h-[1.5px] bg-[#4C8DFF]" />
                      </>
                    )}
                  </div>

                  {/* Custom Crosshair Canvas */}
                  <canvas
                    ref={hudCrosshairRef}
                    width={120}
                    height={120}
                    className="absolute left-1/2 top-1/2 -translate-x-1/2 -translate-y-1/2"
                  />
                </div>
              </div>
            )}

            {/* Subtle Vanilla Hotbar & Hearts Hint at Bottom */}
            <div className="absolute bottom-2 left-1/2 -translate-x-1/2 z-10 flex flex-col items-center gap-1 pointer-events-none">
              <div className="flex items-center justify-between w-[270px] px-1">
                <div className="flex gap-0.5">
                  {Array.from({ length: 10 }).map((_, i) => (
                    <span key={i} className="w-2.5 h-2.5 bg-[#D92B3A] border border-black/80 inline-block" />
                  ))}
                </div>
                <div className="flex gap-0.5">
                  {Array.from({ length: 10 }).map((_, i) => (
                    <span key={i} className="w-2.5 h-2.5 bg-[#C88438] border border-black/80 inline-block" />
                  ))}
                </div>
              </div>
              <div className="grid grid-cols-9 bg-black/55 border border-white/25 p-0.5 gap-0.5">
                {Array.from({ length: 9 }).map((_, i) => (
                  <div
                    key={i}
                    className={`w-7 h-7 bg-[#1A1C22]/80 border ${
                      i === 0 ? 'border-white' : 'border-white/15'
                    }`}
                  />
                ))}
              </div>
            </div>
          </div>
        )}

        {/* 4. GameMenuScreen (Pause Menu) Simulator */}
        {screen === 'pause' && (
          <div className="relative w-full h-[580px] flex flex-col items-center justify-center bg-[#0D1016]">
            <div className="absolute inset-0 bg-[radial-gradient(circle_at_center,rgba(32,42,58,0.45),rgba(10,10,14,0.92))]" />
            <div className="relative z-10 w-full max-w-[320px] px-4 space-y-2.5">
              <div className="text-center text-sm font-medium text-white mb-5">Game Menu</div>
              <button
                onClick={() => {
                  setLiveHudMode(true);
                  setScreen('hud_editor');
                }}
                className="w-full h-9 bg-[#3C3D42] hover:bg-[#4B4D54] border border-[#6E7078] text-xs text-white cursor-pointer"
              >
                Back to Game
              </button>
              <div className="grid grid-cols-2 gap-2.5">
                <div className="h-9 bg-[#3C3D42]/80 border border-[#6E7078]/70 flex items-center justify-center text-xs text-[#D4D4DC]">
                  Advancements
                </div>
                <div className="h-9 bg-[#3C3D42]/80 border border-[#6E7078]/70 flex items-center justify-center text-xs text-[#D4D4DC]">
                  Statistics
                </div>
                <div className="h-9 bg-[#3C3D42]/80 border border-[#6E7078]/70 flex items-center justify-center text-xs text-[#D4D4DC]">
                  Options...
                </div>
                <div className="h-9 bg-[#3C3D42]/80 border border-[#6E7078]/70 flex items-center justify-center text-xs text-[#D4D4DC]">
                  Open to LAN
                </div>
              </div>
              <button
                onClick={() => setScreen('title')}
                className="w-full h-9 bg-[#3C3D42] hover:bg-[#4B4D54] border border-[#6E7078] text-xs text-white cursor-pointer"
              >
                Save and Quit to Title
              </button>

              {/* Injected Feather Crimson FireButton via GameMenuScreenMixin */}
              <div className="pt-1.5">
                <button
                  onClick={() => {
                    setGuiTab('mods');
                    setActiveSettings(null);
                    setScreen('gui');
                  }}
                  className="w-full h-10 rounded bg-gradient-to-r from-[#DF2F3E] via-[#B4212F] to-[#56141C] hover:brightness-110 border border-[#E84855]/70 text-xs font-bold tracking-wider text-white transition-all cursor-pointer"
                >
                  {tr('fireclient.pause.settings')}
                </button>
              </div>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};
