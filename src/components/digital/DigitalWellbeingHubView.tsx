import React, { useMemo, useState } from 'react';
import { useApp } from '../../context/AppContext';
import { ScreenTimeAppUsage } from '../../types';
import {
  Smartphone,
  Plus,
  ShieldCheck,
  AlertTriangle,
  Clock,
  Moon,
  Sun,
  Coffee,
  Trash2,
  Waves,
  ChevronRight,
  Zap,
  CheckCircle2,
} from 'lucide-react';
import { ScreenTimeSessionModal } from './ScreenTimeSessionModal';
import { AddMonitoredAppModal } from './AddMonitoredAppModal';
import { soundManager } from '../../utils/soundHaptics';
import { DateUtils } from '../../utils/dateUtils';
import { computeCircadianWindows, evaluateCircadianStatus } from '../../utils/circadianSleep';

export const DigitalWellbeingHubView: React.FC = () => {
  const {
    state,
    deleteScreenTimeSession,
    setActiveTab,
    updateCircadianConfig,
  } = useApp();

  const [isSessionModalOpen, setIsSessionModalOpen] = useState(false);
  const [selectedAppForLog, setSelectedAppForLog] = useState<ScreenTimeAppUsage | null>(null);
  const [isAddAppModalOpen, setIsAddAppModalOpen] = useState(false);
  const [confirmDeleteSessionId, setConfirmDeleteSessionId] = useState<string | null>(null);

  const today = DateUtils.todayStr();
  const nowTimeStr = DateUtils.nowTimeStr();

  const allSessions = state.screenTimeSessions || [];
  const todaySessions = allSessions.filter(s => s.date === today);

  const todayTotalMinutes = todaySessions.reduce((acc, s) => acc + (s.durationMinutes || 0), 0);
  const todayMindlessMinutes = todaySessions
    .filter(s => !s.isIntentional)
    .reduce((acc, s) => acc + (s.durationMinutes || 0), 0);
  const todayIntentionalMinutes = todaySessions
    .filter(s => s.isIntentional)
    .reduce((acc, s) => acc + (s.durationMinutes || 0), 0);

  const intentionalRatio =
    todayTotalMinutes > 0 ? Math.round((todayIntentionalMinutes / todayTotalMinutes) * 100) : 100;

  const totalDailyCeiling = state.screenTimeApps.reduce(
    (acc, a) => acc + (a.dailyCeilingMinutes || 0),
    0
  );

  const wakeTime = state.circadianConfig?.wakeTimeStr || '07:00';
  const bedtime = state.circadianConfig?.bedTimeStr || '23:00';
  const curfewHours = state.circadianConfig?.screenCurfewHoursBeforeSleep || 2;
  const [bedH, bedM] = bedtime.split(':').map(Number);
  const curfewH = ((Number.isFinite(bedH) ? bedH : 23) - curfewHours + 24) % 24;
  const curfewTimeStr = `${curfewH.toString().padStart(2, '0')}:${(Number.isFinite(bedM) ? bedM : 0).toString().padStart(2, '0')}`;

  const circadianWindows = useMemo(
    () => computeCircadianWindows(bedtime, wakeTime),
    [bedtime, wakeTime]
  );

  const circadianStatus = useMemo(
    () => evaluateCircadianStatus(nowTimeStr, bedtime, wakeTime),
    [nowTimeStr, bedtime, wakeTime]
  );

  const handleOpenLogModal = (app?: ScreenTimeAppUsage) => {
    soundManager.playChime('click');
    setSelectedAppForLog(app || null);
    setIsSessionModalOpen(true);
  };

  const handleConfirmDeleteSession = (id: string) => {
    soundManager.playChime('click');
    deleteScreenTimeSession(id);
    setConfirmDeleteSessionId(null);
  };

  return (
    <div className="flex flex-col gap-4">
      {/* Header Banner */}
      <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col sm:flex-row items-start sm:items-center justify-between gap-3">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--warn)] flex items-center justify-center shrink-0">
            <Smartphone className="w-5 h-5 stroke-[1.75]" />
          </div>
          <div>
            <h3 className="text-base font-semibold text-[var(--text)] flex items-center gap-2 flex-wrap">
              <span>Digital Wellbeing &amp; Circadian Guardrails</span>
              <span className="text-[10px] px-2 py-0.5 rounded-md bg-[var(--surface-sunken)] text-[var(--ok)] border border-[var(--line)] font-semibold">
                Mind Pillar
              </span>
            </h3>
            <p className="text-xs text-[var(--text-2)] mt-0.5">
              Track intentional screen use, respect caffeine clearance, and protect evening melatonin onset
            </p>
          </div>
        </div>

        <div className="flex items-center gap-2 w-full sm:w-auto">
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setIsAddAppModalOpen(true);
            }}
            className="min-h-[44px] px-3.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] text-xs font-medium text-[var(--text)] flex items-center gap-1.5 transition-colors"
          >
            <Plus className="w-3.5 h-3.5 stroke-[1.75]" />
            <span>Add App</span>
          </button>

          <button
            type="button"
            onClick={() => handleOpenLogModal()}
            className="flex-1 sm:flex-initial min-h-[44px] px-4 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 flex items-center justify-center gap-1.5 transition-opacity"
          >
            <Clock className="w-3.5 h-3.5 stroke-[1.75]" />
            <span>Log Screen Time</span>
          </button>
        </div>
      </div>

      {/* 4 Summary Analytics KPI Tiles */}
      <div className="grid grid-cols-2 sm:grid-cols-4 gap-2.5">
        <div className="p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-1">
          <div className="flex items-center justify-between">
            <span className="text-[10px] font-semibold uppercase tracking-wider text-[var(--text-2)]">
              Screen Time Today
            </span>
            <Clock className="w-3.5 h-3.5 text-[var(--text-2)] stroke-[1.75]" />
          </div>
          <div className="text-xl font-semibold tabular-nums text-[var(--text)]">
            {todayTotalMinutes} <span className="text-xs font-normal text-[var(--text-2)]">/ {totalDailyCeiling}m</span>
          </div>
          <span className={`text-[11px] font-medium flex items-center gap-1 ${todayTotalMinutes <= totalDailyCeiling ? 'text-[var(--ok)]' : 'text-[var(--warn)]'}`}>
            {todayTotalMinutes <= totalDailyCeiling ? (
              <>
                <CheckCircle2 className="w-3 h-3 stroke-[1.75]" />
                <span>Within Budget</span>
              </>
            ) : (
              <>
                <AlertTriangle className="w-3 h-3 stroke-[1.75]" />
                <span>Over Budget</span>
              </>
            )}
          </span>
        </div>

        <div className="p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-1">
          <div className="flex items-center justify-between">
            <span className="text-[10px] font-semibold uppercase tracking-wider text-[var(--text-2)]">
              Unplanned Slips
            </span>
            <Zap className="w-3.5 h-3.5 text-[var(--warn)] stroke-[1.75]" />
          </div>
          <div className="text-xl font-semibold tabular-nums text-[var(--warn)]">
            {todayMindlessMinutes} <span className="text-xs font-normal text-[var(--text-2)]">min</span>
          </div>
          <span className="text-[11px] text-[var(--text-2)]">
            Aim for &lt; 20m daily
          </span>
        </div>

        <div className="p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-1">
          <div className="flex items-center justify-between">
            <span className="text-[10px] font-semibold uppercase tracking-wider text-[var(--text-2)]">
              Intentionality
            </span>
            <ShieldCheck className="w-3.5 h-3.5 text-[var(--ok)] stroke-[1.75]" />
          </div>
          <div className="text-xl font-semibold tabular-nums text-[var(--ok)]">
            {intentionalRatio}%
          </div>
          <span className="text-[11px] text-[var(--text-2)]">
            Planned vs impulsive
          </span>
        </div>

        <div className="p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-1">
          <div className="flex items-center justify-between">
            <span className="text-[10px] font-semibold uppercase tracking-wider text-[var(--text-2)]">
              Screen Curfew
            </span>
            <Moon className="w-3.5 h-3.5 text-[var(--warn)] stroke-[1.75]" />
          </div>
          <div className="text-xl font-semibold tabular-nums text-[var(--text)]">
            {curfewTimeStr}
          </div>
          <span className="text-[11px] text-[var(--warn)] font-medium tabular-nums">
            {curfewHours}h before {bedtime} sleep
          </span>
        </div>
      </div>

      {/* Live Circadian Chronobiology Panel (circadianSleep.ts) */}
      <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3">
        <div className="flex items-start justify-between gap-3 flex-wrap">
          <div>
            <div className="flex items-center gap-2 flex-wrap">
              <Sun className="w-4 h-4 text-[var(--ember-text)] stroke-[1.75]" />
              <h4 className="text-xs font-semibold uppercase tracking-wider text-[var(--text-2)]">
                Chronobiology &amp; Sleep Anchors
              </h4>
              <span
                className={`text-[10px] px-2 py-0.5 rounded-md border font-medium ${
                  circadianStatus.isWindDownActive
                    ? 'bg-[var(--ember-soft)] border-[var(--ember)]/30 text-[var(--ember-text)]'
                    : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text)]'
                }`}
              >
                Now: {circadianStatus.zoneTitle}
              </span>
            </div>
            <p className="text-xs text-[var(--text-2)] mt-1 leading-relaxed">
              {circadianStatus.guidance}
            </p>
          </div>

          <div className="flex items-center gap-2 flex-wrap">
            <label className="flex items-center gap-1.5 text-[11px] text-[var(--text-2)]">
              <span>Wake</span>
              <input
                type="time"
                aria-label="Target wake time"
                value={wakeTime}
                onChange={e => updateCircadianConfig({ wakeTimeStr: e.target.value })}
                className="min-h-[44px] px-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-mono tabular-nums text-[var(--text)]"
              />
            </label>
            <label className="flex items-center gap-1.5 text-[11px] text-[var(--text-2)]">
              <span>Sleep</span>
              <input
                type="time"
                aria-label="Target bedtime"
                value={bedtime}
                onChange={e => updateCircadianConfig({ bedTimeStr: e.target.value })}
                className="min-h-[44px] px-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-xs font-mono tabular-nums text-[var(--text)]"
              />
            </label>
          </div>
        </div>

        <div className="grid grid-cols-2 sm:grid-cols-4 gap-2">
          <div className="p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)]">
            <span className="text-[10px] font-medium text-[var(--text-2)] block">Peak Focus (CAR)</span>
            <span className="text-xs font-mono font-semibold text-[var(--text)] tabular-nums">
              {circadianWindows.peakCognitiveStart}–{circadianWindows.peakCognitiveEnd}
            </span>
          </div>
          <div className="p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)]">
            <span className="text-[10px] font-medium text-[var(--text-2)] block">Thermal Dip</span>
            <span className="text-xs font-mono font-semibold text-[var(--text)] tabular-nums">
              {circadianWindows.postPrandialDipStart}–{circadianWindows.postPrandialDipEnd}
            </span>
          </div>
          <div className="p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)]">
            <span className="text-[10px] font-medium text-[var(--text-2)] flex items-center gap-1">
              <Coffee className="w-3 h-3 stroke-[1.75]" /> Caffeine Cutoff
            </span>
            <span className="text-xs font-mono font-semibold text-[var(--warn)] tabular-nums">
              {circadianWindows.caffeineCutoffTime}
            </span>
          </div>
          <div className="p-2.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)]">
            <span className="text-[10px] font-medium text-[var(--text-2)] flex items-center gap-1">
              <Moon className="w-3 h-3 stroke-[1.75]" /> Melatonin Gate
            </span>
            <span className="text-xs font-mono font-semibold text-[var(--ember-text)] tabular-nums">
              {circadianWindows.windDownStartTime}
            </span>
          </div>
        </div>
      </div>

      {/* Monitored App Budgets Shelf */}
      <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3">
        <div className="flex items-center justify-between px-1 flex-wrap gap-2">
          <div className="flex items-center gap-2">
            <Smartphone className="w-4 h-4 text-[var(--ember-text)] stroke-[1.75]" />
            <h4 className="text-xs font-semibold uppercase tracking-wider text-[var(--text-2)] tabular-nums">
              Monitored App Ceilings ({state.screenTimeApps.length})
            </h4>
          </div>
          <span className="text-[11px] text-[var(--text-2)]">
            Resets daily at midnight
          </span>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
          {state.screenTimeApps.map(app => {
            const appSessions = todaySessions.filter(
              s => s.appId === app.id || s.appName.toLowerCase().includes(app.name.toLowerCase())
            );
            const appMinutes = appSessions.reduce((acc, s) => acc + s.durationMinutes, 0);
            const ceiling = app.dailyCeilingMinutes || 1;
            const pct = Math.min(100, Math.round((appMinutes / ceiling) * 100));
            const isExceeded = appMinutes > ceiling;

            return (
              <div
                key={app.id}
                className={`p-3.5 rounded-xl border transition-colors flex flex-col gap-2.5 ${
                  isExceeded
                    ? 'bg-[var(--surface-sunken)] border-[var(--danger)]'
                    : 'bg-[var(--surface-sunken)] border-[var(--line)]'
                }`}
              >
                <div className="flex items-center justify-between gap-2">
                  <div className="flex items-center gap-2.5 min-w-0">
                    <span className="text-xl p-1.5 rounded-lg bg-[var(--surface)] border border-[var(--line)] shrink-0">
                      {app.icon}
                    </span>
                    <div className="min-w-0">
                      <div className="flex items-center gap-1.5 flex-wrap">
                        <span className="text-xs font-semibold text-[var(--text)] truncate">
                          {app.name}
                        </span>
                        {app.isDoomscrollRisk && (
                          <span className="text-[10px] px-1.5 py-0.5 rounded-md bg-[var(--surface)] border border-[var(--warn)] text-[var(--warn)] font-semibold">
                            High Risk
                          </span>
                        )}
                      </div>
                      <div className="text-[11px] text-[var(--text-2)] tabular-nums">
                        {appMinutes} / {ceiling} min today
                      </div>
                    </div>
                  </div>

                  <button
                    type="button"
                    onClick={() => handleOpenLogModal(app)}
                    className="min-h-[44px] px-3.5 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 transition-opacity whitespace-nowrap shrink-0"
                  >
                    + Log
                  </button>
                </div>

                {/* Linear progress bar */}
                <div className="flex items-center gap-2">
                  <div className="flex-1 h-2 rounded-full bg-[var(--surface)] overflow-hidden border border-[var(--line)]">
                    <div
                      className={`h-full rounded-full transition-all duration-300 ${
                        isExceeded
                          ? 'bg-[var(--danger)]'
                          : pct >= 80
                          ? 'bg-[var(--warn)]'
                          : 'bg-[var(--primary)]'
                      }`}
                      style={{ width: `${pct}%` }}
                    />
                  </div>
                  <span
                    className={`text-[11px] font-mono tabular-nums font-semibold whitespace-nowrap ${
                      isExceeded ? 'text-[var(--danger)]' : 'text-[var(--text-2)]'
                    }`}
                  >
                    {pct}%
                  </span>
                </div>
              </div>
            );
          })}
        </div>
      </div>

      {/* Screen Curfew & Evening Wind-Down Card */}
      <div className="p-4 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-3">
        <div className="flex items-center justify-between gap-2">
          <div className="flex items-center gap-2">
            <Moon className="w-4 h-4 text-[var(--warn)] stroke-[1.75]" />
            <h4 className="text-xs font-semibold uppercase tracking-wider text-[var(--text-2)]">
              Evening Wind-Down Protocol
            </h4>
          </div>
          <span className="text-[11px] font-semibold tabular-nums text-[var(--warn)]">
            Curfew: {curfewTimeStr}
          </span>
        </div>

        <p className="text-xs text-[var(--text-2)] leading-relaxed">
          460–480nm screen light within 75–120 minutes of bedtime suppresses pineal melatonin onset (Chang et al., PNAS 2015). When an urge to scroll strikes:
        </p>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-2 pt-1">
          <button
            type="button"
            onClick={() => setActiveTab('urge')}
            className="min-h-[44px] p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] flex items-center justify-between text-left transition-colors"
          >
            <div className="flex items-center gap-2.5">
              <Waves className="w-4 h-4 text-[var(--cat-mind)] shrink-0 stroke-[1.75]" />
              <div>
                <div className="text-xs font-semibold text-[var(--text)]">Ride Urge Wave (10m)</div>
                <div className="text-[11px] text-[var(--text-2)]">Notice physical urge &amp; wait it out</div>
              </div>
            </div>
            <ChevronRight className="w-4 h-4 text-[var(--text-2)] shrink-0" />
          </button>

          <button
            type="button"
            onClick={() => handleOpenLogModal()}
            className="min-h-[44px] p-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] hover:border-[var(--line-strong)] flex items-center justify-between text-left transition-colors"
          >
            <div className="flex items-center gap-2.5">
              <ShieldCheck className="w-4 h-4 text-[var(--ok)] shrink-0 stroke-[1.75]" />
              <div>
                <div className="text-xs font-semibold text-[var(--text)]">Check In Screen Curfew</div>
                <div className="text-[11px] text-[var(--text-2)]">Screens away &amp; phone on charger</div>
              </div>
            </div>
            <ChevronRight className="w-4 h-4 text-[var(--text-2)] shrink-0" />
          </button>
        </div>
      </div>

      {/* Recent Screen Time Activity Timeline */}
      <div className="flex flex-col gap-3">
        <div className="flex items-center justify-between px-1">
          <div className="flex items-center gap-2">
            <Clock className="w-4 h-4 text-[var(--ember-text)] stroke-[1.75]" />
            <h4 className="text-sm font-semibold text-[var(--text)]">
              Recent Screen-Time Activity
            </h4>
          </div>
          <span className="text-[11px] font-semibold tabular-nums text-[var(--text-2)]">
            {allSessions.length} total entries
          </span>
        </div>

        {allSessions.length === 0 ? (
          <div className="p-8 rounded-xl bg-[var(--surface)] border border-dashed border-[var(--line-strong)] text-center flex flex-col items-center justify-center gap-2">
            <Smartphone className="w-8 h-8 text-[var(--text-2)] stroke-[1.75]" />
            <h5 className="text-xs font-semibold text-[var(--text)]">
              No Screen-Time Sessions Recorded Yet
            </h5>
            <p className="text-[11px] text-[var(--text-2)] max-w-xs">
              Log intentional checks or unplanned slips to build awareness and protect focus.
            </p>
            <button
              type="button"
              onClick={() => handleOpenLogModal()}
              className="mt-2 min-h-[44px] px-4 rounded-lg bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold hover:opacity-90 transition-opacity"
            >
              Log First Check-in
            </button>
          </div>
        ) : (
          <div className="flex flex-col gap-2">
            {allSessions.slice(0, 8).map(session => {
              const isConfirming = confirmDeleteSessionId === session.id;
              return (
                <div
                  key={session.id}
                  className="p-3.5 rounded-xl bg-[var(--surface)] border border-[var(--line)] flex flex-col gap-1.5 hover:border-[var(--line-strong)] transition-colors"
                >
                  <div className="flex items-start justify-between gap-2">
                    <div className="flex items-start gap-2.5 min-w-0">
                      <div className="w-9 h-9 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] flex items-center justify-center text-[var(--text-2)] shrink-0">
                        <Smartphone className="w-4 h-4 stroke-[1.75]" />
                      </div>
                      <div className="min-w-0">
                        <div className="flex items-center gap-2 flex-wrap">
                          <span className="text-xs font-semibold text-[var(--text)]">
                            {session.appName}
                          </span>
                          {session.isIntentional ? (
                            <span className="text-[10px] px-2 py-0.5 rounded-md bg-[var(--surface-sunken)] text-[var(--ok)] border border-[var(--ok)]/40 font-semibold flex items-center gap-1">
                              <ShieldCheck className="w-3 h-3 stroke-[1.75]" />
                              <span>Intentional</span>
                            </span>
                          ) : (
                            <span className="text-[10px] px-2 py-0.5 rounded-md bg-[var(--surface-sunken)] text-[var(--danger)] border border-[var(--danger)]/40 font-semibold flex items-center gap-1">
                              <AlertTriangle className="w-3 h-3 stroke-[1.75]" />
                              <span>Unplanned Slip</span>
                            </span>
                          )}
                        </div>

                        <div className="text-[11px] text-[var(--text-2)] flex items-center gap-2 mt-0.5 flex-wrap tabular-nums">
                          <span>{session.date}</span>
                          <span>•</span>
                          <span className="font-semibold text-[var(--warn)]">{session.durationMinutes} min</span>
                          {session.triggerCue && (
                            <>
                              <span>•</span>
                              <span>Cue: {session.triggerCue}</span>
                            </>
                          )}
                        </div>
                      </div>
                    </div>

                    {isConfirming ? (
                      <div className="flex items-center gap-1.5 shrink-0">
                        <button
                          type="button"
                          onClick={() => handleConfirmDeleteSession(session.id)}
                          className="min-h-[44px] px-3 rounded-lg bg-[var(--danger)] text-[var(--on-danger)] text-xs font-semibold"
                        >
                          Delete
                        </button>
                        <button
                          type="button"
                          onClick={() => setConfirmDeleteSessionId(null)}
                          className="min-h-[44px] px-3 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-2)] text-xs font-semibold"
                        >
                          Cancel
                        </button>
                      </div>
                    ) : (
                      <button
                        type="button"
                        onClick={() => setConfirmDeleteSessionId(session.id)}
                        aria-label={`Delete ${session.appName} record`}
                        className="min-w-[44px] min-h-[44px] rounded-lg flex items-center justify-center text-[var(--text-2)] hover:text-[var(--danger)] hover:bg-[var(--surface-sunken)] transition-colors shrink-0"
                      >
                        <Trash2 className="w-4 h-4 stroke-[1.75]" />
                      </button>
                    )}
                  </div>

                  {session.notes && (
                    <p className="text-[11px] text-[var(--text-2)] pl-11 whitespace-pre-line">
                      {session.notes}
                    </p>
                  )}
                </div>
              );
            })}
          </div>
        )}
      </div>

      {/* Modals */}
      <ScreenTimeSessionModal
        isOpen={isSessionModalOpen}
        onClose={() => setIsSessionModalOpen(false)}
        preselectedApp={selectedAppForLog}
      />

      <AddMonitoredAppModal
        isOpen={isAddAppModalOpen}
        onClose={() => setIsAddAppModalOpen(false)}
      />
    </div>
  );
};
