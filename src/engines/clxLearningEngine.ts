import type {
  ClxImportDiff,
  ClxLearningUnit,
  ClxLibraryState,
  ClxPackage,
  ClxPackageProgress,
  ClxTimestampNote,
} from '../types';
import { nextMonotonicId } from './actionValidationEngine';

const MAX_CLX_BYTES = 2 * 1024 * 1024;
const DANGEROUS_KEYS = new Set(['__proto__', 'constructor', 'prototype']);
const SEMVER_RE = /^\d+\.\d+\.\d+(?:-[0-9A-Za-z.-]+)?$/;
const SAFE_ID_RE = /^[a-zA-Z0-9._-]{2,80}$/;

function isPlainRecord(v: unknown): v is Record<string, unknown> {
  return typeof v === 'object' && v !== null && !Array.isArray(v);
}

function stripDangerous(input: unknown, depth = 0): unknown {
  if (depth > 16 || input === null || typeof input !== 'object') return input;
  if (Array.isArray(input)) return input.map((i) => stripDangerous(i, depth + 1));
  const out: Record<string, unknown> = Object.create(null);
  for (const [k, v] of Object.entries(input as Record<string, unknown>)) {
    if (DANGEROUS_KEYS.has(k)) continue;
    out[k] = stripDangerous(v, depth + 1);
  }
  return Object.assign({}, out);
}

export function isSafeLocalRef(ref: string): boolean {
  const trimmed = ref.trim();
  if (!trimmed || trimmed.length > 240) return false;
  if (trimmed.includes('..') || trimmed.startsWith('/') || trimmed.includes('\\')) return false;
  if (/^[a-zA-Z]+:/.test(trimmed)) return false;
  return /^[a-zA-Z0-9._/-]+$/.test(trimmed);
}

export function isSafeHttpsUrl(raw: string): boolean {
  try {
    const u = new URL(raw.trim());
    return u.protocol === 'https:' && Boolean(u.hostname);
  } catch {
    return false;
  }
}

export function formatTimestampMmSs(seconds: number): string {
  const clamped = Math.max(0, Math.floor(Number.isFinite(seconds) ? seconds : 0));
  const mm = Math.floor(clamped / 60);
  const ss = clamped % 60;
  return `${String(mm).padStart(2, '0')}:${String(ss).padStart(2, '0')}`;
}

export function parseTimestampToSeconds(input: string): number {
  const trimmed = input.trim();
  if (/^\d+$/.test(trimmed)) return Math.min(86_400, Math.max(0, Number(trimmed)));
  const parts = trimmed.split(':').map((p) => p.trim());
  if (parts.length === 2 && parts.every((p) => /^\d+$/.test(p))) {
    return Math.min(86_400, Number(parts[0]) * 60 + Number(parts[1]));
  }
  if (parts.length === 3 && parts.every((p) => /^\d+$/.test(p))) {
    return Math.min(86_400, Number(parts[0]) * 3600 + Number(parts[1]) * 60 + Number(parts[2]));
  }
  return 0;
}

export const STARTER_CLX_PACKAGES: ClxPackage[] = [
  {
    manifest: {
      packageId: 'clx.boundaries.defense',
      schemaVersion: 1,
      contentVersion: '1.0.0',
      title: 'Ethical Boundaries & Manipulation Defense',
      subtitle: 'Recognize pressure tactics, hold calm boundaries, and verify intent.',
      domainTags: ['psychology', 'communication', 'boundaries'],
      license: 'CC-BY-4.0',
      attribution: 'Cairn Starter Pack (Non-Clinical)',
      difficultyRange: 'Beginner → Intermediate',
      prerequisites: [],
      offlineCapabilities: 'HYBRID_ONLINE_VIDEO',
      nonAdvisoryNote:
        'Educational communication framework only — not clinical therapy, legal counsel, or psychological diagnosis.',
    },
    modules: [
      {
        id: 'mod_bound_1',
        title: 'Spotting Pressure & Guilt Hooks',
        description: 'Pause before reacting when urgency or guilt enters a request.',
        units: [
          {
            id: 'unit_bound_101',
            title: 'The Delay-and-Name Technique',
            summaryMarkdown:
              'High-pressure requests collapse your thinking window. Name the deadline neutrally ("I need until tomorrow at 10:00 to confirm") instead of defending your entire calendar.',
            keyTakeaways: [
              'Artificial urgency is a signal to slow down, not speed up.',
              'Short, boring refusals give less surface area for counter-pressure.',
              'Repeat the boundary calmly (broken record) instead of over-explaining.',
            ],
            durationMinutes: 10,
            mediaSlots: [
              {
                id: 'media_bound_1',
                label: 'Assertive Boundary Roleplay Reference (External Video)',
                kind: 'external_video',
                externalUrl: 'https://www.youtube.com/results?search_query=assertive+boundary+communication+skills',
                durationSec: 480,
                requiresInternet: true,
              },
            ],
            exercise: {
              id: 'ex_bound_101',
              kind: 'SCENARIO_DECISION',
              prompt:
                'A colleague says "If you really cared about the team, you would redo my slide deck tonight." Which response protects the boundary cleanly?',
              options: [
                'Stay up late once to prove commitment.',
                'Write a 4-paragraph excuse explaining your evening.',
                '"I cannot take that on tonight. I can review the outline for 15 minutes tomorrow at 09:30."',
                'Ignore all messages until next week.',
              ],
              correctIndex: 2,
              explanation:
                'A calm refusal paired with a bounded alternative resists guilt-framing without escalating conflict.',
              rubricLevels: ['Reactive / yielded', 'Defended / over-explained', 'Calm boundary', 'Boundary + clear alternative'],
            },
            recommendedPrerequisites: [],
          },
          {
            id: 'unit_bound_102',
            title: 'Separating Intent From Impact',
            summaryMarkdown:
              'Watch recurring patterns rather than one-off apologies. Document agreements in plain language so scope creep cannot rewrite expectations.',
            keyTakeaways: [
              'Track behavior across 3+ cycles before drawing conclusions.',
              'Summarize verbal commitments in a two-line written recap.',
            ],
            durationMinutes: 12,
            mediaSlots: [
              {
                id: 'media_bound_2',
                label: 'Offline Boundary Checklist Card',
                kind: 'local_image',
                localRef: 'packs/boundaries/written_recap_card.svg',
                requiresInternet: false,
              },
            ],
            exercise: {
              id: 'ex_bound_102',
              kind: 'FEYNMAN_EXPLAIN',
              prompt: 'In two sentences, explain why written recaps reduce miscommunication and gaslighting risk.',
              explanation: 'Shared written records turn memory debates into objective reference points.',
              rubricLevels: ['Vague', 'Partial', 'Clear', 'Actionable + example'],
            },
            recommendedPrerequisites: ['unit_bound_101'],
          },
        ],
      },
    ],
  },
  {
    manifest: {
      packageId: 'clx.rust.ownership',
      schemaVersion: 1,
      contentVersion: '1.0.0',
      title: 'Rust Ownership & Lifetimes',
      subtitle: 'Zero-cost memory safety through move semantics, borrowing, and scopes.',
      domainTags: ['computer-science', 'programming', 'rust'],
      license: 'CC-BY-4.0',
      attribution: 'Cairn Starter Pack',
      difficultyRange: 'Intermediate',
      prerequisites: ['Basic programming variables & functions'],
      offlineCapabilities: 'FULL_OFFLINE',
    },
    modules: [
      {
        id: 'mod_rust_1',
        title: 'Ownership & Borrowing Rules',
        description: 'Build an accurate mental model before fighting the borrow checker.',
        units: [
          {
            id: 'unit_rust_101',
            title: 'Moves vs. Immutable Borrows',
            summaryMarkdown:
              'Every heap value in Rust has one owner at a time. Passing a `String` by value moves ownership; passing `&str` or `&String` lends read-only access without transferring drop responsibility.',
            keyTakeaways: [
              'One owner per value prevents double-free bugs at compile time.',
              'Multiple `&T` immutable references OR one `&mut T` exclusive reference.',
              'Prefer `&str` in function signatures when ownership is not needed.',
            ],
            durationMinutes: 15,
            mediaSlots: [],
            exercise: {
              id: 'ex_rust_101',
              kind: 'SCENARIO_DECISION',
              prompt:
                'You only need to print the length of a `String` inside a helper function and then keep using the `String` in `main()`. Which parameter type should the helper accept?',
              options: ['s: String', 's: &str', 's: &mut String', 's: Box<String>'],
              correctIndex: 1,
              explanation:
                'Borrowing as `&str` avoids moving ownership or cloning heap memory while remaining flexible for slices and literals.',
              rubricLevels: ['Guess', 'Knows move', 'Explains borrow', 'Explains deref coercion (&String -> &str)'],
            },
            recommendedPrerequisites: [],
          },
          {
            id: 'unit_rust_102',
            title: 'Lifetime Annotations as Constraints',
            summaryMarkdown:
              'Lifetimes (`\'a`) do not extend how long data lives; they describe the relationship between input and output reference scopes so dangling pointers are impossible.',
            keyTakeaways: [
              'Lifetimes prove output references never outlive their inputs.',
              'Elision rules handle most common single-input function signatures.',
            ],
            durationMinutes: 18,
            mediaSlots: [],
            exercise: {
              id: 'ex_rust_102',
              kind: 'TIMED_DRILL',
              prompt: 'Explain aloud in 60 seconds why `fn longest<\'a>(x: &\'a str, y: &\'a str) -> &\'a str` cannot return a local `String` created inside `longest`.',
              recommendedMinutes: 2,
              explanation:
                'A local `String` is dropped when the function returns, so returning a reference to it would dangle regardless of lifetime annotations.',
              rubricLevels: ['Confused', 'Partial', 'Accurate', 'Teaches clearly'],
            },
            recommendedPrerequisites: ['unit_rust_101'],
          },
        ],
      },
    ],
  },
  {
    manifest: {
      packageId: 'clx.photo.lighting',
      schemaVersion: 1,
      contentVersion: '1.0.0',
      title: 'Natural Portrait Lighting & Composition',
      subtitle: 'Read window light, shape contrast, and frame subjects cleanly.',
      domainTags: ['photography', 'visual-craft', 'composition'],
      license: 'CC-BY-4.0',
      attribution: 'Cairn Starter Pack',
      difficultyRange: 'Beginner',
      prerequisites: ['Any camera or smartphone'],
      offlineCapabilities: 'HYBRID_ONLINE_VIDEO',
    },
    modules: [
      {
        id: 'mod_photo_1',
        title: 'Window Light & Shadow Falloff',
        description: 'Turn everyday daylight into intentional portrait lighting.',
        units: [
          {
            id: 'unit_photo_101',
            title: '45° Side Light & Inverse-Square Softness',
            summaryMarkdown:
              'Relative light size controls softness. Move the subject closer to a shaded window to make the light source larger relative to their face and create gentle shadow wrap.',
            keyTakeaways: [
              'A large window close to the subject produces softer highlights than a distant window.',
              'Place the subject roughly 45° off-axis for dimensionality and catchlights.',
              'Turn off overhead mixed-temperature ceiling bulbs to keep skin tones neutral.',
            ],
            durationMinutes: 12,
            mediaSlots: [
              {
                id: 'media_photo_1',
                label: 'Window Portrait Lighting Walkthrough (External Video)',
                kind: 'external_video',
                externalUrl: 'https://www.youtube.com/results?search_query=natural+window+light+portrait+photography',
                durationSec: 600,
                requiresInternet: true,
              },
            ],
            exercise: {
              id: 'ex_photo_101',
              kind: 'REAL_WORLD_CHALLENGE',
              prompt: 'Take 3 portraits near a single window: facing straight, 45° side-lit, and 90° split-lit. Compare catchlights and nose shadow.',
              explanation: 'Comparing three angles side-by-side trains your eye faster than memorizing lighting names.',
              rubricLevels: ['Skipped', '1 angle shot', '3 angles compared', '3 angles + mixed light turned off'],
            },
            recommendedPrerequisites: [],
          },
        ],
      },
    ],
  },
];

export function createDefaultClxLibraryState(nowMs = Date.now()): ClxLibraryState {
  const packages: Record<string, ClxPackage> = {};
  const progressByPackage: Record<string, ClxPackageProgress> = {};
  for (const pkg of STARTER_CLX_PACKAGES) {
    packages[pkg.manifest.packageId] = pkg;
    progressByPackage[pkg.manifest.packageId] = {
      completedUnitIds: [],
      exerciseResults: {},
      bookmarks: [],
      timestampNotes: [],
      prereqOverrides: [],
      lastUnitId: pkg.modules[0]?.units[0]?.id,
      updatedAtMs: nowMs,
    };
  }
  return {
    activePackageId: STARTER_CLX_PACKAGES[0].manifest.packageId,
    packages,
    progressByPackage,
    updatedAtMs: nowMs,
  };
}

export function listPackageUnits(pkg: ClxPackage): ClxLearningUnit[] {
  return pkg.modules.flatMap((m) => m.units);
}

export function getEmptyPackageProgress(nowMs = Date.now()): ClxPackageProgress {
  return {
    completedUnitIds: [],
    exerciseResults: {},
    bookmarks: [],
    timestampNotes: [],
    prereqOverrides: [],
    updatedAtMs: nowMs,
  };
}

export function validateClxPackageJson(
  rawJson: string
): { ok: true; pkg: ClxPackage } | { ok: false; error: string } {
  if (typeof rawJson !== 'string' || !rawJson.trim()) {
    return { ok: false, error: 'Package JSON is empty.' };
  }
  if (rawJson.length > MAX_CLX_BYTES) {
    return { ok: false, error: 'Package exceeds 2 MB safe import limit.' };
  }
  let parsed: unknown;
  try {
    parsed = JSON.parse(rawJson);
  } catch {
    return { ok: false, error: 'Malformed JSON syntax.' };
  }
  if (!isPlainRecord(parsed)) {
    return { ok: false, error: 'Package root must be a JSON object.' };
  }
  const clean = stripDangerous(parsed) as Record<string, unknown>;
  if (!isPlainRecord(clean.manifest) || !Array.isArray(clean.modules)) {
    return { ok: false, error: 'Missing required manifest object or modules array.' };
  }

  const m = clean.manifest;
  const packageId = typeof m.packageId === 'string' ? m.packageId.trim() : '';
  const contentVersion = typeof m.contentVersion === 'string' ? m.contentVersion.trim() : '';
  const title = typeof m.title === 'string' ? m.title.trim() : '';
  if (!SAFE_ID_RE.test(packageId)) {
    return { ok: false, error: 'manifest.packageId must be 2-80 safe alphanumeric/._- characters.' };
  }
  if (!SEMVER_RE.test(contentVersion)) {
    return { ok: false, error: 'manifest.contentVersion must be valid SemVer (e.g. 1.0.0).' };
  }
  if (!title) {
    return { ok: false, error: 'manifest.title is required.' };
  }

  const modules: ClxPackage['modules'] = [];
  const seenUnitIds = new Set<string>();
  for (const rawMod of clean.modules) {
    if (!isPlainRecord(rawMod) || !Array.isArray(rawMod.units)) continue;
    const modId = typeof rawMod.id === 'string' && SAFE_ID_RE.test(rawMod.id.trim()) ? rawMod.id.trim() : '';
    const modTitle = typeof rawMod.title === 'string' ? rawMod.title.trim().slice(0, 140) : '';
    if (!modId || !modTitle) {
      return { ok: false, error: 'Every module requires a safe id and non-empty title.' };
    }
    const units: ClxLearningUnit[] = [];
    for (const rawUnit of rawMod.units) {
      if (!isPlainRecord(rawUnit)) continue;
      const unitId = typeof rawUnit.id === 'string' && SAFE_ID_RE.test(rawUnit.id.trim()) ? rawUnit.id.trim() : '';
      const unitTitle = typeof rawUnit.title === 'string' ? rawUnit.title.trim().slice(0, 160) : '';
      if (!unitId || !unitTitle) {
        return { ok: false, error: 'Every unit requires a safe id and title.' };
      }
      if (seenUnitIds.has(unitId)) {
        return { ok: false, error: `Duplicate unit id detected: ${unitId}` };
      }
      seenUnitIds.add(unitId);

      const mediaSlots: ClxLearningUnit['mediaSlots'] = [];
      if (Array.isArray(rawUnit.mediaSlots)) {
        for (const rawSlot of rawUnit.mediaSlots) {
          if (!isPlainRecord(rawSlot)) continue;
          const kind =
            rawSlot.kind === 'external_video' || rawSlot.kind === 'local_image' || rawSlot.kind === 'local_audio'
              ? rawSlot.kind
              : 'external_video';
          if (typeof rawSlot.externalUrl === 'string' && rawSlot.externalUrl.trim()) {
            if (!isSafeHttpsUrl(rawSlot.externalUrl)) {
              return { ok: false, error: `Unsafe external URL rejected in unit ${unitId}. Only https:// URLs are allowed.` };
            }
          }
          if (typeof rawSlot.localRef === 'string' && rawSlot.localRef.trim()) {
            if (!isSafeLocalRef(rawSlot.localRef)) {
              return { ok: false, error: `Unsafe local media path rejected in unit ${unitId}. Path traversal is blocked.` };
            }
          }
          mediaSlots.push({
            id: typeof rawSlot.id === 'string' && rawSlot.id.trim() ? rawSlot.id.trim().slice(0, 60) : nextMonotonicId('clx_m'),
            label: typeof rawSlot.label === 'string' ? rawSlot.label.trim().slice(0, 140) : 'Reference media',
            kind,
            externalUrl: typeof rawSlot.externalUrl === 'string' ? rawSlot.externalUrl.trim().slice(0, 500) : undefined,
            localRef: typeof rawSlot.localRef === 'string' ? rawSlot.localRef.trim().slice(0, 240) : undefined,
            durationSec: typeof rawSlot.durationSec === 'number' && Number.isFinite(rawSlot.durationSec) ? Math.max(0, Math.round(rawSlot.durationSec)) : undefined,
            requiresInternet: kind === 'external_video' ? true : Boolean(rawSlot.requiresInternet),
          });
        }
      }

      const rawEx = isPlainRecord(rawUnit.exercise) ? rawUnit.exercise : {};
      const exKind =
        rawEx.kind === 'RECALL_CARD' ||
        rawEx.kind === 'FEYNMAN_EXPLAIN' ||
        rawEx.kind === 'SCENARIO_DECISION' ||
        rawEx.kind === 'TIMED_DRILL' ||
        rawEx.kind === 'REAL_WORLD_CHALLENGE'
          ? rawEx.kind
          : 'RECALL_CARD';

      units.push({
        id: unitId,
        title: unitTitle,
        summaryMarkdown: typeof rawUnit.summaryMarkdown === 'string' ? rawUnit.summaryMarkdown.slice(0, 8000) : '',
        keyTakeaways: Array.isArray(rawUnit.keyTakeaways)
          ? rawUnit.keyTakeaways.filter((t): t is string => typeof t === 'string').slice(0, 12).map((t) => t.slice(0, 280))
          : [],
        durationMinutes:
          typeof rawUnit.durationMinutes === 'number' && Number.isFinite(rawUnit.durationMinutes)
            ? Math.max(1, Math.min(240, Math.round(rawUnit.durationMinutes)))
            : 10,
        mediaSlots,
        exercise: {
          id: typeof rawEx.id === 'string' && SAFE_ID_RE.test(rawEx.id.trim()) ? rawEx.id.trim() : `ex_${unitId}`,
          kind: exKind,
          prompt: typeof rawEx.prompt === 'string' ? rawEx.prompt.slice(0, 800) : `Explain the core idea of ${unitTitle}.`,
          options: Array.isArray(rawEx.options)
            ? rawEx.options.filter((o): o is string => typeof o === 'string').slice(0, 6).map((o) => o.slice(0, 260))
            : undefined,
          correctIndex:
            typeof rawEx.correctIndex === 'number' && Number.isInteger(rawEx.correctIndex) && rawEx.correctIndex >= 0
              ? rawEx.correctIndex
              : undefined,
          explanation: typeof rawEx.explanation === 'string' ? rawEx.explanation.slice(0, 800) : 'Verify with your own concrete example.',
          recommendedMinutes:
            typeof rawEx.recommendedMinutes === 'number' && Number.isFinite(rawEx.recommendedMinutes)
              ? Math.max(1, Math.min(120, Math.round(rawEx.recommendedMinutes)))
              : undefined,
          rubricLevels: Array.isArray(rawEx.rubricLevels)
            ? rawEx.rubricLevels.filter((r): r is string => typeof r === 'string').slice(0, 5)
            : ['Emerging', 'Practicing', 'Proficient', 'Teachable'],
        },
        recommendedPrerequisites: Array.isArray(rawUnit.recommendedPrerequisites)
          ? rawUnit.recommendedPrerequisites.filter((p): p is string => typeof p === 'string' && SAFE_ID_RE.test(p))
          : [],
      });
    }
    modules.push({
      id: modId,
      title: modTitle,
      description: typeof rawMod.description === 'string' ? rawMod.description.slice(0, 500) : '',
      units,
    });
  }

  if (modules.length === 0 || seenUnitIds.size === 0) {
    return { ok: false, error: 'Package must contain at least one module with one learning unit.' };
  }

  const pkg: ClxPackage = {
    manifest: {
      packageId,
      schemaVersion: 1,
      contentVersion,
      title: title.slice(0, 140),
      subtitle: typeof m.subtitle === 'string' ? m.subtitle.slice(0, 280) : '',
      domainTags: Array.isArray(m.domainTags)
        ? m.domainTags.filter((t): t is string => typeof t === 'string').slice(0, 8).map((t) => t.slice(0, 40))
        : [],
      license: typeof m.license === 'string' ? m.license.slice(0, 60) : 'Custom',
      attribution: typeof m.attribution === 'string' ? m.attribution.slice(0, 120) : 'Imported pack',
      difficultyRange: typeof m.difficultyRange === 'string' ? m.difficultyRange.slice(0, 60) : 'All levels',
      prerequisites: Array.isArray(m.prerequisites)
        ? m.prerequisites.filter((p): p is string => typeof p === 'string').slice(0, 8)
        : [],
      offlineCapabilities:
        m.offlineCapabilities === 'FULL_OFFLINE' ? 'FULL_OFFLINE' : 'HYBRID_ONLINE_VIDEO',
      nonAdvisoryNote:
        typeof m.nonAdvisoryNote === 'string' ? m.nonAdvisoryNote.slice(0, 320) : undefined,
    },
    modules,
  };

  return { ok: true, pkg };
}

export function computeClxImportDiff(
  existingPkg: ClxPackage | undefined,
  existingProgress: ClxPackageProgress | undefined,
  incoming: ClxPackage
): ClxImportDiff {
  const existingUnits = new Map<string, ClxLearningUnit>();
  if (existingPkg) {
    for (const u of listPackageUnits(existingPkg)) {
      existingUnits.set(u.id, u);
    }
  }
  const addedUnitIds: string[] = [];
  const updatedUnitIds: string[] = [];
  const unchangedUnitIds: string[] = [];

  for (const unit of listPackageUnits(incoming)) {
    const prev = existingUnits.get(unit.id);
    if (!prev) {
      addedUnitIds.push(unit.id);
    } else if (JSON.stringify(prev) !== JSON.stringify(unit)) {
      updatedUnitIds.push(unit.id);
    } else {
      unchangedUnitIds.push(unit.id);
    }
  }

  return {
    packageId: incoming.manifest.packageId,
    previousVersion: existingPkg?.manifest.contentVersion ?? null,
    incomingVersion: incoming.manifest.contentVersion,
    addedUnitIds,
    updatedUnitIds,
    unchangedUnitIds,
    preservedProgressCount: existingProgress?.completedUnitIds.length ?? 0,
    preservedNotesCount: existingProgress?.timestampNotes.length ?? 0,
  };
}

export function applyNonDestructiveClxImport(
  library: ClxLibraryState,
  incoming: ClxPackage,
  nowMs = Date.now()
): { nextLibrary: ClxLibraryState; diff: ClxImportDiff } {
  const existingPkg = library.packages[incoming.manifest.packageId];
  const existingProgress =
    library.progressByPackage[incoming.manifest.packageId] ?? getEmptyPackageProgress(nowMs);
  const diff = computeClxImportDiff(existingPkg, existingProgress, incoming);
  return {
    diff,
    nextLibrary: {
      activePackageId: incoming.manifest.packageId,
      packages: {
        ...library.packages,
        [incoming.manifest.packageId]: incoming,
      },
      progressByPackage: {
        ...library.progressByPackage,
        [incoming.manifest.packageId]: {
          ...existingProgress,
          lastUnitId: existingProgress.lastUnitId ?? incoming.modules[0]?.units[0]?.id,
          updatedAtMs: nowMs,
        },
      },
      updatedAtMs: nowMs,
    },
  };
}

export function exportClxPackageJson(
  pkg: ClxPackage,
  progress: ClxPackageProgress | undefined,
  mode: 'clean_author' | 'personal_archive'
): string {
  if (mode === 'clean_author') {
    return JSON.stringify(pkg, null, 2);
  }
  return JSON.stringify(
    {
      ...pkg,
      personalArchive: {
        exportedAtMs: Date.now(),
        completedUnitIds: progress?.completedUnitIds ?? [],
        bookmarks: progress?.bookmarks ?? [],
        timestampNotes: progress?.timestampNotes ?? [],
        exerciseResults: progress?.exerciseResults ?? {},
      },
    },
    null,
    2
  );
}

export function addTimestampNoteToProgress(
  progress: ClxPackageProgress,
  packageId: string,
  unitId: string,
  seconds: number,
  text: string,
  nowMs = Date.now()
): { nextProgress: ClxPackageProgress; note: ClxTimestampNote } {
  const note: ClxTimestampNote = {
    id: nextMonotonicId('clx_note'),
    packageId,
    unitId,
    seconds: Math.max(0, Math.min(86_400, Math.floor(seconds))),
    text: text.trim().slice(0, 600),
    createdAtMs: nowMs,
  };
  return {
    note,
    nextProgress: {
      ...progress,
      timestampNotes: [...progress.timestampNotes, note],
      updatedAtMs: nowMs,
    },
  };
}

export function sanitizeClxLibraryState(raw: unknown): ClxLibraryState {
  if (!isPlainRecord(raw)) return createDefaultClxLibraryState();
  const clean = stripDangerous(raw) as Record<string, unknown>;
  const base = createDefaultClxLibraryState();
  const packages: Record<string, ClxPackage> = { ...base.packages };
  if (isPlainRecord(clean.packages)) {
    for (const [pkgId, pkgVal] of Object.entries(clean.packages)) {
      if (!SAFE_ID_RE.test(pkgId) || !isPlainRecord(pkgVal)) continue;
      const validated = validateClxPackageJson(JSON.stringify(pkgVal));
      if (validated.ok) {
        packages[validated.pkg.manifest.packageId] = validated.pkg;
      }
    }
  }
  const progressByPackage: Record<string, ClxPackageProgress> = { ...base.progressByPackage };
  if (isPlainRecord(clean.progressByPackage)) {
    for (const [pkgId, rawProg] of Object.entries(clean.progressByPackage)) {
      if (!SAFE_ID_RE.test(pkgId) || !isPlainRecord(rawProg)) continue;
      const notes: ClxTimestampNote[] = Array.isArray(rawProg.timestampNotes)
        ? rawProg.timestampNotes
            .filter((n): n is Record<string, unknown> => isPlainRecord(n) && typeof n.text === 'string')
            .slice(-300)
            .map((n) => ({
              id: typeof n.id === 'string' ? n.id.slice(0, 80) : nextMonotonicId('clx_note'),
              packageId: pkgId,
              unitId: typeof n.unitId === 'string' ? n.unitId.slice(0, 80) : '',
              seconds: typeof n.seconds === 'number' && Number.isFinite(n.seconds) ? Math.max(0, Math.round(n.seconds)) : 0,
              text: String(n.text).slice(0, 600),
              promotedToRecallId: typeof n.promotedToRecallId === 'string' ? n.promotedToRecallId.slice(0, 80) : undefined,
              createdAtMs: typeof n.createdAtMs === 'number' && Number.isFinite(n.createdAtMs) ? n.createdAtMs : 0,
            }))
        : [];
      const results: ClxPackageProgress['exerciseResults'] = {};
      if (isPlainRecord(rawProg.exerciseResults)) {
        for (const [exId, exRes] of Object.entries(rawProg.exerciseResults)) {
          if (!SAFE_ID_RE.test(exId) || !isPlainRecord(exRes)) continue;
          results[exId] = {
            passed: Boolean(exRes.passed),
            chosenIndex: typeof exRes.chosenIndex === 'number' ? Math.max(0, Math.round(exRes.chosenIndex)) : undefined,
            rubricLevel: typeof exRes.rubricLevel === 'number' ? Math.max(0, Math.min(4, Math.round(exRes.rubricLevel))) : undefined,
            note: typeof exRes.note === 'string' ? exRes.note.slice(0, 600) : undefined,
            updatedAtMs: typeof exRes.updatedAtMs === 'number' && Number.isFinite(exRes.updatedAtMs) ? exRes.updatedAtMs : 0,
          };
        }
      }
      progressByPackage[pkgId] = {
        completedUnitIds: Array.isArray(rawProg.completedUnitIds)
          ? Array.from(new Set(rawProg.completedUnitIds.filter((id): id is string => typeof id === 'string' && SAFE_ID_RE.test(id))))
          : [],
        exerciseResults: results,
        bookmarks: Array.isArray(rawProg.bookmarks)
          ? Array.from(new Set(rawProg.bookmarks.filter((id): id is string => typeof id === 'string' && SAFE_ID_RE.test(id))))
          : [],
        timestampNotes: notes,
        prereqOverrides: Array.isArray(rawProg.prereqOverrides)
          ? Array.from(new Set(rawProg.prereqOverrides.filter((id): id is string => typeof id === 'string' && SAFE_ID_RE.test(id))))
          : [],
        lastUnitId: typeof rawProg.lastUnitId === 'string' && SAFE_ID_RE.test(rawProg.lastUnitId) ? rawProg.lastUnitId : undefined,
        updatedAtMs: typeof rawProg.updatedAtMs === 'number' && Number.isFinite(rawProg.updatedAtMs) ? rawProg.updatedAtMs : 0,
      };
    }
  }
  const activeId =
    typeof clean.activePackageId === 'string' && packages[clean.activePackageId]
      ? clean.activePackageId
      : Object.keys(packages)[0] ?? STARTER_CLX_PACKAGES[0].manifest.packageId;
  return {
    activePackageId: activeId,
    packages,
    progressByPackage,
    updatedAtMs: typeof clean.updatedAtMs === 'number' && Number.isFinite(clean.updatedAtMs) ? clean.updatedAtMs : 0,
  };
}

export interface ClxAuthorDraft {
  title: string;
  subtitle: string;
  domainTag: string;
  offlineCapabilities: 'FULL_OFFLINE' | 'HYBRID_ONLINE_VIDEO';
  unitTitle: string;
  unitSummary: string;
  takeaway: string;
  exercisePrompt: string;
  optionA: string;
  optionB: string;
  optionC: string;
  correctIndex: number;
  explanation: string;
}

export function buildAuthoredClxPackageJson(draft: ClxAuthorDraft): string {
  const slug = draft.title
    .trim()
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '.')
    .replace(/^\.+|\.+$/g, '')
    .slice(0, 42) || 'custom.pack';
  const packageId = `clx.custom.${slug}`;
  const options = [draft.optionA.trim(), draft.optionB.trim(), draft.optionC.trim()].filter(Boolean);
  const safeCorrectIdx = options.length > 0 ? Math.max(0, Math.min(options.length - 1, draft.correctIndex)) : 0;

  const pkg: ClxPackage = {
    manifest: {
      packageId,
      schemaVersion: 1,
      contentVersion: '1.0.0',
      title: draft.title.trim(),
      subtitle: draft.subtitle.trim() || 'Custom user-authored learning pack.',
      domainTags: [draft.domainTag.trim().toLowerCase() || 'general'],
      license: 'CC-BY-4.0',
      attribution: 'Self-authored in Cairn',
      difficultyRange: 'Beginner → Applied',
      prerequisites: [],
      offlineCapabilities: draft.offlineCapabilities,
      nonAdvisoryNote: 'Personal study pack — educational reference only.',
    },
    modules: [
      {
        id: 'mod_custom_1',
        title: 'Core Lesson',
        description: draft.subtitle.trim() || 'User-authored foundation module.',
        units: [
          {
            id: 'unit_custom_101',
            title: draft.unitTitle.trim() || draft.title.trim(),
            summaryMarkdown: draft.unitSummary.trim(),
            keyTakeaways: draft.takeaway.trim() ? [draft.takeaway.trim()] : ['Apply this idea once in a calm real-world setting.'],
            durationMinutes: 10,
            mediaSlots: [],
            exercise: {
              id: 'ex_custom_101',
              kind: 'SCENARIO_DECISION',
              prompt: draft.exercisePrompt.trim() || `Which step applies "${draft.title.trim()}" most cleanly?`,
              options: options.length >= 2 ? options : ['Pause and apply the core rule deliberately.', 'Skip reflection and react quickly.'],
              correctIndex: safeCorrectIdx,
              explanation: draft.explanation.trim() || 'Deliberate application strengthens recall and transfer.',
              rubricLevels: ['Emerging', 'Practicing', 'Proficient', 'Teachable'],
            },
            recommendedPrerequisites: [],
          },
        ],
      },
    ],
  };

  return JSON.stringify(pkg, null, 2);
}

