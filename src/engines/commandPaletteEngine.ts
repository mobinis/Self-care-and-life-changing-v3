import type { LifeSkillPlaybook } from '../data/lifeSkillsPlaybook';
import { WHOLE_LIFE_DOMAINS } from './wholeLifeCatalog';
import type { GrowthHubId, SanctuaryRouteId, TimeBlockingModeId } from '../types';

export type CommandGroupId = 'Actions' | 'Navigate' | 'Playbook' | 'Your Life';

export interface CommandPaletteItem {
  id: string;
  group: CommandGroupId;
  title: string;
  subtitle: string;
  keywords?: string;
  action:
    | { kind: 'route'; route: SanctuaryRouteId; hub?: GrowthHubId; tbMode?: TimeBlockingModeId }
    | { kind: 'toolkit'; tab: 'dump' | 'matrix' | 'reset' | 'decide' | 'playbook'; playbookId?: string }
    | { kind: 'breath' }
    | { kind: 'mvd' }
    | { kind: 'theme' }
    | { kind: 'backup' }
    | { kind: 'rewards' }
    | { kind: 'quick_capture' };
}

export interface CommandSearchInput {
  query: string;
  habits: Array<{ id: string; n: string; anchorCue?: string }>;
  timeBlocks: Array<{ id: string; title: string; date: string; scheduledTime?: string; completed: boolean }>;
  systems: Array<{ id: string; name: string; anchorCue: string }>;
  learnedItems: Array<{ id: string; title: string; takeaway: string }>;
  books: Array<{ id: string; title: string; author: string }>;
  journals: Array<{ id: string; t: string; d: string; folder?: string }>;
  playbooks: LifeSkillPlaybook[];
  ventures?: Array<{ id: string; name: string; status: string }>;
}

export const STATIC_COMMAND_ITEMS: CommandPaletteItem[] = [
  // Quick Actions
  {
    id: 'act-playbook',
    group: 'Actions',
    title: 'Open Real-Life Playbook',
    subtitle: 'Scripts, calm checklists & practical skills',
    keywords: 'scripts boundaries money sleep communication guide',
    action: { kind: 'toolkit', tab: 'playbook' },
  },
  {
    id: 'act-dump',
    group: 'Actions',
    title: 'Brain Dump → Time Blocks',
    subtitle: 'Empty open loops straight into your day',
    keywords: 'capture inbox clear head tasks',
    action: { kind: 'toolkit', tab: 'dump' },
  },
  {
    id: 'act-matrix',
    group: 'Actions',
    title: '2×2 Priority Sort',
    subtitle: 'Do now, schedule, batch, or let go',
    keywords: 'eisenhower urgent important triage',
    action: { kind: 'toolkit', tab: 'matrix' },
  },
  {
    id: 'act-reset',
    group: 'Actions',
    title: 'Guided State Reset',
    subtitle: '2–4 minute shift for scattered, foggy, or tense energy',
    keywords: 'calm overwhelmed nervous system break',
    action: { kind: 'toolkit', tab: 'reset' },
  },
  {
    id: 'act-decide',
    group: 'Actions',
    title: '5-Min Decision Matrix',
    subtitle: 'Weigh two options calmly by values & reversibility',
    keywords: 'choose compare pros cons',
    action: { kind: 'toolkit', tab: 'decide' },
  },
  {
    id: 'act-breath',
    group: 'Actions',
    title: 'Breath Pacer (4-4-4-4)',
    subtitle: 'Start a steady box breathing reset',
    keywords: 'inhale exhale relax anxious',
    action: { kind: 'breath' },
  },
  {
    id: 'act-capture',
    group: 'Actions',
    title: 'Quick Capture',
    subtitle: 'Add a habit, block, note, or recall card',
    keywords: 'new create add',
    action: { kind: 'quick_capture' },
  },
  {
    id: 'act-mvd',
    group: 'Actions',
    title: 'Toggle Low-Energy / MVD Mode',
    subtitle: 'Shrink today down to essentials',
    keywords: 'minimum viable day tired gentle rest',
    action: { kind: 'mvd' },
  },
  {
    id: 'act-theme',
    group: 'Actions',
    title: 'Toggle Light / Dark Mode',
    subtitle: 'Switch between paper light and cozy dark',
    keywords: 'appearance night theme colors',
    action: { kind: 'theme' },
  },
  {
    id: 'act-backup',
    group: 'Actions',
    title: 'Export & Backups',
    subtitle: 'Save or restore your offline archive',
    keywords: 'json data export import privacy',
    action: { kind: 'backup' },
  },
  {
    id: 'act-rewards',
    group: 'Actions',
    title: 'Reward Store & Coins',
    subtitle: 'Spend earned coins on real rests & treats',
    keywords: 'xp shop coins shields',
    action: { kind: 'rewards' },
  },

  // Navigation Hubs
  { id: 'nav-today', group: 'Navigate', title: 'Today', subtitle: 'Daily anchors, rhythm & calm focus', action: { kind: 'route', route: 'today' } },
  { id: 'nav-tb-today', group: 'Navigate', title: 'Time Block — Day Canvas', subtitle: 'Sky Calendar & live timeline', action: { kind: 'route', route: 'timeblocking', tbMode: 'today' } },
  { id: 'nav-tb-plan', group: 'Navigate', title: 'Time Block — Horizon Plan', subtitle: 'Week & month planning canvas', action: { kind: 'route', route: 'timeblocking', tbMode: 'plan' } },
  { id: 'nav-tb-now', group: 'Navigate', title: 'Time Block — Focus Timer', subtitle: 'Single-task active session view', action: { kind: 'route', route: 'timeblocking', tbMode: 'now' } },
  { id: 'nav-reflect', group: 'Navigate', title: 'Reflect & Journal', subtitle: 'Quiet writing desk & CBT reframing', action: { kind: 'route', route: 'reflect' } },
  { id: 'nav-insights', group: 'Navigate', title: 'Insights', subtitle: '14-week heatmap, radar & follow-through', action: { kind: 'route', route: 'insights' } },
  { id: 'nav-ai-hub', group: 'Navigate', title: 'AI Hub & Harness V3', subtitle: 'Agent, squads, OpenRouter PKCE, MCP tools & queue', keywords: 'ai bot mcp oauth openrouter squad harness opencode', action: { kind: 'route', route: 'ai_hub' } },
  { id: 'nav-urge', group: 'Navigate', title: 'Urge Surfing & Anti-Goals', subtitle: 'Wave timer & protective boundaries', action: { kind: 'route', route: 'urge' } },
  { id: 'nav-reminders', group: 'Navigate', title: 'Alarms & Quiet Hours', subtitle: 'Schedules, exact alarms & wind-down rules', action: { kind: 'route', route: 'reminders' } },
  { id: 'nav-settings', group: 'Navigate', title: 'Settings', subtitle: 'Themes, pace limits & privacy defaults', action: { kind: 'route', route: 'settings' } },
  { id: 'nav-plugins', group: 'Navigate', title: 'Plugins & Add-ons', subtitle: 'Offline declarative workflows', action: { kind: 'route', route: 'plugins' } },

  // Growth Sub-Hubs
  { id: 'hub-systems', group: 'Navigate', title: 'Life Systems', subtitle: 'Repeatable methods & contingencies', action: { kind: 'route', route: 'growth', hub: 'systems' } },
  { id: 'hub-domains', group: 'Navigate', title: '16 Whole-Life Domains', subtitle: 'Scorecards, curriculum, checks & IF-THEN cues', action: { kind: 'route', route: 'growth', hub: 'domains' } },
  { id: 'hub-roadmap', group: 'Navigate', title: 'Roadmap', subtitle: '30d, 90d & yearly milestones', action: { kind: 'route', route: 'growth', hub: 'roadmap' } },
  { id: 'hub-recall', group: 'Navigate', title: 'Feynman Recall', subtitle: 'Teach-back lenses & confidence check', action: { kind: 'route', route: 'growth', hub: 'recall' } },
  { id: 'hub-learned', group: 'Navigate', title: 'Things I Learned', subtitle: 'Spaced repetition retrieval deck', action: { kind: 'route', route: 'growth', hub: 'things_learned' } },
  { id: 'hub-library', group: 'Navigate', title: 'Library', subtitle: 'Books, chapters, quotes & courses', action: { kind: 'route', route: 'growth', hub: 'library' } },
  { id: 'hub-body', group: 'Navigate', title: 'Calisthenics & Body', subtitle: 'Movement readiness & workout player', action: { kind: 'route', route: 'growth', hub: 'body' } },
  { id: 'hub-mindmap', group: 'Navigate', title: 'Mind Map Studio', subtitle: 'Visual concept links & systems map', action: { kind: 'route', route: 'growth', hub: 'mindmap' } },
  { id: 'hub-studio', group: 'Navigate', title: 'Transformation Studio', subtitle: 'Focus cycles & whole-life balance radar', action: { kind: 'route', route: 'growth', hub: 'studio' } },
  { id: 'hub-lab', group: 'Navigate', title: 'Progression Lab', subtitle: 'Targets, wellbeing & relationships', action: { kind: 'route', route: 'growth', hub: 'lab' } },
  { id: 'hub-exploration', group: 'Navigate', title: 'Explorations', subtitle: '7-day micro-pilots & curiosity', action: { kind: 'route', route: 'growth', hub: 'exploration' } },
  { id: 'hub-compounding', group: 'Navigate', title: 'Compounding', subtitle: 'Long-horizon habit slope', action: { kind: 'route', route: 'growth', hub: 'compounding' } },
  { id: 'hub-virtues', group: 'Navigate', title: 'Franklin Virtues', subtitle: 'Weekly focus & 13 character checks', action: { kind: 'route', route: 'growth', hub: 'virtues' } },
  {
    id: 'nav-money',
    group: 'Navigate',
    title: 'Money & Venture Pillar',
    subtitle: 'Cash flow, runway, skills, earning paths & ventures',
    keywords: 'money finance budget runway freelance agency saas affiliate ecommerce investing unit economics',
    action: { kind: 'route', route: 'money' },
  },
  {
    id: 'nav-money-editing',
    group: 'Navigate',
    title: '90-Day Short-Form Editing Path',
    subtitle: 'Configurable M0-M8 execution checklist & honest retro',
    keywords: 'editing capcut reels clients portfolio outreach income program',
    action: { kind: 'route', route: 'money' },
  },
  ...WHOLE_LIFE_DOMAINS.map((dom) => ({
    id: `wl-${dom.id}`,
    group: 'Navigate' as const,
    title: `Domain ${dom.order}: ${dom.title}`,
    subtitle: `${dom.pillarGroup.toUpperCase()} · ${dom.shortTitle} curriculum & actions`,
    keywords: `${dom.shortTitle} ${dom.pillarGroup} whole-life domain ${dom.microChallengeTitle}`,
    action: dom.linkedRoute
      ? ({ kind: 'route', route: dom.linkedRoute } as const)
      : ({ kind: 'route', route: 'growth', hub: 'domains' } as const),
  })),
];

function scoreTextMatch(item: CommandPaletteItem, q: string, tokens: string[]): number {
  const titleLower = item.title.toLowerCase();
  const subLower = item.subtitle.toLowerCase();
  const kwLower = (item.keywords ?? '').toLowerCase();
  const hay = `${titleLower} ${subLower} ${kwLower}`;

  if (!tokens.every((t) => hay.includes(t))) return -1;

  let score = 0;
  if (titleLower === q) score += 120;
  else if (titleLower.startsWith(q)) score += 80;
  else if (titleLower.includes(q)) score += 55;
  else if (kwLower.includes(q)) score += 35;
  else if (subLower.includes(q)) score += 20;

  if (item.group === 'Actions') score += 8;
  if (item.group === 'Playbook') score += 6;
  return score;
}

export function searchCommandItems(input: CommandSearchInput, limit = 24): CommandPaletteItem[] {
  const q = input.query.trim().toLowerCase();

  const playbookItems: CommandPaletteItem[] = input.playbooks.map((pb) => ({
    id: `pb-${pb.id}`,
    group: 'Playbook',
    title: pb.title,
    subtitle: `${pb.durationMinutes}m · ${pb.whenToUse}`,
    keywords: `${pb.category} ${pb.scripts.map((s) => s.label).join(' ')} ${pb.steps.join(' ')}`,
    action: { kind: 'toolkit', tab: 'playbook', playbookId: pb.id },
  }));

  if (!q) {
    // Calm default view: top actions + core hubs + featured playbooks
    return [
      ...STATIC_COMMAND_ITEMS.slice(0, 7),
      ...playbookItems.slice(0, 4),
      ...STATIC_COMMAND_ITEMS.filter((i) => i.group === 'Navigate').slice(0, 6),
    ];
  }

  const dynamicItems: CommandPaletteItem[] = [
    ...playbookItems,
    ...input.timeBlocks.slice(0, 60).map((b) => ({
      id: `blk-${b.id}`,
      group: 'Your Life' as const,
      title: b.title,
      subtitle: `${b.completed ? 'Completed block' : 'Time block'} · ${b.date}${b.scheduledTime ? ` at ${b.scheduledTime}` : ''}`,
      keywords: 'schedule calendar task block',
      action: { kind: 'route' as const, route: 'timeblocking' as const, tbMode: 'today' as const },
    })),
    ...input.habits.slice(0, 40).map((h) => ({
      id: `hab-${h.id}`,
      group: 'Your Life' as const,
      title: h.n,
      subtitle: h.anchorCue ? `Daily practice · ${h.anchorCue}` : 'Daily practice',
      keywords: 'habit anchor streak routine',
      action: { kind: 'route' as const, route: 'today' as const },
    })),
    ...input.systems.slice(0, 30).map((s) => ({
      id: `sys-${s.id}`,
      group: 'Your Life' as const,
      title: s.name,
      subtitle: `Life system · ${s.anchorCue}`,
      keywords: 'system method routine',
      action: { kind: 'route' as const, route: 'growth' as const, hub: 'systems' as const },
    })),
    ...input.learnedItems.slice(0, 40).map((l) => ({
      id: `lrn-${l.id}`,
      group: 'Your Life' as const,
      title: l.title,
      subtitle: `Recall card · ${l.takeaway}`,
      keywords: 'feynman memory study sm2',
      action: { kind: 'route' as const, route: 'growth' as const, hub: 'recall' as const },
    })),
    ...input.books.slice(0, 30).map((b) => ({
      id: `bk-${b.id}`,
      group: 'Your Life' as const,
      title: b.title,
      subtitle: `Book · ${b.author}`,
      keywords: 'library reading book',
      action: { kind: 'route' as const, route: 'growth' as const, hub: 'library' as const },
    })),
    ...(input.ventures ?? []).slice(0, 20).map((v) => ({
      id: `ven-${v.id}`,
      group: 'Your Life' as const,
      title: v.name,
      subtitle: `Venture · ${v.status}`,
      keywords: 'venture business money income',
      action: { kind: 'route' as const, route: 'money' as const },
    })),
    ...input.journals
      .filter((j) => (j.folder ?? 'active') === 'active')
      .slice(0, 30)
      .map((j) => ({
        id: `jr-${j.id}`,
        group: 'Your Life' as const,
        title: j.t.length > 62 ? `${j.t.slice(0, 62)}…` : j.t,
        subtitle: `Journal note · ${j.d}`,
        keywords: 'reflect note journal',
        action: { kind: 'route' as const, route: 'reflect' as const },
      })),
  ];

  const tokens = q.split(/\s+/).filter(Boolean);
  const all = [...STATIC_COMMAND_ITEMS, ...dynamicItems];
  const scored: Array<{ item: CommandPaletteItem; score: number }> = [];

  for (const item of all) {
    const score = scoreTextMatch(item, q, tokens);
    if (score >= 0) scored.push({ item, score });
  }

  scored.sort((a, b) => b.score - a.score || a.item.title.localeCompare(b.item.title));
  return scored.slice(0, limit).map((s) => s.item);
}
