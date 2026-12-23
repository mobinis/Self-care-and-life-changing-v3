import type {
  GrowthHubId,
  LearnSectionId,
  PlanSectionId,
  PrimaryDestinationId,
  SanctuaryRouteId,
  TimeBlockingModeId,
  VaultSectionId,
  YouSectionId,
} from '../types';

export interface PrimaryDestinationSpec {
  id: PrimaryDestinationId;
  label: string;
  description: string;
}

export const PRIMARY_DESTINATIONS: readonly PrimaryDestinationSpec[] = [
  { id: 'today', label: 'Today', description: 'Daily focus, schedule, practices & quick hubs' },
  { id: 'plan', label: 'Plan', description: 'Goals, roadmaps, horizons, systems & time blocking' },
  { id: 'learn', label: 'Learn', description: 'Domains, courses, .clx packs, finance & recall' },
  { id: 'vault', label: 'Vault', description: 'Journal, notes, saved resources, records & mind map' },
  { id: 'you', label: 'You', description: 'Profile, insights, money, body, settings & tools' },
] as const;

export interface NavigationSnapshot {
  route: SanctuaryRouteId;
  planSection: PlanSectionId;
  learnSection: LearnSectionId;
  vaultSection: VaultSectionId;
  youSection: YouSectionId;
  growthHub: GrowthHubId;
  tbMode: TimeBlockingModeId;
  libraryTab: 'books' | 'videos' | 'clx' | 'voice';
  learnResourceMode: 'books' | 'explorations' | 'recall';
  youBodyMode: 'body' | 'virtues';
}

export const DEFAULT_NAVIGATION_SNAPSHOT: NavigationSnapshot = {
  route: 'today',
  planSection: 'overview',
  learnSection: 'continue',
  vaultSection: 'journal',
  youSection: 'overview',
  growthHub: 'systems',
  tbMode: 'today',
  libraryTab: 'books',
  learnResourceMode: 'books',
  youBodyMode: 'body',
};

const VALID_PLAN_SECTIONS = new Set<PlanSectionId>(['overview', 'timeblocking', 'roadmap', 'systems', 'targets']);
const VALID_LEARN_SECTIONS = new Set<LearnSectionId>(['continue', 'domains', 'courses', 'finance', 'resources']);
const VALID_VAULT_SECTIONS = new Set<VaultSectionId>(['journal', 'knowledge', 'resources', 'records', 'mindmap']);
const VALID_YOU_SECTIONS = new Set<YouSectionId>(['overview', 'insights', 'money', 'body', 'settings']);
const VALID_TB_MODES = new Set<TimeBlockingModeId>(['today', 'week', 'month', 'inbox', 'review', 'now', 'plan']);
const VALID_LIB_TABS = new Set<'books' | 'videos' | 'clx' | 'voice'>(['books', 'videos', 'clx', 'voice']);
const VALID_ROUTES = new Set<SanctuaryRouteId>([
  'today',
  'plan',
  'learn',
  'vault',
  'you',
  'timeblocking',
  'growth',
  'insights',
  'reflect',
  'money',
  'urge',
  'ai_hub',
  'settings',
  'reminders',
  'plugins',
  'plugin_editor',
  'plugin_detail',
]);

export interface NavigationIntentOptions {
  hub?: GrowthHubId;
  tbMode?: TimeBlockingModeId;
  section?: string;
  libraryTab?: 'books' | 'videos' | 'clx' | 'voice';
}

export interface GrowthHubOwnerSpec {
  hub: GrowthHubId;
  label: string;
  owner: Exclude<PrimaryDestinationId, 'today'>;
  ownerLabel: string;
  sectionHint: string;
}

export const GROWTH_HUB_OWNERS: Readonly<Record<GrowthHubId, GrowthHubOwnerSpec>> = {
  systems: { hub: 'systems', label: 'Life Systems', owner: 'plan', ownerLabel: 'Plan', sectionHint: 'Systems & routines' },
  roadmap: { hub: 'roadmap', label: 'Roadmap', owner: 'plan', ownerLabel: 'Plan', sectionHint: 'Goals & roadmaps' },
  studio: { hub: 'studio', label: 'Transformation', owner: 'plan', ownerLabel: 'Plan', sectionHint: 'Transformation cycles' },
  lab: { hub: 'lab', label: 'Progression Lab', owner: 'plan', ownerLabel: 'Plan', sectionHint: 'Targets & reviews' },
  domains: { hub: 'domains', label: 'Domains (16)', owner: 'learn', ownerLabel: 'Learn', sectionHint: 'Whole-life curriculum' },
  library: { hub: 'library', label: 'Library', owner: 'learn', ownerLabel: 'Learn', sectionHint: 'Books, courses & .clx' },
  exploration: { hub: 'exploration', label: 'Explorations', owner: 'learn', ownerLabel: 'Learn', sectionHint: 'Micro-pilots & questions' },
  recall: { hub: 'recall', label: 'Feynman Recall', owner: 'learn', ownerLabel: 'Learn', sectionHint: 'Practice & active recall' },
  things_learned: { hub: 'things_learned', label: 'Things I Learned', owner: 'vault', ownerLabel: 'Vault', sectionHint: 'Knowledge archive' },
  mindmap: { hub: 'mindmap', label: 'Mind Map', owner: 'vault', ownerLabel: 'Vault', sectionHint: 'Knowledge structure' },
  body: { hub: 'body', label: 'Calisthenics', owner: 'you', ownerLabel: 'You', sectionHint: 'Body & movement' },
  virtues: { hub: 'virtues', label: 'Franklin Virtues', owner: 'you', ownerLabel: 'You', sectionHint: 'Character & virtues' },
  compounding: { hub: 'compounding', label: 'Compounding', owner: 'you', ownerLabel: 'You', sectionHint: 'Insights & trends' },
};

export function resolveGrowthHubOwner(hub: GrowthHubId): GrowthHubOwnerSpec {
  return GROWTH_HUB_OWNERS[hub] ?? GROWTH_HUB_OWNERS.systems;
}

/**
 * Maps any incoming route (including legacy Web routes like `growth`, `insights`, `reflect`)
 * onto the canonical 5-destination Web information architecture (Today · Plan · Learn · Vault · You)
 * while preserving child routes (`timeblocking`, `money`, `settings`, `reminders`, `urge`, `ai_hub`, `plugins`).
 */
export function resolveNavigationTarget(
  current: NavigationSnapshot,
  requestedRoute: SanctuaryRouteId,
  options: NavigationIntentOptions = {}
): NavigationSnapshot {
  const next: NavigationSnapshot = { ...current };
  if (options.tbMode && VALID_TB_MODES.has(options.tbMode)) {
    next.tbMode = options.tbMode;
  }
  if (options.libraryTab && VALID_LIB_TABS.has(options.libraryTab)) {
    next.libraryTab = options.libraryTab;
  }

  // Legacy route: `reflect` -> Vault (Journal & Reflections)
  if (requestedRoute === 'reflect') {
    next.route = 'vault';
    next.vaultSection = 'journal';
    return next;
  }

  // Legacy route: `insights` -> You (Insights & Analytics)
  if (requestedRoute === 'insights') {
    next.route = 'you';
    next.youSection = 'insights';
    return next;
  }

  // Legacy route: `growth` -> split cleanly by hub across Plan / Learn / Vault / You
  if (requestedRoute === 'growth') {
    const hub = options.hub ?? current.growthHub;
    next.growthHub = hub;
    switch (hub) {
      case 'systems':
        next.route = 'plan';
        next.planSection = 'systems';
        return next;
      case 'roadmap':
      case 'studio':
        next.route = 'plan';
        next.planSection = 'roadmap';
        return next;
      case 'lab':
        next.route = 'plan';
        next.planSection = 'targets';
        return next;
      case 'domains':
        next.route = 'learn';
        next.learnSection = 'domains';
        return next;
      case 'library':
        if (options.libraryTab === 'clx' || options.libraryTab === 'voice' || options.libraryTab === 'videos') {
          next.route = 'learn';
          next.learnSection = 'courses';
        } else {
          next.route = 'learn';
          next.learnSection = 'resources';
          next.learnResourceMode = 'books';
        }
        return next;
      case 'exploration':
        next.route = 'learn';
        next.learnSection = 'resources';
        next.learnResourceMode = 'explorations';
        return next;
      case 'things_learned':
        next.route = 'vault';
        next.vaultSection = 'knowledge';
        return next;
      case 'recall':
        next.route = 'learn';
        next.learnSection = 'resources';
        next.learnResourceMode = 'recall';
        return next;
      case 'mindmap':
        next.route = 'vault';
        next.vaultSection = 'mindmap';
        return next;
      case 'body':
        next.route = 'you';
        next.youSection = 'body';
        next.youBodyMode = 'body';
        return next;
      case 'virtues':
        next.route = 'you';
        next.youSection = 'body';
        next.youBodyMode = 'virtues';
        return next;
      case 'compounding':
        next.route = 'you';
        next.youSection = 'insights';
        return next;
    }
  }

  next.route = requestedRoute;
  if (options.hub) {
    next.growthHub = options.hub;
  }

  if (requestedRoute === 'plan') {
    if (options.section && VALID_PLAN_SECTIONS.has(options.section as PlanSectionId)) {
      next.planSection = options.section as PlanSectionId;
    } else if (options.hub === 'systems') {
      next.planSection = 'systems';
    } else if (options.hub === 'roadmap' || options.hub === 'studio') {
      next.planSection = 'roadmap';
    } else if (options.hub === 'lab') {
      next.planSection = 'targets';
    }
  } else if (requestedRoute === 'learn') {
    if (options.section && VALID_LEARN_SECTIONS.has(options.section as LearnSectionId)) {
      next.learnSection = options.section as LearnSectionId;
    } else if (options.hub === 'domains') {
      next.learnSection = 'domains';
    } else if (options.hub === 'library') {
      next.learnSection = options.libraryTab === 'books' ? 'resources' : 'courses';
    } else if (options.hub === 'exploration' || options.hub === 'recall') {
      next.learnSection = 'resources';
    }
    if (options.hub === 'library' && options.libraryTab === 'books') {
      next.learnResourceMode = 'books';
    } else if (options.hub === 'exploration') {
      next.learnResourceMode = 'explorations';
    } else if (options.hub === 'recall') {
      next.learnResourceMode = 'recall';
    }
  } else if (requestedRoute === 'vault') {
    if (options.section && VALID_VAULT_SECTIONS.has(options.section as VaultSectionId)) {
      next.vaultSection = options.section as VaultSectionId;
    } else if (options.hub === 'things_learned') {
      next.vaultSection = 'knowledge';
    } else if (options.hub === 'recall') {
      next.vaultSection = 'records';
    } else if (options.hub === 'mindmap') {
      next.vaultSection = 'mindmap';
    } else if (options.hub === 'library') {
      next.vaultSection = 'resources';
    }
  } else if (requestedRoute === 'you') {
    if (options.section && VALID_YOU_SECTIONS.has(options.section as YouSectionId)) {
      next.youSection = options.section as YouSectionId;
    } else if (options.hub === 'body' || options.hub === 'virtues') {
      next.youSection = 'body';
    } else if (options.hub === 'compounding') {
      next.youSection = 'insights';
    }
    if (options.hub === 'body') {
      next.youBodyMode = 'body';
    } else if (options.hub === 'virtues') {
      next.youBodyMode = 'virtues';
    }
  }

  return next;
}

export function resolveDestinationMeta(snapshot: NavigationSnapshot): {
  title: string;
  subtitle: string;
  navGroup: PrimaryDestinationId;
  isChildRoute: boolean;
} {
  switch (snapshot.route) {
    case 'today':
      return {
        title: 'Cairn',
        subtitle: 'Small stones, steady days.',
        navGroup: 'today',
        isChildRoute: false,
      };
    case 'plan':
      return {
        title: 'Plan',
        subtitle: 'Goals, horizons, life systems & time blocks',
        navGroup: 'plan',
        isChildRoute: false,
      };
    case 'timeblocking':
      return {
        title: 'Time Blocking',
        subtitle: 'Sky Calendar, inbox & focus blocks',
        navGroup: 'plan',
        isChildRoute: true,
      };
    case 'learn':
      return {
        title: 'Learn',
        subtitle: 'Domains, courses, .clx packs, finance & recall',
        navGroup: 'learn',
        isChildRoute: false,
      };
    case 'vault':
      return {
        title: 'Vault',
        subtitle: 'Journal, notes, resources, records & mind map',
        navGroup: 'vault',
        isChildRoute: false,
      };
    case 'you':
      return {
        title: 'You',
        subtitle: 'Profile, domains, insights, money, body & settings',
        navGroup: 'you',
        isChildRoute: false,
      };
    case 'money':
      return {
        title: 'Money & Ventures',
        subtitle: 'Cash flow, curriculum, programmes & ventures',
        navGroup: 'you',
        isChildRoute: true,
      };
    case 'urge':
      return {
        title: 'Urge Surfing',
        subtitle: 'Wave timer & anti-goal boundaries',
        navGroup: 'today',
        isChildRoute: true,
      };
    case 'ai_hub':
      return {
        title: 'AI Hub & Harness',
        subtitle: 'Safe gateway, drafts & local tools',
        navGroup: 'you',
        isChildRoute: true,
      };
    case 'reminders':
      return {
        title: 'Alarms & Reminders',
        subtitle: 'Browser schedule preview & quiet hours',
        navGroup: 'you',
        isChildRoute: true,
      };
    case 'settings':
      return {
        title: 'Settings',
        subtitle: 'Themes, pace limits & local backups',
        navGroup: 'you',
        isChildRoute: true,
      };
    case 'plugins':
    case 'plugin_editor':
    case 'plugin_detail':
      return {
        title: 'Plugins & Add-ons',
        subtitle: 'Offline declarative bundles & .cxext studio',
        navGroup: 'you',
        isChildRoute: true,
      };
    case 'growth':
    case 'insights':
    case 'reflect': {
      const normalized = resolveNavigationTarget(snapshot, snapshot.route, { hub: snapshot.growthHub });
      return resolveDestinationMeta(normalized);
    }
  }
}

export function areSnapshotsEqual(a: NavigationSnapshot, b: NavigationSnapshot): boolean {
  return (
    a.route === b.route &&
    a.planSection === b.planSection &&
    a.learnSection === b.learnSection &&
    a.vaultSection === b.vaultSection &&
    a.youSection === b.youSection &&
    a.growthHub === b.growthHub &&
    a.tbMode === b.tbMode &&
    a.libraryTab === b.libraryTab &&
    a.learnResourceMode === b.learnResourceMode &&
    a.youBodyMode === b.youBodyMode
  );
}

export function resolveBackFallback(snapshot: NavigationSnapshot): NavigationSnapshot {
  const meta = resolveDestinationMeta(snapshot);
  if (meta.isChildRoute) {
    return {
      ...snapshot,
      route: meta.navGroup,
    };
  }
  return {
    ...snapshot,
    route: 'today',
  };
}

export function serializeLocationHash(snapshot: NavigationSnapshot): string {
  const params = new URLSearchParams();
  switch (snapshot.route) {
    case 'today':
      return '#/today';
    case 'plan':
      if (snapshot.planSection !== 'overview') params.set('section', snapshot.planSection);
      if (snapshot.growthHub === 'studio') params.set('hub', 'studio');
      break;
    case 'timeblocking':
      if (snapshot.tbMode !== 'today') params.set('mode', snapshot.tbMode);
      break;
    case 'learn':
      if (snapshot.learnSection !== 'continue') params.set('section', snapshot.learnSection);
      if (snapshot.learnSection === 'courses' && snapshot.libraryTab !== 'books') {
        params.set('libTab', snapshot.libraryTab);
      }
      if (snapshot.learnSection === 'resources' && snapshot.learnResourceMode !== 'books') {
        params.set('resMode', snapshot.learnResourceMode);
      }
      break;
    case 'vault':
      if (snapshot.vaultSection !== 'journal') params.set('section', snapshot.vaultSection);
      break;
    case 'you':
      if (snapshot.youSection !== 'overview') params.set('section', snapshot.youSection);
      if (snapshot.youSection === 'body' && snapshot.youBodyMode !== 'body') {
        params.set('bodyMode', snapshot.youBodyMode);
      }
      break;
    default:
      break;
  }
  const qs = params.toString();
  return `#/${snapshot.route}${qs ? `?${qs}` : ''}`;
}

export function parseLocationHash(hash: string): NavigationSnapshot {
  const base: NavigationSnapshot = { ...DEFAULT_NAVIGATION_SNAPSHOT };
  const trimmed = (hash ?? '').trim();
  if (!trimmed || trimmed === '#' || trimmed === '#/') {
    return base;
  }

  const withoutHash = trimmed.startsWith('#') ? trimmed.slice(1) : trimmed;
  const clean = withoutHash.startsWith('/') ? withoutHash.slice(1) : withoutHash;
  const [rawRoutePart, rawQuery = ''] = clean.split('?');
  const candidateRoute = rawRoutePart.toLowerCase() as SanctuaryRouteId;

  if (!VALID_ROUTES.has(candidateRoute)) {
    return base;
  }

  const params = new URLSearchParams(rawQuery);
  const hubParam = params.get('hub') as GrowthHubId | null;
  const sectionParam = params.get('section') ?? undefined;
  const modeParam = params.get('mode') as TimeBlockingModeId | null;
  const libTabParam = params.get('libTab') as 'books' | 'videos' | 'clx' | 'voice' | null;
  const resModeParam = params.get('resMode');
  const bodyModeParam = params.get('bodyMode');

  const resolved = resolveNavigationTarget(base, candidateRoute, {
    hub: hubParam ?? undefined,
    section: sectionParam,
    tbMode: modeParam ?? undefined,
    libraryTab: libTabParam ?? undefined,
  });

  if (resModeParam === 'books' || resModeParam === 'explorations' || resModeParam === 'recall') {
    resolved.learnResourceMode = resModeParam;
  }
  if (bodyModeParam === 'body' || bodyModeParam === 'virtues') {
    resolved.youBodyMode = bodyModeParam;
  }
  if (hubParam === 'studio') {
    resolved.growthHub = 'studio';
  }

  return resolved;
}
