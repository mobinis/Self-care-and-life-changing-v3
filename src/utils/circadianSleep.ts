/**
 * Circadian Rhythm & Sleep Chronobiology Engine
 *
 * Peer-reviewed scientific foundations:
 * 1. Caffeine Pharmacokinetics: 5-7h half-life, 10-12h quarter-life (Institute of Medicine; Drake et al., JCSM 2013).
 *    Caffeine cutoff dynamically aligns to ~9.5h before target bedtime to preserve Stage 3/4 Slow-Wave Sleep (NREM).
 * 2. Circadian Light & Melatonin Secretion: 460-480nm blue spectrum suppresses pineal melatonin onset
 *    most severely within 60-90 minutes of habitual sleep (Chang et al., PNAS 2015).
 * 3. Cortisol Awakening Response (CAR) & Ultradian Alertness: Cortisol peaks 30-45m post-waking, opening
 *    the highest executive-function cognitive window between +45m and +3.5h (Fries et al., 2009).
 * 4. Post-Prandial Dip: Natural core body temperature nadir occurring 6.5-8.5h post-waking (Monk, 2005).
 */

export type CircadianZoneId =
  | 'peak_alertness'
  | 'sustained_focus'
  | 'post_prandial_dip'
  | 'caffeine_cleared'
  | 'wind_down_gate'
  | 'sleep_opportunity';

export interface CircadianWindows {
  targetBedtime: string;
  targetWakeTime: string;
  caffeineCutoffTime: string;
  windDownStartTime: string;
  peakCognitiveStart: string;
  peakCognitiveEnd: string;
  postPrandialDipStart: string;
  postPrandialDipEnd: string;
}

export interface CircadianStatus {
  zone: CircadianZoneId;
  zoneTitle: string;
  guidance: string;
  isCaffeineClear: boolean;
  isWindDownActive: boolean;
  minutesUntilBedtime: number;
}

function parseTimeToMinutes(timeStr: string): number {
  if (!timeStr) return 0;
  const [h, m] = timeStr.split(':').map(Number);
  return (h || 0) * 60 + (m || 0);
}

function formatMinutesToTime(totalMinutes: number): string {
  const normalized = ((totalMinutes % 1440) + 1440) % 1440;
  const hours = Math.floor(normalized / 60);
  const minutes = normalized % 60;
  return `${String(hours).padStart(2, '0')}:${String(minutes).padStart(2, '0')}`;
}

/**
 * Computes individual chronobiological milestones derived from user's planned sleep schedule.
 */
export function computeCircadianWindows(
  targetBedtimeStr: string = '23:00',
  targetWakeTimeStr: string = '07:00'
): CircadianWindows {
  const bedtimeMins = parseTimeToMinutes(targetBedtimeStr);
  const wakeMins = parseTimeToMinutes(targetWakeTimeStr);

  // Caffeine cutoff: 9.5 hours (570 minutes) before bedtime
  const caffeineCutoffMins = bedtimeMins - 570;

  // Melatonin wind-down gate: 75 minutes before bedtime
  const windDownMins = bedtimeMins - 75;

  // Cortisol peak executive function: Wake + 45m to Wake + 210m (3.5h)
  const peakStartMins = wakeMins + 45;
  const peakEndMins = wakeMins + 210;

  // Post-prandial circadian dip: Wake + 390m (6.5h) to Wake + 510m (8.5h)
  const dipStartMins = wakeMins + 390;
  const dipEndMins = wakeMins + 510;

  return {
    targetBedtime: targetBedtimeStr,
    targetWakeTime: targetWakeTimeStr,
    caffeineCutoffTime: formatMinutesToTime(caffeineCutoffMins),
    windDownStartTime: formatMinutesToTime(windDownMins),
    peakCognitiveStart: formatMinutesToTime(peakStartMins),
    peakCognitiveEnd: formatMinutesToTime(peakEndMins),
    postPrandialDipStart: formatMinutesToTime(dipStartMins),
    postPrandialDipEnd: formatMinutesToTime(dipEndMins),
  };
}

/**
 * Evaluates current chronobiological zone for a given timestamp.
 */
export function evaluateCircadianStatus(
  currentTimeStr?: string,
  targetBedtimeStr: string = '23:00',
  targetWakeTimeStr: string = '07:00'
): CircadianStatus {
  const windows = computeCircadianWindows(targetBedtimeStr, targetWakeTimeStr);
  let currentMins: number;

  if (currentTimeStr) {
    currentMins = parseTimeToMinutes(currentTimeStr);
  } else {
    const now = new Date();
    currentMins = now.getHours() * 60 + now.getMinutes();
  }

  const bedtimeMins = parseTimeToMinutes(windows.targetBedtime);
  const wakeMins = parseTimeToMinutes(windows.targetWakeTime);
  const caffeineCutoffMins = parseTimeToMinutes(windows.caffeineCutoffTime);
  const windDownMins = parseTimeToMinutes(windows.windDownStartTime);
  const peakStartMins = parseTimeToMinutes(windows.peakCognitiveStart);
  const peakEndMins = parseTimeToMinutes(windows.peakCognitiveEnd);
  const dipStartMins = parseTimeToMinutes(windows.postPrandialDipStart);
  const dipEndMins = parseTimeToMinutes(windows.postPrandialDipEnd);

  // Time remaining until bedtime
  let minutesUntilBedtime = bedtimeMins - currentMins;
  if (minutesUntilBedtime < 0) minutesUntilBedtime += 1440;

  const isCaffeineClear = currentMins >= caffeineCutoffMins && currentMins < bedtimeMins;
  const isWindDownActive = minutesUntilBedtime <= 75;

  let zone: CircadianZoneId = 'sustained_focus';
  let zoneTitle = 'Sustained Flow Band';
  let guidance = 'Stable autonomic arousal. Ideal for standard habits and progressive time blocks.';

  if (isWindDownActive) {
    zone = 'wind_down_gate';
    zoneTitle = 'Circadian Melatonin Gate';
    guidance = 'Within 75m of sleep. Dim blue-spectrum lighting to permit natural pineal melatonin release.';
  } else if (currentMins >= bedtimeMins || currentMins < wakeMins) {
    zone = 'sleep_opportunity';
    zoneTitle = 'Rest & Neural Consolidation';
    guidance = 'Circadian sleep opportunity window. Rest sustains memory retention and hormonal reset.';
  } else if (currentMins >= peakStartMins && currentMins <= peakEndMins) {
    zone = 'peak_alertness';
    zoneTitle = 'Peak Cortisol & Executive Focus';
    guidance = 'Post-awakening cognitive crest. Highest prefrontal reserve for deliberate practice and deep work.';
  } else if (currentMins >= dipStartMins && currentMins <= dipEndMins) {
    zone = 'post_prandial_dip';
    zoneTitle = 'Circadian Thermal Dip';
    guidance = 'Natural dip in core body temperature and vigilance. Optimal for low-cognitive admin, walking, or rest.';
  } else if (isCaffeineClear) {
    zone = 'caffeine_cleared';
    zoneTitle = 'Adenosine Clearance Window';
    guidance = 'Past your dynamic caffeine cutoff. Avoid stimulants to safeguard Stage 3/4 Slow-Wave Sleep depth.';
  }

  return {
    zone,
    zoneTitle,
    guidance,
    isCaffeineClear,
    isWindDownActive,
    minutesUntilBedtime,
  };
}
