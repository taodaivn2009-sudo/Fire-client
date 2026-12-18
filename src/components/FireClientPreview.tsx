import React, { useEffect, useMemo, useRef, useState } from 'react';
import { getLangBundle } from '../data/modFiles';

type ScreenView = 'title' | 'pause' | 'gui' | 'hud';
type LangMode = 'auto' | 'en_us' | 'vi_vn';
type ModuleId = 'zoom' | 'hitbox' | 'crosshair';

interface RgbaColor {
  r: number;
  g: number;
  b: number;
  a: number;
}

interface PreviewState {
  langMode: LangMode;
  customTitleScreen: boolean;
  menuKeybind: string;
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
  };
}

const DEFAULT_STATE: PreviewState = {
  langMode: 'en_us',
  customTitleScreen: true,
  menuKeybind: 'RSHIFT',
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
      target: 'players',
      color: { r: 255, g: 255, b: 255, a: 230 },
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
      targetColor: { r: 255, g: 68, b: 20, a: 255 },
      showThirdPerson: false,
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

export const FireClientPreview: React.FC = () => {
  const [screen, setScreen] = useState<ScreenView>('title');
  const [state, setState] = useState<PreviewState>(DEFAULT_STATE);
  const [activeSettings, setActiveSettings] = useState<ModuleId | null>(null);
  const [listeningTarget, setListeningTarget] = useState<ModuleId | 'menu' | null>(null);
  const [previewTargetColor, setPreviewTargetColor] = useState(false);
  const [hudHurtSim, setHudHurtSim] = useState(false);
  const [hudAimSim, setHudAimSim] = useState(false);
  const [hudAttackCooldown, setHudAttackCooldown] = useState(0.72);

  const emberCanvasRef = useRef<HTMLCanvasElement | null>(null);
  const crosshairPreviewRef = useRef<HTMLCanvasElement | null>(null);
  const hudCrosshairRef = useRef<HTMLCanvasElement | null>(null);

  const enBundle = useMemo(() => getLangBundle('en_us'), []);
  const viBundle = useMemo(() => getLangBundle('vi_vn'), []);

  const tr = (key: string, ...args: string[]): string => {
    const effective = state.langMode === 'vi_vn' ? 'vi_vn' : 'en_us';
    let raw = (effective === 'vi_vn' ? viBundle[key] : enBundle[key]) ?? enBundle[key] ?? key;
    for (const arg of args) {
      raw = raw.replace('%s', arg);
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

  // Animated 2D rising embers on Title Screen (mirrors FireTheme.EmberBackground)
  useEffect(() => {
    if (screen !== 'title') return;
    const canvas = emberCanvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    const particles = Array.from({ length: 40 }, (_, i) => ({
      x: ((i * 73) % 100) / 100,
      y: ((i * 41) % 100) / 100,
      speed: 0.04 + (i % 7) * 0.014,
      drift: ((i % 5) - 2) * 0.008,
      phase: i * 0.9,
      size: i % 4 === 0 ? 3 : 2,
      alpha: 0.3 + (i % 5) * 0.14,
    }));

    let raf = 0;
    let last = performance.now();

    const frame = (now: number) => {
      const dt = Math.min(0.05, (now - last) / 1000);
      last = now;
      const w = canvas.width;
      const h = canvas.height;

      const bgGrad = ctx.createLinearGradient(0, 0, 0, h);
      bgGrad.addColorStop(0, '#0A0A0E');
      bgGrad.addColorStop(1, '#140C0B');
      ctx.fillStyle = bgGrad;
      ctx.fillRect(0, 0, w, h);

      const glow = ctx.createLinearGradient(0, h * 0.55, 0, h);
      glow.addColorStop(0, 'rgba(255, 59, 0, 0)');
      glow.addColorStop(1, 'rgba(255, 59, 0, 0.18)');
      ctx.fillStyle = glow;
      ctx.fillRect(0, h * 0.55, w, h * 0.45);

      for (const p of particles) {
        p.y -= p.speed * dt;
        p.x += (p.drift + Math.sin(now / 700 + p.phase) * 0.008) * dt;
        if (p.y < -0.02) {
          p.y = 1.02;
          p.x = (p.x + 0.37) % 1;
        }
        if (p.x < 0) p.x += 1;
        if (p.x > 1) p.x -= 1;

        const a = Math.max(0, Math.min(1, p.alpha * p.y * (0.75 + 0.25 * Math.sin(now / 260 + p.phase))));
        ctx.fillStyle = `rgba(255, ${Math.round(85 + p.y * 40)}, 16, ${a.toFixed(3)})`;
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

  // HUD Crosshair Canvas
  useEffect(() => {
    if (screen !== 'hud') return;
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
      // Vanilla crosshair
      ctx.fillStyle = 'rgba(255,255,255,0.9)';
      ctx.fillRect(w / 2 - 10, h / 2 - 1, 20, 2);
      ctx.fillRect(w / 2 - 1, h / 2 - 10, 2, 20);
    }
  }, [screen, state.modules.crosshair, hudAimSim]);

  const formatKey = (k: string) =>
    k === 'NONE' ? tr('fireclient.ui.key_format', tr('fireclient.ui.key_none')) : tr('fireclient.ui.key_format', k);

  const renderRgbaSliders = (
    label: string,
    color: RgbaColor,
    onChange: (next: RgbaColor) => void
  ) => (
    <div className="bg-[#18181F] border border-[#2A2A32] p-3.5 space-y-2.5">
      <div className="flex items-center justify-between">
        <span className="text-sm font-medium text-white">{label}</span>
        <div className="flex items-center gap-2.5">
          <span className="font-mono text-xs text-[#A0A0AA] tabular-nums">
            {toHex(color)} ({color.a})
          </span>
          <span
            className="w-7 h-3.5 border border-[#2A2A32] inline-block"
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
          <span className="text-xs text-[#A0A0AA]">{chLabel}</span>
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

  return (
    <div className="space-y-4">
      {/* Screen switcher toolbar */}
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="inline-flex items-center gap-1 p-1 bg-[#121216] border border-[#2A2A32] rounded-md">
          {(
            [
              ['title', 'Title Screen'],
              ['pause', 'Pause Menu'],
              ['gui', 'FireClient Menu'],
              ['hud', 'In-Game HUD & Hitbox'],
            ] as const
          ).map(([id, label]) => (
            <button
              key={id}
              onClick={() => setScreen(id)}
              className={`px-3.5 py-1.5 text-xs font-medium rounded transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                screen === id
                  ? 'bg-[#FF5500] text-white'
                  : 'text-[#A0A0AA] hover:text-white hover:bg-[#1C1C24]'
              }`}
            >
              {label}
            </button>
          ))}
        </div>

        <div className="flex items-center gap-3 text-xs text-[#A0A0AA]">
          <span>Click any button, slider, or keybind to test live behavior</span>
          <span aria-hidden="true">·</span>
          <button
            onClick={cycleLang}
            className="text-white hover:text-[#FF5500] transition-colors font-medium cursor-pointer whitespace-nowrap"
          >
            {tr('fireclient.lang.switcher', langModeLabel)}
          </button>
        </div>
      </div>

      {/* Main 16:9 Minecraft Viewport Simulator */}
      <div className="relative w-full min-h-[540px] bg-[#0A0A0E] border border-[#2A2A32] overflow-hidden select-none">
        {/* 1. FireTitleScreen Simulator */}
        {screen === 'title' && (
          <div className="relative w-full h-[540px] flex flex-col items-center justify-center">
            <canvas
              ref={emberCanvasRef}
              width={960}
              height={540}
              className="absolute inset-0 w-full h-full object-cover"
            />
            <div className="relative z-10 flex flex-col items-center w-full max-w-[300px] px-4">
              <div className="text-center mb-7">
                <div className="font-display text-4xl font-bold tracking-[0.14em] text-white drop-shadow">
                  {tr('fireclient.brand')}
                </div>
                <div className="h-[2px] w-48 mx-auto mt-2 bg-gradient-to-r from-[#FF5500] to-[#FF2A00]" />
                <div className="mt-2.5 inline-block px-3 py-0.5 text-xs font-mono text-[#FF9A66] bg-[#1B1210]/90 border border-[#FF5500]">
                  {tr('fireclient.version_badge')}
                </div>
              </div>

              <div className="w-full space-y-2.5">
                <button
                  onClick={() => setScreen('hud')}
                  className="w-full h-10 bg-[#18181F]/90 hover:bg-[#21212B] border border-[#2A2A32] hover:border-[#FF5500] text-sm font-medium text-white transition-all cursor-pointer relative group"
                >
                  {tr('fireclient.title.singleplayer')}
                  <span className="absolute bottom-0 left-1/2 -translate-x-1/2 h-[2px] w-0 group-hover:w-full bg-gradient-to-r from-[#FF5500] to-[#FF2A00] transition-all" />
                </button>
                <button
                  onClick={() => setScreen('hud')}
                  className="w-full h-10 bg-[#18181F]/90 hover:bg-[#21212B] border border-[#2A2A32] hover:border-[#FF5500] text-sm font-medium text-white transition-all cursor-pointer relative group"
                >
                  {tr('fireclient.title.multiplayer')}
                  <span className="absolute bottom-0 left-1/2 -translate-x-1/2 h-[2px] w-0 group-hover:w-full bg-gradient-to-r from-[#FF5500] to-[#FF2A00] transition-all" />
                </button>
                <button
                  onClick={() => {
                    setActiveSettings(null);
                    setScreen('gui');
                  }}
                  className="w-full h-10 bg-[#24140F]/95 hover:bg-[#381A10] border border-[#FF5500] text-sm font-semibold text-[#FFE7DB] transition-all cursor-pointer relative"
                >
                  {tr('fireclient.title.settings')}
                  <span className="absolute bottom-0 left-0 right-0 h-[2px] bg-gradient-to-r from-[#FF5500] to-[#FF2A00]" />
                </button>
              </div>

              <div className="grid grid-cols-3 gap-2 w-full mt-4">
                <button
                  onClick={() => setScreen('pause')}
                  className="h-8 bg-[#18181F]/90 hover:bg-[#21212B] border border-[#2A2A32] hover:border-[#FF5500] text-xs text-white transition-colors cursor-pointer"
                >
                  {tr('fireclient.title.options')}
                </button>
                <button
                  onClick={cycleLang}
                  className="h-8 bg-[#18181F]/90 hover:bg-[#21212B] border border-[#2A2A32] hover:border-[#FF5500] text-xs text-white transition-colors cursor-pointer truncate px-1"
                >
                  {tr('fireclient.title.language', langModeLabel)}
                </button>
                <button
                  onClick={() => setScreen('title')}
                  className="h-8 bg-[#18181F]/90 hover:bg-[#21212B] border border-[#2A2A32] hover:border-[#FF5500] text-xs text-white transition-colors cursor-pointer"
                >
                  {tr('fireclient.title.quit')}
                </button>
              </div>
            </div>

            <div className="absolute bottom-3 left-4 right-4 flex items-center justify-between text-xs text-[#A0A0AA] z-10">
              <span>{tr('fireclient.watermark')}</span>
              <span>{tr('fireclient.copyright')}</span>
            </div>
          </div>
        )}

        {/* 2. GameMenuScreen (Pause Menu) Simulator */}
        {screen === 'pause' && (
          <div className="relative w-full h-[540px] flex flex-col items-center justify-center bg-[#0D1016]">
            <div className="absolute inset-0 bg-[radial-gradient(circle_at_center,rgba(32,42,58,0.45),rgba(10,10,14,0.92))]" />
            <div className="relative z-10 w-full max-w-[320px] px-4 space-y-2.5">
              <div className="text-center text-sm font-medium text-white mb-5">Game Menu</div>
              <button
                onClick={() => setScreen('hud')}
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

              {/* Injected FireButton via GameMenuScreenMixin */}
              <div className="pt-1.5">
                <button
                  onClick={() => {
                    setActiveSettings(null);
                    setScreen('gui');
                  }}
                  className="w-full h-9 bg-[#24140F] hover:bg-[#381A10] border border-[#FF5500] text-xs font-semibold text-[#FFE7DB] transition-colors cursor-pointer relative"
                >
                  {tr('fireclient.pause.settings')}
                  <span className="absolute bottom-0 left-0 right-0 h-[2px] bg-gradient-to-r from-[#FF5500] to-[#FF2A00]" />
                </button>
              </div>
            </div>
          </div>
        )}

        {/* 3. FireClientScreen ClickGUI Simulator */}
        {screen === 'gui' && (
          <div className="relative w-full min-h-[540px] p-5 flex items-center justify-center bg-[#09090D]">
            <div className="w-full max-w-[780px] bg-[#121216]/95 border border-[#2A2A32] shadow-2xl overflow-hidden">
              <div className="h-[2px] w-full bg-gradient-to-r from-[#FF5500] to-[#FF2A00]" />

              {/* Modal Header */}
              <div className="h-12 px-4 bg-[#0E0E12] border-b border-[#2A2A32] flex items-center justify-between gap-4">
                <div className="flex items-center gap-2.5">
                  <span className="w-1 h-4 bg-[#FF5500] inline-block" />
                  <span className="font-display font-bold tracking-wider text-sm text-white">
                    {tr('fireclient.brand')}
                  </span>
                  <span className="font-mono text-xs text-[#FF5500]">
                    {tr('fireclient.version_badge')}
                  </span>
                </div>
                <div className="flex items-center gap-2">
                  <button
                    onClick={cycleLang}
                    className="px-3 h-7 bg-[#14141A] hover:bg-[#1E1E28] border border-[#2A2A32] hover:border-[#FF5500] text-xs text-white transition-colors cursor-pointer"
                  >
                    {tr('fireclient.lang.switcher', langModeLabel)}
                  </button>
                  <button
                    onClick={() => setScreen('title')}
                    className="w-7 h-7 bg-[#14141A] hover:bg-[#3A1712] border border-[#2A2A32] hover:border-[#FF5500] text-xs text-white transition-colors cursor-pointer"
                  >
                    {tr('fireclient.ui.close')}
                  </button>
                </div>
              </div>

              {/* Modal Body */}
              <div className="p-5 max-h-[465px] overflow-y-auto space-y-5">
                {activeSettings === null ? (
                  <>
                    {/* Module Cards Grid */}
                    <div className="space-y-3">
                      <div className="text-xs font-medium text-[#A0A0AA]">
                        {tr('fireclient.ui.modules_heading')}
                      </div>
                      <div className="grid grid-cols-1 md:grid-cols-3 gap-3.5">
                        {(['zoom', 'hitbox', 'crosshair'] as const).map((modId) => {
                          const mod = state.modules[modId];
                          const isListening = listeningTarget === modId;
                          return (
                            <div
                              key={modId}
                              className={`bg-[#18181F] border transition-colors p-3.5 flex flex-col justify-between min-h-[154px] relative ${
                                mod.enabled ? 'border-[#FF5500]/70' : 'border-[#2A2A32]'
                              }`}
                            >
                              {mod.enabled && (
                                <div className="absolute top-0 left-0 right-0 h-[2px] bg-gradient-to-r from-[#FF5500] to-[#FF2A00]" />
                              )}
                              <div>
                                <div className="flex items-center justify-between gap-2 mb-2">
                                  <span className="text-sm font-semibold text-white truncate">
                                    {tr(`fireclient.module.${modId}.name`)}
                                  </span>
                                  <button
                                    onClick={() =>
                                      setState((prev) => ({
                                        ...prev,
                                        modules: {
                                          ...prev.modules,
                                          [modId]: { ...prev.modules[modId], enabled: !mod.enabled },
                                        },
                                      }))
                                    }
                                    className={`px-2.5 h-6 text-[11px] font-semibold border transition-colors cursor-pointer shrink-0 ${
                                      mod.enabled
                                        ? 'bg-[#FF4500] border-[#FF5500] text-white'
                                        : 'bg-[#14141A] border-[#2A2A32] text-[#A0A0AA] hover:text-white'
                                    }`}
                                  >
                                    {tr(mod.enabled ? 'fireclient.ui.on' : 'fireclient.ui.off')}
                                  </button>
                                </div>
                                <p className="text-xs text-[#A0A0AA] leading-relaxed">
                                  {tr(`fireclient.module.${modId}.desc`)}
                                </p>
                              </div>

                              <div className="grid grid-cols-[1fr_auto] gap-2 mt-4">
                                <button
                                  onClick={() => setListeningTarget(isListening ? null : modId)}
                                  className={`h-7 px-2 text-xs font-mono border truncate transition-colors cursor-pointer ${
                                    isListening
                                      ? 'bg-[#FF5500]/20 border-[#FF5500] text-[#FFB28A]'
                                      : 'bg-[#14141A] border-[#2A2A32] hover:border-[#FF5500] text-white'
                                  }`}
                                >
                                  {isListening ? tr('fireclient.ui.listening') : formatKey(mod.keybind)}
                                </button>
                                <button
                                  onClick={() => {
                                    setListeningTarget(null);
                                    setActiveSettings(modId);
                                  }}
                                  className="h-7 px-3 text-xs bg-[#14141A] hover:bg-[#1E1E28] border border-[#2A2A32] hover:border-[#FF5500] text-white transition-colors cursor-pointer"
                                >
                                  {tr('fireclient.ui.settings')}
                                </button>
                              </div>
                            </div>
                          );
                        })}
                      </div>
                    </div>

                    {/* Client Settings Section */}
                    <div className="space-y-3">
                      <div className="text-xs font-medium text-[#A0A0AA]">
                        {tr('fireclient.ui.client_settings')}
                      </div>
                      <div className="bg-[#18181F] border border-[#2A2A32] divide-y divide-[#22222A]">
                        <div className="px-4 py-3 flex items-center justify-between gap-4">
                          <div>
                            <div className="text-sm text-white font-medium">
                              {tr('fireclient.ui.custom_title_screen')}
                            </div>
                            <div className="text-xs text-[#A0A0AA]">
                              {tr('fireclient.ui.custom_title_screen_desc')}
                            </div>
                          </div>
                          <button
                            onClick={() =>
                              setState((prev) => ({ ...prev, customTitleScreen: !prev.customTitleScreen }))
                            }
                            className={`px-3 h-7 text-xs font-semibold border transition-colors cursor-pointer ${
                              state.customTitleScreen
                                ? 'bg-[#FF4500] border-[#FF5500] text-white'
                                : 'bg-[#14141A] border-[#2A2A32] text-[#A0A0AA]'
                            }`}
                          >
                            {tr(state.customTitleScreen ? 'fireclient.ui.on' : 'fireclient.ui.off')}
                          </button>
                        </div>

                        <div className="px-4 py-3 flex items-center justify-between gap-4">
                          <div>
                            <div className="text-sm text-white font-medium">
                              {tr('fireclient.ui.menu_keybind')}
                            </div>
                            <div className="text-xs text-[#A0A0AA]">
                              {tr('fireclient.ui.menu_keybind_desc')}
                            </div>
                          </div>
                          <button
                            onClick={() => setListeningTarget(listeningTarget === 'menu' ? null : 'menu')}
                            className={`px-3 h-7 text-xs font-mono border transition-colors cursor-pointer ${
                              listeningTarget === 'menu'
                                ? 'bg-[#FF5500]/20 border-[#FF5500] text-[#FFB28A]'
                                : 'bg-[#14141A] border-[#2A2A32] hover:border-[#FF5500] text-white'
                            }`}
                          >
                            {listeningTarget === 'menu'
                              ? tr('fireclient.ui.listening')
                              : formatKey(state.menuKeybind)}
                          </button>
                        </div>
                      </div>
                    </div>
                  </>
                ) : (
                  /* Dedicated Module Settings View */
                  <div className="space-y-4">
                    <div className="flex flex-wrap items-center justify-between gap-2 pb-3 border-b border-[#22222A]">
                      <button
                        onClick={() => {
                          setActiveSettings(null);
                          setListeningTarget(null);
                        }}
                        className="px-3 h-7 text-xs bg-[#14141A] hover:bg-[#1E1E28] border border-[#2A2A32] hover:border-[#FF5500] text-white cursor-pointer"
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
                          className="px-2.5 h-7 text-xs bg-[#14141A] hover:bg-[#1E1E28] border border-[#2A2A32] hover:border-[#FF5500] text-[#A0A0AA] hover:text-white cursor-pointer"
                        >
                          {tr('fireclient.ui.reset_defaults')}
                        </button>
                        <button
                          onClick={() =>
                            setListeningTarget(listeningTarget === activeSettings ? null : activeSettings)
                          }
                          className={`px-2.5 h-7 text-xs font-mono border cursor-pointer ${
                            listeningTarget === activeSettings
                              ? 'bg-[#FF5500]/20 border-[#FF5500] text-[#FFB28A]'
                              : 'bg-[#14141A] border-[#2A2A32] hover:border-[#FF5500] text-white'
                          }`}
                        >
                          {listeningTarget === activeSettings
                            ? tr('fireclient.ui.listening')
                            : formatKey(state.modules[activeSettings].keybind)}
                        </button>
                        <button
                          onClick={() =>
                            setState((prev) => ({
                              ...prev,
                              modules: {
                                ...prev.modules,
                                [activeSettings]: {
                                  ...prev.modules[activeSettings],
                                  enabled: !prev.modules[activeSettings].enabled,
                                },
                              },
                            }))
                          }
                          className={`px-3 h-7 text-xs font-semibold border cursor-pointer ${
                            state.modules[activeSettings].enabled
                              ? 'bg-[#FF4500] border-[#FF5500] text-white'
                              : 'bg-[#14141A] border-[#2A2A32] text-[#A0A0AA]'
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
                      <div className="text-xs text-[#A0A0AA] mt-0.5">
                        {tr(`fireclient.module.${activeSettings}.desc`)}
                      </div>
                    </div>

                    {/* Zoom Settings */}
                    {activeSettings === 'zoom' && (
                      <div className="space-y-2.5">
                        <div className="bg-[#18181F] border border-[#2A2A32] px-3.5 py-2.5 flex items-center justify-between">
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
                            className="px-3 h-7 text-xs bg-[#14141A] border border-[#2A2A32] hover:border-[#FF5500] text-white cursor-pointer"
                          >
                            {tr(`fireclient.setting.zoom.mode.${state.modules.zoom.mode}`)}
                          </button>
                        </div>

                        <div className="bg-[#18181F] border border-[#2A2A32] px-3.5 py-2.5 space-y-2">
                          <div className="flex justify-between text-sm">
                            <span className="text-white">{tr('fireclient.setting.zoom.factor')}</span>
                            <span className="font-mono text-[#FF5500] tabular-nums">
                              {state.modules.zoom.factor.toFixed(2)}x
                            </span>
                          </div>
                          <input
                            type="range"
                            min={2}
                            max={10}
                            step={0.25}
                            value={state.modules.zoom.factor}
                            onChange={(e) =>
                              setState((p) => ({
                                ...p,
                                modules: { ...p.modules, zoom: { ...p.modules.zoom, factor: Number(e.target.value) } },
                              }))
                            }
                            className="w-full accent-[#FF5500] cursor-pointer"
                          />
                        </div>

                        {(
                          [
                            ['smoothZoom', 'fireclient.setting.zoom.smooth'],
                            ['scrollZoom', 'fireclient.setting.zoom.scroll'],
                            ['smoothCamera', 'fireclient.setting.zoom.smooth_camera'],
                          ] as const
                        ).map(([field, key]) => (
                          <div
                            key={field}
                            className="bg-[#18181F] border border-[#2A2A32] px-3.5 py-2.5 flex items-center justify-between"
                          >
                            <span className="text-sm text-white">{tr(key)}</span>
                            <button
                              onClick={() =>
                                setState((p) => ({
                                  ...p,
                                  modules: {
                                    ...p.modules,
                                    zoom: { ...p.modules.zoom, [field]: !p.modules.zoom[field] },
                                  },
                                }))
                              }
                              className={`px-3 h-7 text-xs font-semibold border cursor-pointer ${
                                state.modules.zoom[field]
                                  ? 'bg-[#FF4500] border-[#FF5500] text-white'
                                  : 'bg-[#14141A] border-[#2A2A32] text-[#A0A0AA]'
                              }`}
                            >
                              {tr(state.modules.zoom[field] ? 'fireclient.ui.on' : 'fireclient.ui.off')}
                            </button>
                          </div>
                        ))}

                        <div className="bg-[#18181F] border border-[#2A2A32] px-3.5 py-2.5 space-y-2">
                          <div className="flex justify-between text-sm">
                            <span className="text-white">{tr('fireclient.setting.zoom.smooth_speed')}</span>
                            <span className="font-mono text-[#FF5500] tabular-nums">
                              {state.modules.zoom.smoothSpeed.toFixed(1)}
                            </span>
                          </div>
                          <input
                            type="range"
                            min={2}
                            max={25}
                            step={0.5}
                            value={state.modules.zoom.smoothSpeed}
                            onChange={(e) =>
                              setState((p) => ({
                                ...p,
                                modules: {
                                  ...p.modules,
                                  zoom: { ...p.modules.zoom, smoothSpeed: Number(e.target.value) },
                                },
                              }))
                            }
                            className="w-full accent-[#FF5500] cursor-pointer"
                          />
                        </div>
                      </div>
                    )}

                    {/* Hitbox Settings */}
                    {activeSettings === 'hitbox' && (
                      <div className="space-y-2.5">
                        <div className="bg-[#18181F] border border-[#2A2A32] px-3.5 py-2.5 flex items-center justify-between">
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
                            className="px-3 h-7 text-xs bg-[#14141A] border border-[#2A2A32] hover:border-[#FF5500] text-white cursor-pointer"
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

                        <div className="bg-[#18181F] border border-[#2A2A32] px-3.5 py-2.5 flex items-center justify-between">
                          <span className="text-sm text-white">{tr('fireclient.setting.hitbox.hide_eye_look')}</span>
                          <button
                            onClick={() =>
                              setState((p) => ({
                                ...p,
                                modules: {
                                  ...p.modules,
                                  hitbox: { ...p.modules.hitbox, hideEyeLook: !p.modules.hitbox.hideEyeLook },
                                },
                              }))
                            }
                            className={`px-3 h-7 text-xs font-semibold border cursor-pointer ${
                              state.modules.hitbox.hideEyeLook
                                ? 'bg-[#FF4500] border-[#FF5500] text-white'
                                : 'bg-[#14141A] border-[#2A2A32] text-[#A0A0AA]'
                            }`}
                          >
                            {tr(state.modules.hitbox.hideEyeLook ? 'fireclient.ui.on' : 'fireclient.ui.off')}
                          </button>
                        </div>

                        <div className="bg-[#18181F] border border-[#2A2A32] px-3.5 py-2.5 flex items-center justify-between">
                          <span className="text-sm text-white">{tr('fireclient.setting.hitbox.damage_highlight')}</span>
                          <button
                            onClick={() =>
                              setState((p) => ({
                                ...p,
                                modules: {
                                  ...p.modules,
                                  hitbox: { ...p.modules.hitbox, damageHighlight: !p.modules.hitbox.damageHighlight },
                                },
                              }))
                            }
                            className={`px-3 h-7 text-xs font-semibold border cursor-pointer ${
                              state.modules.hitbox.damageHighlight
                                ? 'bg-[#FF4500] border-[#FF5500] text-white'
                                : 'bg-[#14141A] border-[#2A2A32] text-[#A0A0AA]'
                            }`}
                          >
                            {tr(state.modules.hitbox.damageHighlight ? 'fireclient.ui.on' : 'fireclient.ui.off')}
                          </button>
                        </div>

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
                        {/* Real-Time Crosshair Live Preview Box */}
                        <div className="bg-[#18181F] border border-[#2A2A32] p-3.5 flex flex-wrap items-center justify-between gap-4">
                          <div className="space-y-2">
                            <div className="text-sm font-medium text-white">{tr('fireclient.ui.preview')}</div>
                            <button
                              onClick={() => setPreviewTargetColor((v) => !v)}
                              className={`px-3 h-7 text-xs border transition-colors cursor-pointer ${
                                previewTargetColor
                                  ? 'bg-[#FF5500]/20 border-[#FF5500] text-[#FFB28A]'
                                  : 'bg-[#14141A] border-[#2A2A32] text-white hover:border-[#FF5500]'
                              }`}
                            >
                              {tr('fireclient.ui.preview_target')}
                            </button>
                          </div>
                          <canvas
                            ref={crosshairPreviewRef}
                            width={180}
                            height={92}
                            className="border border-[#2A2A32]"
                          />
                        </div>

                        <div className="bg-[#18181F] border border-[#2A2A32] px-3.5 py-2.5 flex items-center justify-between">
                          <span className="text-sm text-white">{tr('fireclient.setting.crosshair.style')}</span>
                          <button
                            onClick={() => {
                              const styles = ['cross', 'dot', 'circle', 't_shape', 'cross_dot'] as const;
                              const idx = styles.indexOf(state.modules.crosshair.style);
                              const next = styles[(idx + 1) % styles.length];
                              setState((p) => ({
                                ...p,
                                modules: { ...p.modules, crosshair: { ...p.modules.crosshair, style: next } },
                              }));
                            }}
                            className="px-3 h-7 text-xs bg-[#14141A] border border-[#2A2A32] hover:border-[#FF5500] text-white cursor-pointer"
                          >
                            {tr(`fireclient.setting.crosshair.style.${state.modules.crosshair.style}`)}
                          </button>
                        </div>

                        {(
                          [
                            ['size', 'fireclient.setting.crosshair.size', 1, 20],
                            ['thickness', 'fireclient.setting.crosshair.thickness', 1, 5],
                            ['gap', 'fireclient.setting.crosshair.gap', 0, 15],
                          ] as const
                        ).map(([field, key, min, max]) => (
                          <div key={field} className="bg-[#18181F] border border-[#2A2A32] px-3.5 py-2.5 space-y-2">
                            <div className="flex justify-between text-sm">
                              <span className="text-white">{tr(key)}</span>
                              <span className="font-mono text-[#FF5500] tabular-nums">
                                {state.modules.crosshair[field]} px
                              </span>
                            </div>
                            <input
                              type="range"
                              min={min}
                              max={max}
                              step={1}
                              value={state.modules.crosshair[field]}
                              onChange={(e) =>
                                setState((p) => ({
                                  ...p,
                                  modules: {
                                    ...p.modules,
                                    crosshair: { ...p.modules.crosshair, [field]: Number(e.target.value) },
                                  },
                                }))
                              }
                              className="w-full accent-[#FF5500] cursor-pointer"
                            />
                          </div>
                        ))}

                        {(
                          [
                            ['outline', 'fireclient.setting.crosshair.outline'],
                            ['targetHighlight', 'fireclient.setting.crosshair.target_highlight'],
                            ['showThirdPerson', 'fireclient.setting.crosshair.third_person'],
                          ] as const
                        ).map(([field, key]) => (
                          <div
                            key={field}
                            className="bg-[#18181F] border border-[#2A2A32] px-3.5 py-2.5 flex items-center justify-between"
                          >
                            <span className="text-sm text-white">{tr(key)}</span>
                            <button
                              onClick={() =>
                                setState((p) => ({
                                  ...p,
                                  modules: {
                                    ...p.modules,
                                    crosshair: { ...p.modules.crosshair, [field]: !p.modules.crosshair[field] },
                                  },
                                }))
                              }
                              className={`px-3 h-7 text-xs font-semibold border cursor-pointer ${
                                state.modules.crosshair[field]
                                  ? 'bg-[#FF4500] border-[#FF5500] text-white'
                                  : 'bg-[#14141A] border-[#2A2A32] text-[#A0A0AA]'
                              }`}
                            >
                              {tr(state.modules.crosshair[field] ? 'fireclient.ui.on' : 'fireclient.ui.off')}
                            </button>
                          </div>
                        ))}

                        {renderRgbaSliders(
                          tr('fireclient.setting.crosshair.color'),
                          state.modules.crosshair.color,
                          (next) =>
                            setState((p) => ({
                              ...p,
                              modules: { ...p.modules, crosshair: { ...p.modules.crosshair, color: next } },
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
                      </div>
                    )}
                  </div>
                )}
              </div>
            </div>
          </div>
        )}

        {/* 4. In-Game HUD & Hitbox Visual-Only Simulation */}
        {screen === 'hud' && (
          <div className="relative w-full h-[540px] bg-gradient-to-b from-[#172030] via-[#1C2430] to-[#12161E] flex flex-col items-center justify-center overflow-hidden">
            {/* Simulated Arena Floor Grid */}
            <div className="absolute inset-x-0 bottom-0 h-44 bg-gradient-to-t from-[#0D0F14] to-transparent" />

            {/* Visual-Only Hitbox Combat Entity Mockup */}
            <div className="relative flex items-center justify-center">
              <div
                className="w-28 h-56 relative transition-colors"
                style={{
                  border: state.modules.hitbox.enabled
                    ? `2px solid ${rgbaCss(
                        hudHurtSim && state.modules.hitbox.damageHighlight
                          ? state.modules.hitbox.damageColor
                          : state.modules.hitbox.color
                      )}`
                    : '2px solid transparent',
                }}
              >
                {/* Silhouette */}
                <div className="absolute inset-x-5 top-3 h-10 bg-[#2C3344]/85 border border-[#454E63]" />
                <div className="absolute inset-x-4 top-14 h-20 bg-[#252B3B]/85 border border-[#454E63]" />
                <div className="absolute inset-x-5 top-35 bottom-2 bg-[#1F2433]/85 border border-[#454E63]" />

                {/* Vanilla Eye-Height Red Line & Blue Look Vector */}
                {state.modules.hitbox.enabled && !state.modules.hitbox.hideEyeLook && (
                  <>
                    <div className="absolute left-0 right-0 top-9 h-[2px] bg-[#FF2A2A]" />
                    <div className="absolute left-1/2 top-9 w-24 h-[2px] bg-[#2D7DFF] origin-left rotate-12" />
                  </>
                )}
              </div>

              {/* Center Crosshair + Preserved Vanilla Attack Cooldown Indicator */}
              <div className="absolute inset-0 flex flex-col items-center justify-center pointer-events-none">
                <canvas ref={hudCrosshairRef} width={96} height={96} />
                {/* Vanilla Attack Indicator preserved below crosshair */}
                <div className="w-10 h-1.5 bg-black/70 border border-white/25 -mt-6 overflow-hidden">
                  <div
                    className="h-full bg-white transition-all"
                    style={{ width: `${Math.round(hudAttackCooldown * 100)}%` }}
                  />
                </div>
              </div>
            </div>

            {/* Interactive Simulation Controls */}
            <div className="absolute bottom-4 left-4 right-4 flex flex-wrap items-center justify-between gap-3 bg-[#121216]/92 border border-[#2A2A32] px-4 py-2.5">
              <div className="flex flex-wrap items-center gap-2">
                <button
                  onClick={() => setHudAimSim((v) => !v)}
                  className={`px-3 h-7 text-xs border cursor-pointer transition-colors ${
                    hudAimSim
                      ? 'bg-[#FF5500] border-[#FF5500] text-white'
                      : 'bg-[#18181F] border-[#2A2A32] text-[#A0A0AA] hover:text-white'
                  }`}
                >
                  Target Aim: {hudAimSim ? 'Entity' : 'Air'}
                </button>
                <button
                  onClick={() => setHudHurtSim((v) => !v)}
                  className={`px-3 h-7 text-xs border cursor-pointer transition-colors ${
                    hudHurtSim
                      ? 'bg-[#FF5500] border-[#FF5500] text-white'
                      : 'bg-[#18181F] border-[#2A2A32] text-[#A0A0AA] hover:text-white'
                  }`}
                >
                  Simulate hurtTime &gt; 0
                </button>
                <label className="flex items-center gap-2 text-xs text-[#A0A0AA] ml-2">
                  <span>Attack Cooldown</span>
                  <input
                    type="range"
                    min={0}
                    max={1}
                    step={0.05}
                    value={hudAttackCooldown}
                    onChange={(e) => setHudAttackCooldown(Number(e.target.value))}
                    className="w-24 accent-[#FF5500] cursor-pointer"
                  />
                </label>
              </div>
              <button
                onClick={() => {
                  setActiveSettings('crosshair');
                  setScreen('gui');
                }}
                className="px-3 h-7 text-xs bg-[#24140F] border border-[#FF5500] text-[#FFE7DB] hover:bg-[#381A10] cursor-pointer"
              >
                Edit Crosshair &amp; Hitbox
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};
