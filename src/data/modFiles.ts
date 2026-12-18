import JSZip from 'jszip';

export interface ModFileEntry {
  path: string;
  content: string;
  category: 'build' | 'workflow' | 'resources' | 'java';
  lines: number;
}

// Directly load the actual generated Minecraft 1.21.4 Fabric mod files as raw text
const rawModules = import.meta.glob<string>(
  [
    '/gradle.properties',
    '/settings.gradle',
    '/build.gradle',
    '/.github/workflows/build.yml',
    '/src/main/resources/fabric.mod.json',
    '/src/main/resources/fireclient.mixins.json',
    '/src/main/resources/assets/fireclient/lang/*.json',
    '/src/main/java/com/fireclient/**/*.java',
  ],
  { query: '?raw', import: 'default', eager: true }
);

const MOD_GITIGNORE = `# Gradle & Java
.gradle/
build/
out/
run/
release-artifacts/
*.class
*.jar
!gradle/wrapper/gradle-wrapper.jar
*.log

# IDE
.idea/
*.iml
*.ipr
*.iws
.vscode/
.settings/
.classpath
.project

# OS
.DS_Store
Thumbs.db
`;

function classifyPath(path: string): ModFileEntry['category'] {
  if (path.startsWith('.github/')) return 'workflow';
  if (path.startsWith('src/main/java/')) return 'java';
  if (path.startsWith('src/main/resources/')) return 'resources';
  return 'build';
}

const rawEntries: ModFileEntry[] = [
  {
    path: '.gitignore',
    content: MOD_GITIGNORE,
    category: 'build',
    lines: MOD_GITIGNORE.split('\n').length,
  },
  ...Object.entries(rawModules).map(([rawPath, content]): ModFileEntry => {
    const cleanPath = rawPath.startsWith('/') ? rawPath.slice(1) : rawPath;
    return {
      path: cleanPath,
      content,
      category: classifyPath(cleanPath),
      lines: content.split('\n').length,
    };
  }),
];

export const MOD_FILES: ModFileEntry[] = rawEntries.sort((a, b) => {
  const order: Record<ModFileEntry['category'], number> = { build: 0, workflow: 1, resources: 2, java: 3 };
  if (order[a.category] !== order[b.category]) {
    return order[a.category] - order[b.category];
  }
  return a.path.localeCompare(b.path);
});

export function getLangBundle(code: 'en_us' | 'vi_vn'): Record<string, string> {
  const targetPath = `src/main/resources/assets/fireclient/lang/${code}.json`;
  const entry = MOD_FILES.find((f) => f.path === targetPath);
  if (!entry) return {};
  try {
    return JSON.parse(entry.content) as Record<string, string>;
  } catch {
    return {};
  }
}

export async function downloadModZip(): Promise<void> {
  const zip = new JSZip();
  for (const file of MOD_FILES) {
    zip.file(file.path, file.content);
  }
  const blob = await zip.generateAsync({ type: 'blob' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = 'fireclient-1.21.4-fabric.zip';
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  URL.revokeObjectURL(url);
}
