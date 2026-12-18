import React from 'react';
import { MOD_FILES } from '../data/modFiles';

const MIXIN_ROWS = [
  {
    mixin: 'MinecraftClientMixin',
    target: 'MinecraftClient#setScreen(Screen)',
    role: 'Replaces vanilla TitleScreen with FireTitleScreen when Custom Title Screen is enabled',
  },
  {
    mixin: 'GameMenuScreenMixin',
    target: 'GameMenuScreen#initWidgets()',
    role: 'Injects FireClient Settings FireButton cleanly below the pause menu grid',
  },
  {
    mixin: 'KeyboardMixin',
    target: 'Keyboard#onKey(long, int, int, int, int)',
    role: 'Triggers menu & module keybinds strictly when currentScreen == null',
  },
  {
    mixin: 'MouseMixin',
    target: 'Mouse#onMouseButton / onMouseScroll / updateMouse',
    role: 'Mouse 4/5 binds, scroll-wheel zoom adjustment, and proportional zoom sensitivity scaling',
  },
  {
    mixin: 'GameRendererMixin',
    target: 'GameRenderer#getFov(Camera, float, boolean) -> float',
    role: 'Applies smooth exponential optical zoom to world FOV (1.21.4 float signature)',
  },
  {
    mixin: 'EntityRenderDispatcherMixin',
    target: 'EntityRenderDispatcher#renderHitbox / renderShadow (EntityRenderState)',
    role: 'Suppresses duplicate vanilla F3+B boxes and optionally hides entity shadows (Sodium-safe)',
  },
  {
    mixin: 'InGameHudMixin',
    target: 'InGameHud#renderCrosshair(DrawContext, RenderTickCounter)',
    role: 'Cancels only CROSSHAIR_TEXTURE, keeps vanilla Attack Indicator, supports F5 third-person',
  },
  {
    mixin: 'ParticleManagerMixin',
    target: 'ParticleManager#addParticle / addBlockBreak(ing)Particles',
    role: 'Spawn-time particle distance & block-break culling without touching Sodium/Iris render loops',
  },
  {
    mixin: 'ItemStackMixin',
    target: 'ItemStack#hasGlint() -> boolean',
    role: 'Client-thread-guarded enchantment glint toggle without touching VertexConsumer/RenderLayer internals',
  },
  {
    mixin: 'WeatherRenderingMixin',
    target: 'WeatherRendering#renderPrecipitation / addParticlesAndSound',
    role: 'Visual-only 1.21.4 rain & snow culling without mutating client/server world weather state',
  },
  {
    mixin: 'InactivityFpsLimiterMixin',
    target: 'InactivityFpsLimiter#update() -> int',
    role: 'Caps framerate cleanly when the Minecraft window is unfocused (10–60 FPS)',
  },
  {
    mixin: 'FireClient (Fabric API)',
    target: 'WorldRenderEvents.AFTER_ENTITIES',
    role: 'Renders visual-only PvP hitboxes reliably across vanilla/Sodium/Iris with red aim-in-reach highlight',
  },
  {
    mixin: 'FireClient (Fabric API)',
    target: 'HudRenderCallback.EVENT',
    role: 'Renders draggable HUD modules (Toggle Sprint, Armor Status, Potion Effects, FPS) on live gameplay HUD',
  },
];

export const BuildGuide: React.FC = () => {
  const javaCount = MOD_FILES.filter((f) => f.category === 'java').length;
  const totalLines = MOD_FILES.reduce((acc, f) => acc + f.lines, 0);

  return (
    <div className="space-y-8">
      {/* Verified 1.21.4 Dependency Matrix */}
      <div className="grid grid-cols-1 md:grid-cols-4 border border-[#2A2A32] bg-[#121216] divide-y md:divide-y-0 md:divide-x divide-[#2A2A32]">
        <div className="p-4">
          <div className="text-xs text-[#A0A0AA]">Minecraft Target</div>
          <div className="font-mono text-lg font-semibold text-white mt-1 tabular-nums">1.21.4</div>
          <div className="text-xs text-[#72727E] mt-1">Java 21 · Client Only</div>
        </div>
        <div className="p-4">
          <div className="text-xs text-[#A0A0AA]">Yarn Mappings</div>
          <div className="font-mono text-lg font-semibold text-white mt-1 tabular-nums">1.21.4+build.8</div>
          <div className="text-xs text-[#72727E] mt-1">Fabric Loom 1.10.5</div>
        </div>
        <div className="p-4">
          <div className="text-xs text-[#A0A0AA]">Fabric Loader &amp; API</div>
          <div className="font-mono text-lg font-semibold text-white mt-1 tabular-nums">0.16.14</div>
          <div className="text-xs text-[#72727E] mt-1 font-mono">API 0.119.4+1.21.4</div>
        </div>
        <div className="p-4">
          <div className="text-xs text-[#A0A0AA]">Repository Footprint</div>
          <div className="font-mono text-lg font-semibold text-[#E83B48] mt-1 tabular-nums">
            {MOD_FILES.length} files
          </div>
          <div className="text-xs text-[#72727E] mt-1 font-mono tabular-nums">
            {javaCount} Java · {totalLines.toLocaleString()} lines
          </div>
        </div>
      </div>

      {/* Mixin Architecture Table */}
      <div className="space-y-3">
        <h2 className="font-display text-lg font-semibold text-white">
          Verified Minecraft 1.21.4 Mixin &amp; HUD Hooks
        </h2>
        <div className="border border-[#2A2A32] bg-[#121216] overflow-x-auto">
          <table className="w-full text-left border-collapse">
            <thead>
              <tr className="border-b border-[#2A2A32] bg-[#0E0E12] text-xs text-[#A0A0AA]">
                <th className="py-2.5 px-4 font-medium">Hook / Mixin</th>
                <th className="py-2.5 px-4 font-medium">1.21.4 Yarn Target</th>
                <th className="py-2.5 px-4 font-medium">Responsibility</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#22222A] text-xs">
              {MIXIN_ROWS.map((row) => (
                <tr key={row.mixin} className="hover:bg-[#18181F]">
                  <td className="py-3 px-4 font-mono text-[#E83B48] whitespace-nowrap">{row.mixin}</td>
                  <td className="py-3 px-4 font-mono text-white whitespace-nowrap">{row.target}</td>
                  <td className="py-3 px-4 text-[#A0A0AA]">{row.role}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {/* Build & GitHub Actions Instructions */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="border border-[#2A2A32] bg-[#121216] p-5 space-y-3">
          <h3 className="font-display text-base font-semibold text-white">
            01. Automatic GitHub Releases Pipeline
          </h3>
          <p className="text-sm text-[#A0A0AA] leading-relaxed">
            Unzip the downloaded archive and push it directly to a GitHub repository on the{' '}
            <span className="font-mono text-white">main</span> branch. The included{' '}
            <span className="font-mono text-white">.github/workflows/build.yml</span> workflow sets up
            Temurin JDK 21 and Gradle 8.12.1, compiles with UTF-8 encoding, excludes{' '}
            <span className="font-mono text-white">-sources.jar</span> and{' '}
            <span className="font-mono text-white">-dev.jar</span>, and publishes{' '}
            <span className="font-mono text-white">fireclient-1.0.0.jar</span> under tag{' '}
            <span className="font-mono text-[#E83B48]">build-&lt;run_number&gt;</span>.
          </p>
        </div>

        <div className="border border-[#2A2A32] bg-[#121216] p-5 space-y-3">
          <h3 className="font-display text-base font-semibold text-white">
            02. Local Gradle Build &amp; Installation
          </h3>
          <div className="bg-[#0B0B0F] border border-[#22222A] p-3 font-mono text-xs text-[#E2E2EA] space-y-1">
            <div># Compile with Java 21 + Gradle 8.12+</div>
            <div className="text-[#E83B48]">gradle build</div>
            <div className="pt-2"># Playable output JAR</div>
            <div className="text-white">build/libs/fireclient-1.0.0.jar</div>
          </div>
        </div>
      </div>
    </div>
  );
};
