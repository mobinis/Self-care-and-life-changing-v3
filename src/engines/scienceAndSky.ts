import type {
  AppState,
  BlockScopeVariant,
  CircadianConfig,
  CircadianPhaseId,
  CompoundingMetric,
  ExplorationItem,
  LearnedItem,
  MeasurableTarget,
  SkyHorizonBand,
  TimeBlockEnergy,
  TimeBlockTask,
  TransformationCycle,
  TransformationDomain,
} from '../types';

export function todayStr(date = new Date()): string {
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, '0');
  const d = String(date.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

function parseIsoDateParts(isoDate?: string): { y: number; m: number; d: number } {
  const match = typeof isoDate === 'string' ? isoDate.trim().match(/^(\d{4})-(\d{1,2})-(\d{1,2})/) : null;
  if (match) {
    const y = Number(match[1]);
    const m = Math.max(1, Math.min(12, Number(match[2])));
    const d = Math.max(1, Math.min(31, Number(match[3])));
    if (Number.isFinite(y) && Number.isFinite(m) && Number.isFinite(d)) {
      return { y, m, d };
    }
  }
  const now = new Date();
  return { y: now.getFullYear(), m: now.getMonth() + 1, d: now.getDate() };
}

export function addDays(isoDate: string, deltaDays: number): string {
  const { y, m, d } = parseIsoDateParts(isoDate);
  const safeDelta = Number.isFinite(deltaDays) ? Math.trunc(deltaDays) : 0;
  const dt = new Date(y, m - 1, d + safeDelta);
  return todayStr(dt);
}

export function daysBetween(startIso: string, endIso: string): number {
  const p1 = parseIsoDateParts(startIso);
  const p2 = parseIsoDateParts(endIso);
  const t1 = Date.UTC(p1.y, p1.m - 1, p1.d);
  const t2 = Date.UTC(p2.y, p2.m - 1, p2.d);
  return Math.round((t2 - t1) / 86_400_000);
}

export function parseTimeToMinutes(raw?: string): number {
  if (!raw || !raw.includes(':')) return 0;
  const [hStr, mStr] = raw.trim().split(':');
  const h = Number(hStr);
  const m = Number(mStr);
  if (!Number.isFinite(h) || !Number.isFinite(m)) return 0;
  return (((Math.trunc(h) % 24) + 24) % 24) * 60 + Math.max(0, Math.min(59, Math.trunc(m)));
}

export function formatMinutes(totalMins: number): string {
  const safeMins = Number.isFinite(totalMins) ? totalMins : 0;
  const norm = ((Math.round(safeMins) % 1440) + 1440) % 1440;
  const h = Math.floor(norm / 60);
  const m = norm % 60;
  return `${String(h).padStart(2, '0')}:${String(m).padStart(2, '0')}`;
}

export function calculateEndTime(startHHMM: string, durationMinutes: number): string {
  const safeDur = Number.isFinite(durationMinutes) ? Math.max(5, durationMinutes) : 30;
  return formatMinutes(parseTimeToMinutes(startHHMM) + safeDur);
}

export function getWeekDates(anchorIso: string): string[] {
  const { y, m, d } = parseIsoDateParts(anchorIso);
  const safeAnchor = `${y}-${String(m).padStart(2, '0')}-${String(d).padStart(2, '0')}`;
  const dt = new Date(y, m - 1, d);
  const dow = (dt.getDay() + 6) % 7; // Mon = 0 .. Sun = 6
  const monday = addDays(safeAnchor, -dow);
  return Array.from({ length: 7 }, (_, i) => addDays(monday, i));
}

export function getMonthGridDates(anchorIso: string): { date: string; inMonth: boolean }[] {
  const { y, m } = parseIsoDateParts(anchorIso);
  const firstDay = new Date(y, m - 1, 1);
  const offset = (firstDay.getDay() + 6) % 7;
  const gridStart = addDays(`${y}-${String(m).padStart(2, '0')}-01`, -offset);
  return Array.from({ length: 42 }, (_, i) => {
    const iso = addDays(gridStart, i);
    const inMonth = Number(iso.slice(5, 7)) === m;
    return { date: iso, inMonth };
  });
}

// === SKY CALENDAR & CIRCADIAN ENGINE ===

export function buildSkyHorizonBands(config: CircadianConfig): SkyHorizonBand[] {
  const wake = parseTimeToMinutes(config.wakeTimeStr || '07:00');
  const rawBed = parseTimeToMinutes(config.bedTimeStr || '23:00');
  const dayStart = Math.max(240, wake - 30);
  // Support post-midnight bedtimes (e.g. 00:30 or 01:30) without collapsing bands
  const bed = rawBed <= dayStart ? rawBed + 1440 : rawBed;
  const horizonMax = Math.min(bed, dayStart + 18 * 60);

  const cortisolStart = Math.min(horizonMax - 90, wake + 45);
  const cortisolEnd = Math.min(horizonMax - 60, Math.max(cortisolStart + 30, wake + 210));
  const dipStart = Math.min(horizonMax - 45, Math.max(cortisolEnd + 30, wake + 390));
  const dipEnd = Math.min(horizonMax - 30, Math.max(dipStart + 30, wake + 510));
  const safeCutoffHours = Number.isFinite(config.caffeineCutoffHoursBeforeSleep)
    ? config.caffeineCutoffHoursBeforeSleep
    : 10;
  const cutoffOffset =
    safeCutoffHours === 10
      ? 570
      : Math.max(4, Math.min(14, safeCutoffHours)) * 60;
  const caffeineCutoff = Math.max(dipEnd, Math.min(bed - 120, bed - cutoffOffset));
  const curfewHours = Number.isFinite(config.screenCurfewHoursBeforeSleep)
    ? Math.max(1, Math.min(6, config.screenCurfewHoursBeforeSleep))
    : 2;
  const melatoninStart = Math.min(
    bed - 15,
    Math.max(dipEnd + 15, Math.max(caffeineCutoff + 30, bed - curfewHours * 45))
  );

  const raw: Array<Omit<SkyHorizonBand, 'startTime' | 'endTime'>> = [
    {
      id: 'dawn_wake',
      label: 'Dawn Ramp & Morning Light',
      shortLabel: 'Dawn Ramp',
      startMinute: dayStart,
      endMinute: cortisolStart,
      recommendedEnergy: 'calm',
      scienceCue: '10m outdoor light anchors suprachiasmatic rhythm and clears sleep inertia.',
    },
    {
      id: 'cortisol_peak',
      label: 'Peak Cortisol Executive Focus',
      shortLabel: 'Peak Focus',
      startMinute: cortisolStart,
      endMinute: cortisolEnd,
      recommendedEnergy: 'deep',
      scienceCue: 'Highest analytical clarity and prefrontal alertness — reserve for deep single-task work.',
    },
    {
      id: 'flow_band',
      label: 'Morning / Midday Flow Band',
      shortLabel: 'Solar Flow',
      startMinute: cortisolEnd,
      endMinute: dipStart,
      recommendedEnergy: 'deep',
      scienceCue: 'Sustained cognitive capacity ideal for deliberate practice and hard problem solving.',
    },
    {
      id: 'thermal_dip',
      label: 'Post-Prandial Thermal Dip',
      shortLabel: 'Thermal Dip',
      startMinute: dipStart,
      endMinute: dipEnd,
      recommendedEnergy: 'calm',
      scienceCue: 'Natural afternoon vigilance lull — favor light admin, walking, or a 15m NSDR pause.',
    },
    {
      id: 'caffeine_cutoff',
      label: 'Afternoon Steady & Adenosine Clearance',
      shortLabel: 'Steady Band',
      startMinute: dipEnd,
      endMinute: melatoninStart,
      recommendedEnergy: 'steady',
      scienceCue: `Stimulant cutoff (${formatMinutes(caffeineCutoff)}) protects slow-wave sleep architecture.`,
    },
    {
      id: 'melatonin_gate',
      label: 'Dusk Wind-Down & Melatonin Gate',
      shortLabel: 'Wind-Down',
      startMinute: melatoninStart,
      endMinute: bed,
      recommendedEnergy: 'calm',
      scienceCue: 'Reduce cognitive load and warm light; ideal for shutdown ritual, reading, and evening exam.',
    },
  ];

  return raw
    .filter((b) => b.endMinute > b.startMinute)
    .map((b) => ({
      ...b,
      startTime: formatMinutes(b.startMinute),
      endTime: formatMinutes(b.endMinute),
    }));
}

export function resolveCurrentSkyPhase(
  nowMinutes: number,
  config: CircadianConfig
): { phase: CircadianPhaseId; band: SkyHorizonBand } {
  const safeNow = Number.isFinite(nowMinutes) ? ((Math.round(nowMinutes) % 1440) + 1440) % 1440 : 540;
  const bands = buildSkyHorizonBands(config);
  const firstStart = bands[0]?.startMinute ?? 360;
  const unwrappedNow = safeNow < firstStart && (bands[bands.length - 1]?.endMinute ?? 1380) > 1440
    ? safeNow + 1440
    : safeNow;
  const found = bands.find((b) => unwrappedNow >= b.startMinute && unwrappedNow < b.endMinute);
  if (found) return { phase: found.id, band: found };

  const sleepBand: SkyHorizonBand = {
    id: 'sleep_rest',
    label: 'Rest & Neural Consolidation',
    shortLabel: 'Sleep Gate',
    startMinute: parseTimeToMinutes(config.bedTimeStr || '23:00'),
    endMinute: 1440,
    startTime: config.bedTimeStr || '23:00',
    endTime: config.wakeTimeStr || '07:00',
    recommendedEnergy: 'calm',
    scienceCue: 'Protect slow-wave and REM sleep consolidation; defer new cognitive work.',
  };

  if (unwrappedNow < firstStart || unwrappedNow >= (bands[bands.length - 1]?.endMinute ?? 1380)) {
    return { phase: 'sleep_rest', band: sleepBand };
  }
  const fallback = bands[0] ?? sleepBand;
  return { phase: fallback.id, band: fallback };
}

export interface TimelineGap {
  startMinute: number;
  endMinute: number;
  startTime: string;
  endTime: string;
  durationMinutes: number;
  band: SkyHorizonBand;
}

export function findTimelineGaps(
  blocks: TimeBlockTask[],
  dateStr: string,
  config: CircadianConfig,
  minDuration = 15
): TimelineGap[] {
  const bands = buildSkyHorizonBands(config);
  const horizonStart = bands[0]?.startMinute ?? 390;
  const horizonEnd = bands[bands.length - 1]?.endMinute ?? 1380;

  const dayBlocks = blocks
    .filter((b) => b.date === dateStr && b.inTimeline && b.status !== 'skipped')
    .map((b) => {
      const s = parseTimeToMinutes(b.scheduledTime);
      const e = s + Math.max(10, b.estimatedDurationMinutes);
      return { s, e };
    })
    .sort((a, b) => a.s - b.s);

  const gaps: TimelineGap[] = [];
  let cursor = horizonStart;
  for (const blk of dayBlocks) {
    if (blk.s > cursor && blk.s - cursor >= minDuration) {
      const band =
        bands.find((bd) => cursor >= bd.startMinute && cursor < bd.endMinute) ?? bands[1] ?? bands[0];
      gaps.push({
        startMinute: cursor,
        endMinute: blk.s,
        startTime: formatMinutes(cursor),
        endTime: formatMinutes(blk.s),
        durationMinutes: blk.s - cursor,
        band,
      });
    }
    cursor = Math.max(cursor, blk.e);
  }
  if (horizonEnd - cursor >= minDuration) {
    const band =
      bands.find((bd) => cursor >= bd.startMinute && cursor < bd.endMinute) ?? bands[bands.length - 1];
    gaps.push({
      startMinute: cursor,
      endMinute: horizonEnd,
      startTime: formatMinutes(cursor),
      endTime: formatMinutes(horizonEnd),
      durationMinutes: horizonEnd - cursor,
      band,
    });
  }
  return gaps;
}

export function autoSlotBestWindow(
  blocks: TimeBlockTask[],
  dateStr: string,
  durationMinutes: number,
  desiredEnergy: TimeBlockEnergy,
  config: CircadianConfig
): { startTime: string; bandLabel: string; exactEnergyMatch: boolean } {
  const gaps = findTimelineGaps(blocks, dateStr, config, Math.max(15, durationMinutes));
  const exactMatch = gaps.find((g) => g.band.recommendedEnergy === desiredEnergy);
  if (exactMatch) {
    return {
      startTime: exactMatch.startTime,
      bandLabel: exactMatch.band.shortLabel,
      exactEnergyMatch: true,
    };
  }
  if (gaps.length > 0) {
    return {
      startTime: gaps[0].startTime,
      bandLabel: gaps[0].band.shortLabel,
      exactEnergyMatch: false,
    };
  }
  return {
    startTime: '09:00',
    bandLabel: 'Peak Focus',
    exactEnergyMatch: false,
  };
}

export function computeCircadianFitPct(
  blocks: TimeBlockTask[],
  config: CircadianConfig
): number {
  const scheduled = blocks.filter((b) => b.inTimeline && b.status !== 'skipped');
  if (scheduled.length === 0) return 100;
  const bands = buildSkyHorizonBands(config);
  let aligned = 0;
  for (const blk of scheduled) {
    const start = parseTimeToMinutes(blk.scheduledTime);
    const band = bands.find((bd) => start >= bd.startMinute && start < bd.endMinute);
    if (!band) {
      aligned += 0.5;
      continue;
    }
    if (band.recommendedEnergy === blk.energy) {
      aligned += 1;
    } else if (
      (blk.energy === 'steady' && band.recommendedEnergy !== 'calm') ||
      (blk.energy === 'calm' && band.recommendedEnergy === 'steady')
    ) {
      aligned += 0.7;
    } else {
      aligned += 0.35;
    }
  }
  return Math.round((aligned / scheduled.length) * 100);
}

export function resolveDurationForScope(task: TimeBlockTask, scope: BlockScopeVariant): number {
  if (scope === 'minimum') return task.minimumMinutes ?? Math.max(10, Math.round(task.estimatedDurationMinutes * 0.5));
  if (scope === 'stretch') return task.stretchMinutes ?? Math.round(task.estimatedDurationMinutes * 1.4);
  return task.standardMinutes ?? task.estimatedDurationMinutes;
}

// === SCIENCE & ECOSYSTEM ENGINES ===

export function computeProgression(events: AppState['ev']) {
  const totalXp = events.reduce((acc, e) => acc + Math.max(0, e.x), 0);
  const level = Math.floor(totalXp / 100) + 1;
  const currentXp = totalXp % 100;
  const titles = ['Seedling', 'Wayfarer', 'Builder', 'Craftsman', 'Strategist', 'Steward', 'Master'];
  const rankTitle = titles[Math.min(titles.length - 1, Math.floor((level - 1) / 2))];
  return { totalXp, level, currentXp, rankTitle };
}

export function computeCompoundingAnalytics(metric: CompoundingMetric, today = todayStr()) {
  const target = Number.isFinite(metric.targetValue) ? Math.max(1, metric.targetValue) : 1;
  const current = Number.isFinite(metric.currentValue) ? Math.max(0, metric.currentValue) : 0;
  const rawProgress = (current / target) * 100;
  const progressPct = Number.isFinite(rawProgress) ? Math.min(100, Math.max(0, Math.round(rawProgress))) : 0;
  const uniqueDays = new Set(metric.cumulativeHistory.map((p) => p.date).filter(Boolean)).size;
  // Lally et al. (2010) asymptotic habit automaticity curve (median ~66d, scale 22)
  const automaticityPct =
    uniqueDays === 0 ? 0 : Math.min(100, Math.round((1 - Math.exp(-uniqueDays / 22)) * 100));
  const stageLabel =
    uniqueDays >= 50
      ? 'Automatic'
      : uniqueDays >= 21
      ? 'Stabilizing'
      : uniqueDays >= 7
      ? 'Forming Groove'
      : 'Initiating';

  const safeToday = /^\d{4}-\d{2}-\d{2}$/.test(today) ? today : todayStr();
  const start7d = addDays(safeToday, -6);
  const delta7d = metric.cumulativeHistory
    .filter((p) => p.date >= start7d && p.date <= safeToday)
    .reduce((sum, p) => sum + (Number.isFinite(p.delta) ? p.delta : 0), 0);
  const velocity7d = Math.round((delta7d / 7) * 100) / 100;
  const remaining = Math.max(0, target - current);
  const estDays = remaining === 0 ? 0 : velocity7d > 0 ? Math.ceil(remaining / velocity7d) : null;
  const projected30d = Math.round((current + velocity7d * 30) * 10) / 10;

  return {
    progressPct,
    uniqueDays,
    automaticityPct,
    stageLabel,
    velocity7d,
    estDays,
    projected30d,
    clear365Multiplier: 37.78,
  };
}

export function computeTransformationScience(
  domains: TransformationDomain[],
  cycles: TransformationCycle[],
  targets: MeasurableTarget[]
) {
  const safeScore = (v: number) => (Number.isFinite(v) ? Math.max(0, Math.min(10, v)) : 0);
  const measured = domains.filter((d) => d.baseline.status === 'measured');
  const avgWheelScore =
    domains.length > 0
      ? Math.round((domains.reduce((s, d) => s + safeScore(d.baseline.currentScore), 0) / domains.length) * 10) / 10
      : 0;

  const avgForCat = (cat: TransformationDomain['category']) => {
    const group = domains.filter((d) => d.category === cat);
    if (group.length === 0) return 0;
    const sum = group.reduce((acc, d) => acc + safeScore(d.baseline.currentScore) * 10, 0);
    return Math.round(sum / group.length);
  };

  const sdt = {
    vitalityPct: avgForCat('vitality'),
    competencePct: avgForCat('competence'),
    relatednessPct: avgForCat('relatedness'),
  };

  const activeCycles = cycles.filter((c) => c.status === 'active').length;
  const completedCycles = cycles.filter((c) => c.status === 'completed').length;
  const stageOfChange =
    completedCycles >= 1 && (activeCycles >= 1 || measured.length >= 5)
      ? 'Maintenance'
      : activeCycles >= 1 || targets.length >= 2
      ? 'Action'
      : measured.length >= 1
      ? 'Preparation'
      : 'Contemplation';

  const lowestPillar =
    sdt.vitalityPct <= sdt.competencePct && sdt.vitalityPct <= sdt.relatednessPct
      ? 'Energy & Vitality'
      : sdt.competencePct <= sdt.relatednessPct
      ? 'Capability & Systems'
      : 'Connection & Craft';

  return {
    totalDomains: domains.length,
    measuredCount: measured.length,
    avgWheelScore,
    activeCycles,
    completedCycles,
    stageOfChange,
    sdt,
    combPriority: lowestPillar,
  };
}

export interface TransformationPortfolioInsight {
  avgCurrentScore: number;
  avgTargetScore: number;
  largestGapDomainId: string | null;
  largestGapDomainKey: string | null;
  largestGapDomainName: string | null;
  largestGapPoints: number;
  bottleneckArea: string;
  bottleneckHint: string;
}

export function computeTransformationPortfolioInsight(
  domains: TransformationDomain[],
  cycles: TransformationCycle[],
  targets: MeasurableTarget[]
): TransformationPortfolioInsight {
  if (domains.length === 0) {
    return {
      avgCurrentScore: 0,
      avgTargetScore: 0,
      largestGapDomainId: null,
      largestGapDomainKey: null,
      largestGapDomainName: null,
      largestGapPoints: 0,
      bottleneckArea: 'Energy & Vitality',
      bottleneckHint: 'Assess your first life domain to spotlight your highest-leverage focus.',
    };
  }

  const science = computeTransformationScience(domains, cycles, targets);
  const avgCurrentScore =
    Math.round((domains.reduce((s, d) => s + Math.min(10, Math.max(0, d.baseline.currentScore)), 0) / domains.length) * 10) /
    10;
  const avgTargetScore =
    Math.round((domains.reduce((s, d) => s + Math.min(10, Math.max(0, d.baseline.targetScore)), 0) / domains.length) * 10) /
    10;

  let largestGapDomain = domains[0];
  let largestGapPoints = Math.max(0, largestGapDomain.baseline.targetScore - largestGapDomain.baseline.currentScore);
  for (const d of domains) {
    const gap = Math.max(0, d.baseline.targetScore - d.baseline.currentScore);
    if (gap > largestGapPoints) {
      largestGapPoints = gap;
      largestGapDomain = d;
    }
  }

  const pillars = [
    { name: 'Energy & Vitality', pct: science.sdt.vitalityPct },
    { name: 'Capability & Systems', pct: science.sdt.competencePct },
    { name: 'Connection & Craft', pct: science.sdt.relatednessPct },
  ];
  const sorted = [...pillars].sort((a, b) => a.pct - b.pct);
  const lowest = sorted[0];
  const highest = sorted[sorted.length - 1];
  const spread = Math.max(0, highest.pct - lowest.pct);

  let bottleneckArea = 'Capability & Systems';
  let bottleneckHint =
    'Clarify concrete systems, skills, or focus blocks so intent translates reliably into weekly action.';

  if (science.measuredCount === 0) {
    bottleneckArea = 'Baseline Needed';
    bottleneckHint = 'Tap any domain below to score where you stand today (1–10) and set a realistic 90-day target.';
  } else if (spread < 12 && lowest.pct >= 60) {
    bottleneckArea = 'Balanced Portfolio';
    bottleneckHint = `Your foundational pillars are balanced (${lowest.pct}%+ across pillars). Keep compounding your active cycle.`;
  } else if (lowest.name === 'Energy & Vitality') {
    bottleneckArea = 'Energy & Vitality';
    bottleneckHint =
      'Sleep, recovery, and physical energy govern follow-through everywhere else. Anchor one steady health stone.';
  } else if (lowest.name === 'Connection & Craft') {
    bottleneckArea = 'Connection & Craft';
    bottleneckHint =
      'Relationships, character, or creative renewal lag behind execution. Schedule one restorative connection block.';
  }

  return {
    avgCurrentScore,
    avgTargetScore,
    largestGapDomainId: largestGapDomain?.id ?? null,
    largestGapDomainKey: largestGapDomain?.key ?? null,
    largestGapDomainName: largestGapDomain?.name ?? null,
    largestGapPoints,
    bottleneckArea,
    bottleneckHint,
  };
}

export function computeExplorationAmbidexterity(items: ExplorationItem[]) {
  const exploring = items.filter((i) => i.status === 'idea' || i.status === 'researching').length;
  const testing = items.filter((i) => i.status === 'testing').length;
  const committed = items.filter((i) => i.status === 'committed').length;
  const active = exploring + testing + committed;
  const explorePct = active === 0 ? 0 : Math.round(((exploring + testing) / active) * 100);
  const label =
    active === 0
      ? 'Blank Slate'
      : explorePct >= 70
      ? 'High Exploration'
      : explorePct <= 30
      ? 'High Execution'
      : 'Balanced Ambidexterity';
  return { exploring, testing, committed, explorePct, label };
}

export function applySm2Review(item: LearnedItem, quality0to5: number, today = todayStr()): LearnedItem {
  const safeQuality = Number.isFinite(quality0to5) ? Math.round(quality0to5) : 0;
  const q = Math.max(0, Math.min(5, safeQuality));
  const baseEf =
    Number.isFinite(item.easeFactor) && item.easeFactor > 0
      ? Math.max(1.3, Math.min(5.0, item.easeFactor))
      : 2.5;
  const rawEf = baseEf + (0.1 - (5 - q) * (0.08 + (5 - q) * 0.02));
  const nextEf = Number.isFinite(rawEf) ? Math.max(1.3, Math.min(5.0, rawEf)) : 2.5;
  let reps = Number.isFinite(item.repetitions) ? Math.max(0, Math.floor(item.repetitions)) : 0;
  let interval = Number.isFinite(item.intervalDays)
    ? Math.max(1, Math.min(3650, Math.floor(item.intervalDays)))
    : 1;
  if (q < 3) {
    reps = 0;
    interval = 1;
  } else {
    if (reps === 0) interval = 1;
    else if (reps === 1) interval = 6;
    else {
      const scaled = interval * nextEf;
      interval = Number.isFinite(scaled) ? Math.max(1, Math.min(3650, Math.round(scaled))) : 3650;
    }
    reps += 1;
  }
  const safeToday = /^\d{4}-\d{2}-\d{2}$/.test(today) ? today : todayStr();
  return {
    ...item,
    easeFactor: Math.round(nextEf * 100) / 100,
    repetitions: reps,
    intervalDays: interval,
    nextReviewDate: addDays(safeToday, interval),
  };
}

export const FRANKLIN_VIRTUES = [
  { key: 'temperance', order: 1, name: 'Temperance', motto: 'Eat not to dullness; drink not to elevation.' },
  { key: 'silence', order: 2, name: 'Silence', motto: 'Speak not but what may benefit others or yourself.' },
  { key: 'order', order: 3, name: 'Order', motto: 'Let all your things have their places; each part of business its time.' },
  { key: 'resolution', order: 4, name: 'Resolution', motto: 'Resolve to perform what you ought; perform without fail.' },
  { key: 'frugality', order: 5, name: 'Frugality', motto: 'Make no expense but to do good to others or yourself.' },
  { key: 'industry', order: 6, name: 'Industry', motto: 'Lose no time; be always employed in something useful.' },
  { key: 'sincerity', order: 7, name: 'Sincerity', motto: 'Use no hurtful deceit; think innocently and justly.' },
  { key: 'justice', order: 8, name: 'Justice', motto: 'Wrong none by doing injuries, or omitting benefits.' },
  { key: 'moderation', order: 9, name: 'Moderation', motto: 'Avoid extremes; forbear resenting injuries.' },
  { key: 'cleanliness', order: 10, name: 'Cleanliness', motto: 'Tolerate no uncleanliness in body, clothes, or habitation.' },
  { key: 'tranquility', order: 11, name: 'Tranquility', motto: 'Be not disturbed at trifles or unavoidable accidents.' },
  { key: 'chastity', order: 12, name: 'Integrity', motto: 'Direct vital energy toward clarity and self-respect.' },
  { key: 'humility', order: 13, name: 'Humility', motto: 'Keep an open learner mindset and quiet steadiness.' },
];
