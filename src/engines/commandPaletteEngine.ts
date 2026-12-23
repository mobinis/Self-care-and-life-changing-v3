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
    | {
        kind: 'route';
        route: SanctuaryRouteId;
        hub?: GrowthHubId;
        tbMode?: TimeBlockingModeId;
        section?: string;
        libraryTab?: 'books' | 'videos' | 'clx' | 'voice';
      }
    | { kind: 'toolkit'; tab: 'dump' | 'matrix' | 'reset' | 'decide' | 'playbook'; playbookId?: string }
    | { kind: 'breath' }
    | { kind: 'mvd' }
    | { kind: 'theme' }
    | { kind: 'backup' }
    | { kind: 'rewards' }
    | { kind: 'quick_capture' }
    | { kind: 'resource_capture' }
    | { kind: 'open_resource'; resourceId: string }
    | { kind: 'open_pack'; packId: string };
}

export interface CommandResourceFilters {
  kind?: string | null;
  domainId?: string | null;
  status?: string | null;
  sourceRole?: string | null;
}

export interface CommandSearchInput {
  query: string;
  resourceFilters?: CommandResourceFilters;
  habits: Array<{ id: string; n: string; anchorCue?: string }>;
  timeBlocks: Array<{ id: string; title: string; date: string; scheduledTime?: string; completed: boolean }>;
  systems: Array<{ id: string; name: string; anchorCue: string }>;
  learnedItems: Array<{ id: string; title: string; takeaway: string }>;
  books: Array<{ id: string; title: string; author: string }>;
  journals: Array<{ id: string; t: string; d: string; folder?: string }>;
  playbooks: LifeSkillPlaybook[];
  ventures?: Array<{ id: string; name: string; status: string }>;
  roadmapGoals?: Array<{ id: string; title: string; horizon: string; status: string }>;
  measurableTargets?: Array<{ id: string; title: string; unit: string; currentValue: number; targetValue: number }>;
  explorations?: Array<{ id: string; title: string; status: string }>;
  videoCourses?: Array<{ id: string; title: string; instructor: string }>;
  clxPackages?: Array<{ id: string; title: string; subtitle: string }>;
  curatedResources?: Array<{
    id: string;
    title: string;
    kind: string;
    author?: string | null;
    archived?: boolean;
    domainId?: string | null;
    tags?: string[];
    provenance?: string | null;
    sourceUrl?: string | null;
    description?: string | null;
    status?: string | null;
    sourceRoles?: string[];
    verificationStatus?: string | null;
    classificationStatus?: string | null;
    linkedLabels?: string[];
  }>;
  researchPacks?: Array<{
    id: string;
    title: string;
    researchQuestion: string;
    referenceCount: number;
    archived?: boolean;
    claimsText?: string[];
    sourceRoles?: string[];
  }>;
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
    subtitle: 'Add a habit, block, horizon, or note',
    keywords: 'new create add quick add',
    action: { kind: 'quick_capture' },
  },
  {
    id: 'act-resource-capture',
    group: 'Actions',
    title: 'Add / Import Resource or Research Pack',
    subtitle: 'Save URL, Markdown, JSON pack, CSV, BibTeX, or PDF',
    keywords: 'url bookmark pdf markdown csv bibtex research pack import capture share add resource',
    action: { kind: 'resource_capture' },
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
    subtitle: 'Save or restore your localStorage archive',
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

  // 5 Primary Destinations + Child Routes
  {
    id: 'nav-today',
    group: 'Navigate',
    title: 'Today',
    subtitle: 'Daily anchors, rhythm & calm focus',
    keywords: 'home now agenda pulse',
    action: { kind: 'route', route: 'today' },
  },
  {
    id: 'nav-plan',
    group: 'Navigate',
    title: 'Plan Workspace',
    subtitle: 'Goals, roadmaps, horizons, systems & time blocks',
    keywords: 'plan roadmap horizons systems targets priorities',
    action: { kind: 'route', route: 'plan', section: 'overview' },
  },
  {
    id: 'nav-learn',
    group: 'Navigate',
    title: 'Learn Workspace',
    subtitle: 'Whole-life domains, .clx packs, courses, finance & recall',
    keywords: 'learn study curriculum voice practice courses',
    action: { kind: 'route', route: 'learn', section: 'continue' },
  },
  {
    id: 'nav-vault',
    group: 'Navigate',
    title: 'Vault Workspace',
    subtitle: 'Journal, Things Learned, saved resources & Mind Map',
    keywords: 'vault reflect notes archive mind map records',
    action: { kind: 'route', route: 'vault', section: 'journal' },
  },
  {
    id: 'nav-you',
    group: 'Navigate',
    title: 'You Workspace',
    subtitle: 'Profile, domains, insights, money, body, settings & tools',
    keywords: 'you profile account preferences configuration',
    action: { kind: 'route', route: 'you', section: 'overview' },
  },

  // Plan Child Tools
  { id: 'nav-tb-today', group: 'Navigate', title: 'Time Block — Day Canvas', subtitle: 'Sky Calendar & live timeline', action: { kind: 'route', route: 'timeblocking', tbMode: 'today' } },
  { id: 'nav-tb-plan', group: 'Navigate', title: 'Time Block — Horizon Plan', subtitle: 'Week & month planning canvas', action: { kind: 'route', route: 'timeblocking', tbMode: 'plan' } },
  { id: 'nav-tb-now', group: 'Navigate', title: 'Time Block — Focus Timer', subtitle: 'Single-task active session view', action: { kind: 'route', route: 'timeblocking', tbMode: 'now' } },
  { id: 'hub-systems', group: 'Navigate', title: 'Life Systems (Plan)', subtitle: 'Repeatable methods & contingencies', action: { kind: 'route', route: 'plan', section: 'systems', hub: 'systems' } },
  { id: 'hub-roadmap', group: 'Navigate', title: 'Roadmap (Plan)', subtitle: '30d, 90d & yearly milestones', action: { kind: 'route', route: 'plan', section: 'roadmap', hub: 'roadmap' } },
  { id: 'hub-studio', group: 'Navigate', title: 'Transformation Cycles (Plan)', subtitle: 'Focus cycles & whole-life domain balance', action: { kind: 'route', route: 'plan', section: 'roadmap', hub: 'studio' } },
  { id: 'hub-lab', group: 'Navigate', title: 'Targets & Progression Lab (Plan)', subtitle: 'Targets, wellbeing & planning reviews', action: { kind: 'route', route: 'plan', section: 'targets', hub: 'lab' } },

  // Learn Sub-Sections
  { id: 'hub-domains', group: 'Navigate', title: '16 Whole-Life Domains (Learn)', subtitle: 'Scorecards, curriculum, checks & IF-THEN cues', action: { kind: 'route', route: 'learn', section: 'domains', hub: 'domains' } },
  { id: 'hub-clx', group: 'Navigate', title: '.clx Learning Studio (Learn)', subtitle: 'Modular offline courses & timestamp notes', keywords: 'clx packages modules courses', action: { kind: 'route', route: 'learn', section: 'courses', libraryTab: 'clx' } },
  { id: 'hub-voice', group: 'Navigate', title: 'English Voice Practice Studio (Learn)', subtitle: 'Speaking prompts, shadowing & fluency practice', keywords: 'english speech speaking pronunciation', action: { kind: 'route', route: 'learn', section: 'courses', libraryTab: 'voice' } },
  { id: 'hub-library', group: 'Navigate', title: 'Library — Books & Notes (Learn)', subtitle: 'Books, chapters, quotes & courses', action: { kind: 'route', route: 'learn', section: 'resources', libraryTab: 'books', hub: 'library' } },
  { id: 'hub-exploration', group: 'Navigate', title: 'Explorations & Micro-Pilots (Learn)', subtitle: '7-day micro-pilots & curiosity', action: { kind: 'route', route: 'learn', section: 'resources', hub: 'exploration' } },
  { id: 'nav-money-learn', group: 'Navigate', title: 'Financial Literacy Curriculum (Learn)', subtitle: '7 practical money tracks & self-checks', keywords: 'money literacy tracks budget curriculum', action: { kind: 'route', route: 'learn', section: 'finance' } },

  // Vault Sub-Sections
  { id: 'nav-reflect', group: 'Navigate', title: 'Reflect & Journal (Vault)', subtitle: 'Quiet writing desk & CBT reframing', action: { kind: 'route', route: 'vault', section: 'journal' } },
  { id: 'hub-learned', group: 'Navigate', title: 'Things I Learned (Vault)', subtitle: 'Spaced repetition retrieval deck & quotes', action: { kind: 'route', route: 'vault', section: 'knowledge', hub: 'things_learned' } },
  { id: 'nav-vault-resources', group: 'Navigate', title: 'Saved Resources (Vault)', subtitle: 'Books, courses & .clx resource index', action: { kind: 'route', route: 'vault', section: 'resources' } },
  { id: 'hub-recall', group: 'Navigate', title: 'Feynman Recall (Learn)', subtitle: 'Teach-back lenses & active recall practice', keywords: 'recall feynman practice retrieve', action: { kind: 'route', route: 'learn', section: 'resources', hub: 'recall' } },
  { id: 'hub-mindmap', group: 'Navigate', title: 'Mind Map Studio (Vault)', subtitle: 'Visual concept links & systems map', action: { kind: 'route', route: 'vault', section: 'mindmap', hub: 'mindmap' } },

  // You Sub-Sections & Tools
  { id: 'nav-insights', group: 'Navigate', title: 'Insights (You)', subtitle: '14-week heatmap, radar & follow-through', action: { kind: 'route', route: 'you', section: 'insights' } },
  { id: 'hub-compounding', group: 'Navigate', title: 'Compounding (You)', subtitle: 'Long-horizon habit slope & trends', action: { kind: 'route', route: 'you', section: 'insights' } },
  { id: 'hub-body', group: 'Navigate', title: 'Calisthenics & Body (You)', subtitle: 'Movement readiness & workout player', action: { kind: 'route', route: 'you', section: 'body', hub: 'body' } },
  { id: 'hub-virtues', group: 'Navigate', title: 'Franklin Virtues (You)', subtitle: 'Weekly focus & 13 character checks', action: { kind: 'route', route: 'you', section: 'body', hub: 'virtues' } },
  { id: 'nav-ai-hub', group: 'Navigate', title: 'AI Hub & Harness V3 (You)', subtitle: 'Agent, squads, OpenRouter PKCE, MCP tools & queue', keywords: 'ai bot mcp oauth openrouter squad harness opencode', action: { kind: 'route', route: 'ai_hub' } },
  { id: 'nav-urge', group: 'Navigate', title: 'Urge Surfing & Anti-Goals (Today)', subtitle: 'Wave timer & protective boundaries', action: { kind: 'route', route: 'urge' } },
  { id: 'nav-reminders', group: 'Navigate', title: 'Alarms & Quiet Hours (You)', subtitle: 'Schedules & wind-down preview (OS alarms are Android-only)', action: { kind: 'route', route: 'reminders' } },
  { id: 'nav-settings', group: 'Navigate', title: 'Settings (You)', subtitle: 'Themes, pace limits & privacy defaults', action: { kind: 'route', route: 'settings' } },
  { id: 'nav-plugins', group: 'Navigate', title: 'Plugins & Add-ons (You)', subtitle: 'Offline declarative workflows & .cxext studio', action: { kind: 'route', route: 'plugins' } },
  {
    id: 'nav-money',
    group: 'Navigate',
    title: 'Money & Venture Pillar (You)',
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
      : ({ kind: 'route', route: 'learn', section: 'domains', hub: 'domains' } as const),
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

  const rf = input.resourceFilters;
  const hasResourceFilters = Boolean(rf?.kind || rf?.domainId || rf?.status || rf?.sourceRole);

  if (!q && !hasResourceFilters) {
    // Calm default view: top actions + 5 destinations + featured playbooks
    const primaryDestIds = new Set(['nav-today', 'nav-plan', 'nav-learn', 'nav-vault', 'nav-you', 'nav-tb-today']);
    return [
      ...STATIC_COMMAND_ITEMS.slice(0, 7),
      ...playbookItems.slice(0, 4),
      ...STATIC_COMMAND_ITEMS.filter((i) => primaryDestIds.has(i.id)),
    ];
  }

  const filteredCurated = (input.curatedResources ?? [])
    .filter((r) => !r.archived)
    .filter((r) => {
      if (rf?.kind && r.kind !== rf.kind) return false;
      if (rf?.domainId && r.domainId !== rf.domainId) return false;
      if (rf?.status && r.status !== rf.status) return false;
      if (rf?.sourceRole && !(r.sourceRoles ?? []).includes(rf.sourceRole)) return false;
      return true;
    });

  const filteredPacks = (input.researchPacks ?? [])
    .filter((p) => !p.archived)
    .filter((p) => {
      if (rf?.kind || rf?.status || rf?.domainId) return false;
      if (rf?.sourceRole && !(p.sourceRoles ?? []).includes(rf.sourceRole)) return false;
      return true;
    });

  const curatedItems: CommandPaletteItem[] = filteredCurated
    .slice(0, 50)
    .map((r) => {
      const domainShort = r.domainId ? r.domainId.replace(/^wl_/, '').replace(/_/g, ' ') : null;
      const statusBit =
        r.verificationStatus === 'broken_link'
          ? 'broken link'
          : r.classificationStatus === 'needs_review'
            ? 'Review classification'
            : r.status === 'reading'
              ? 'Continue learning'
              : 'Open resource';
      const subtitleParts = [
        statusBit,
        r.kind.replace(/_/g, ' '),
        r.author || null,
        domainShort,
        r.provenance ? r.provenance.replace(/_/g, ' ') : null,
      ].filter(Boolean);
      return {
        id: `cur-${r.id}`,
        group: 'Your Life' as const,
        title: r.title,
        subtitle: subtitleParts.join(' · '),
        keywords: [
          'resource library curated',
          r.kind.replace(/_/g, ' '),
          domainShort ?? '',
          r.sourceUrl ?? '',
          r.description ?? '',
          r.provenance?.replace(/_/g, ' ') ?? '',
          r.verificationStatus?.replace(/_/g, ' ') ?? '',
          r.classificationStatus?.replace(/_/g, ' ') ?? '',
          ...(r.tags ?? []),
          ...(r.linkedLabels ?? []),
        ]
          .filter(Boolean)
          .join(' '),
        action: { kind: 'open_resource' as const, resourceId: r.id },
      };
    });

  const packItems: CommandPaletteItem[] = filteredPacks
    .slice(0, 30)
    .map((p) => ({
      id: `rpack-${p.id}`,
      group: 'Your Life' as const,
      title: p.title,
      subtitle: `Open pack · ${p.referenceCount} sources · ${p.researchQuestion}`,
      keywords: [
        'research pack citations synthesis vault learn',
        ...(p.claimsText ?? []),
      ].join(' '),
      action: { kind: 'open_pack' as const, packId: p.id },
    }));

  if (hasResourceFilters && !q) {
    return [...packItems, ...curatedItems].slice(0, limit);
  }

  const dynamicItems: CommandPaletteItem[] = [
    ...playbookItems,
    ...input.timeBlocks.slice(0, 60).map((b) => ({
      id: `blk-${b.id}`,
      group: 'Your Life' as const,
      title: b.title,
      subtitle: `${b.completed ? 'Completed block' : 'Time block'} · ${b.date}${b.scheduledTime ? ` at ${b.scheduledTime}` : ''}`,
      keywords: 'schedule calendar task block plan',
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
      keywords: 'system method routine plan',
      action: { kind: 'route' as const, route: 'plan' as const, section: 'systems', hub: 'systems' as const },
    })),
    ...(input.roadmapGoals ?? []).slice(0, 30).map((g) => ({
      id: `goal-${g.id}`,
      group: 'Your Life' as const,
      title: g.title,
      subtitle: `Roadmap goal (${g.horizon.toUpperCase()}) · ${g.status}`,
      keywords: 'goal roadmap milestone plan',
      action: { kind: 'route' as const, route: 'plan' as const, section: 'roadmap', hub: 'roadmap' as const },
    })),
    ...(input.measurableTargets ?? []).slice(0, 30).map((t) => ({
      id: `tgt-${t.id}`,
      group: 'Your Life' as const,
      title: t.title,
      subtitle: `Target · ${t.currentValue}/${t.targetValue} ${t.unit}`,
      keywords: 'target metric goal plan',
      action: { kind: 'route' as const, route: 'plan' as const, section: 'targets', hub: 'lab' as const },
    })),
    ...(input.explorations ?? []).slice(0, 20).map((e) => ({
      id: `exp-${e.id}`,
      group: 'Your Life' as const,
      title: e.title,
      subtitle: `Exploration · ${e.status}`,
      keywords: 'exploration pilot experiment learn',
      action: { kind: 'route' as const, route: 'learn' as const, section: 'resources', hub: 'exploration' as const },
    })),
    ...input.learnedItems.slice(0, 40).map((l) => ({
      id: `lrn-${l.id}`,
      group: 'Your Life' as const,
      title: l.title,
      subtitle: `Recall card · ${l.takeaway}`,
      keywords: 'feynman memory study sm2 vault',
      action: { kind: 'route' as const, route: 'vault' as const, section: 'records', hub: 'recall' as const },
    })),
    ...input.books.slice(0, 30).map((b) => ({
      id: `bk-${b.id}`,
      group: 'Your Life' as const,
      title: b.title,
      subtitle: `Book · ${b.author}`,
      keywords: 'library reading book learn vault',
      action: { kind: 'route' as const, route: 'learn' as const, section: 'resources', libraryTab: 'books' as const, hub: 'library' as const },
    })),
    ...(input.videoCourses ?? []).slice(0, 30).map((v) => ({
      id: `vid-${v.id}`,
      group: 'Your Life' as const,
      title: v.title,
      subtitle: `Video course · ${v.instructor}`,
      keywords: 'video course lesson learn',
      action: { kind: 'route' as const, route: 'learn' as const, section: 'courses', libraryTab: 'videos' as const, hub: 'library' as const },
    })),
    ...(input.clxPackages ?? []).slice(0, 20).map((p) => ({
      id: `clx-${p.id}`,
      group: 'Your Life' as const,
      title: p.title,
      subtitle: `.clx study pack · ${p.subtitle}`,
      keywords: 'clx course curriculum learn',
      action: { kind: 'route' as const, route: 'learn' as const, section: 'courses', libraryTab: 'clx' as const, hub: 'library' as const },
    })),
    ...curatedItems,
    ...packItems,
    ...(input.ventures ?? []).slice(0, 20).map((v) => ({
      id: `ven-${v.id}`,
      group: 'Your Life' as const,
      title: v.name,
      subtitle: `Venture · ${v.status}`,
      keywords: 'venture business money income you',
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
        keywords: 'reflect note journal vault',
        action: { kind: 'route' as const, route: 'vault' as const, section: 'journal' },
      })),
  ];

  const tokens = q.split(/\s+/).filter(Boolean);
  const all = hasResourceFilters
    ? [...curatedItems, ...packItems]
    : [...STATIC_COMMAND_ITEMS, ...dynamicItems];
  const scored: Array<{ item: CommandPaletteItem; score: number }> = [];

  for (const item of all) {
    const score = scoreTextMatch(item, q, tokens);
    if (score >= 0) scored.push({ item, score });
  }

  scored.sort((a, b) => b.score - a.score || a.item.title.localeCompare(b.item.title));
  return scored.slice(0, limit).map((s) => s.item);
}
