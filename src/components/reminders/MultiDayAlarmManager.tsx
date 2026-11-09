import React, { useState } from 'react';
import { useApp } from '../../context/AppContext';
import { MultiDayAlarm } from '../../types';
import { Bell, Plus, Trash2, Clock, Calendar, Check, Volume2, ShieldCheck, X, AlertTriangle, Smartphone } from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';
import { DateUtils } from '../../utils/dateUtils';

export const MultiDayAlarmManager: React.FC = () => {
  const {
    state,
    addMultiDayAlarm,
    toggleMultiDayAlarm,
    deleteMultiDayAlarm,
    nativePermissionStatus,
    requestExactAlarmPermission,
    requestNotificationPermission,
    showToast
  } = useApp();

  const alarms: MultiDayAlarm[] = state.multiDayAlarms || [
    {
      id: 'alarm_1',
      label: 'Deep Work Standup & Hydro Intake',
      times: ['08:00', '13:30', '17:00'],
      intervalDays: 1,
      startDate: DateUtils.todayStr(),
      enabled: true,
      deliveryMode: 'normal',
      category: 'focus'
    },
    {
      id: 'alarm_2',
      label: 'Calisthenics Hypertrophy Reminder',
      times: ['17:30'],
      intervalDays: 2,
      startDate: DateUtils.todayStr(),
      enabled: true,
      deliveryMode: 'hard',
      category: 'fitness'
    },
    {
      id: 'alarm_3',
      label: 'Franklin Virtue Evening Reflection',
      times: ['21:45'],
      intervalDays: 1,
      startDate: DateUtils.todayStr(),
      enabled: true,
      deliveryMode: 'normal',
      category: 'virtue'
    }
  ];

  const defaultMode = state.adaptiveReminderSettings?.defaultDeliveryMode || 'normal';

  const [isAddModalOpen, setIsAddModalOpen] = useState(false);
  const [newLabel, setNewLabel] = useState('');
  const [newTimesStr, setNewTimesStr] = useState('08:00, 14:00');
  const [newInterval, setNewInterval] = useState(1);
  const [newTargetDate, setNewTargetDate] = useState('');
  const [newCategory, setNewCategory] = useState<'focus' | 'fitness' | 'health' | 'virtue' | 'general'>('focus');
  const [newDeliveryMode, setNewDeliveryMode] = useState<'normal' | 'hard'>(defaultMode);

  const handleCreateAlarm = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newLabel.trim()) return;

    const times = newTimesStr
      .split(',')
      .map(t => t.trim())
      .filter(t => /^\d{1,2}:\d{2}$/.test(t))
      .map(t => (t.length === 4 ? `0${t}` : t));

    addMultiDayAlarm({
      label: newLabel.trim(),
      times: times.length > 0 ? times : ['09:00'],
      intervalDays: Math.max(1, newInterval),
      startDate: DateUtils.todayStr(),
      targetDate: newTargetDate || undefined,
      enabled: true,
      deliveryMode: newDeliveryMode,
      category: newCategory
    });

    setIsAddModalOpen(false);
    setNewLabel('');
    setNewTimesStr('08:00, 14:00');
    setNewTargetDate('');
    setNewDeliveryMode(defaultMode);
  };

  return (
    <div className="flex flex-col gap-4 p-4 rounded-3xl bg-[#1B211E] border border-[#384A41] shadow-lg light:bg-white light:border-[#E5E3DA]">
      {/* Header */}
      <div className="flex items-center justify-between pb-3 border-b border-[#384A41]/60 light:border-[#E5E3DA]">
        <div className="flex items-center gap-2.5">
          <div className="w-9 h-9 rounded-xl bg-[#E5A93C]/20 text-[#E5A93C] flex items-center justify-center font-bold text-lg">
            ⏰
          </div>
          <div>
            <h3 className="text-sm font-black text-[#F4F7F4] light:text-[#1C221E] flex items-center gap-2">
              <span>Flexible Multi-Day Alarms & Reminders</span>
            </h3>
            <p className="text-[11px] text-[#859A90] light:text-[#5C655E]">
              Multiple alerts per day, multi-day interval gaps (every 2/3 days), and hard intrusive alarms
            </p>
          </div>
        </div>

        <button
          onClick={() => setIsAddModalOpen(true)}
          className="px-3 py-1.5 rounded-xl bg-[#3D7D62] hover:bg-[#2D6A4F] text-white text-xs font-bold transition-all flex items-center gap-1 shadow-xs"
        >
          <Plus className="w-3.5 h-3.5" />
          <span>New Alarm</span>
        </button>
      </div>

      {/* Android Native & Background Diagnostics Cockpit */}
      <div className="p-3 rounded-2xl bg-[#141816] border border-[#2B3530] text-xs space-y-2 light:bg-[#FAF9F5] light:border-[#E5E3DA]">
        <div className="flex items-center justify-between">
          <span className="font-bold text-[#F4F7F4] light:text-[#1C221E] flex items-center gap-1.5">
            <Smartphone className="w-4 h-4 text-[#87A96B]" />
            <span>Android AlarmManager & Permissions Status</span>
          </span>
          <span className="px-2 py-0.5 rounded-md text-[10px] font-bold bg-[#3D7D62]/20 text-[#87A96B] border border-[#3D7D62]/40">
            {nativePermissionStatus.isNative ? 'Android Native Bridge Connected' : 'Web Audio & Notification Mode'}
          </span>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-3 gap-2 pt-1 text-[11px]">
          {/* Exact Alarm Status */}
          <div className="p-2 rounded-xl bg-[#1B211E] border border-[#2B3530] flex items-center justify-between light:bg-white light:border-[#E5E3DA]">
            <div>
              <div className="text-[#859A90]">Exact Alarms</div>
              <div className={`font-bold ${nativePermissionStatus.exactAlarmAllowed ? 'text-emerald-400' : 'text-amber-400'}`}>
                {nativePermissionStatus.exactAlarmAllowed ? '✓ Permitted' : '⚠️ Missing Special Access'}
              </div>
            </div>
            {!nativePermissionStatus.exactAlarmAllowed && (
              <button
                onClick={requestExactAlarmPermission}
                className="px-2 py-1 rounded-lg bg-amber-500/20 text-amber-300 font-bold text-[10px] hover:bg-amber-500/30"
              >
                Grant
              </button>
            )}
          </div>

          {/* Notifications Status */}
          <div className="p-2 rounded-xl bg-[#1B211E] border border-[#2B3530] flex items-center justify-between light:bg-white light:border-[#E5E3DA]">
            <div>
              <div className="text-[#859A90]">Notifications</div>
              <div className={`font-bold ${nativePermissionStatus.notificationsAllowed ? 'text-emerald-400' : 'text-amber-400'}`}>
                {nativePermissionStatus.notificationsAllowed ? '✓ Active' : '⚠️ Disabled'}
              </div>
            </div>
            {!nativePermissionStatus.notificationsAllowed && (
              <button
                onClick={requestNotificationPermission}
                className="px-2 py-1 rounded-lg bg-[#3D7D62] text-white font-bold text-[10px] hover:bg-[#2D6A4F]"
              >
                Enable
              </button>
            )}
          </div>

          {/* Full-Screen Intent */}
          <div className="p-2 rounded-xl bg-[#1B211E] border border-[#2B3530] flex items-center justify-between light:bg-white light:border-[#E5E3DA]">
            <div>
              <div className="text-[#859A90]">Full-Screen Takeover</div>
              <div className="font-bold text-emerald-400">
                {nativePermissionStatus.fullScreenIntentAllowed ? '✓ Eligible' : 'Heads-Up Fallback'}
              </div>
            </div>
            <ShieldCheck className="w-4 h-4 text-emerald-400" />
          </div>
        </div>
      </div>

      {/* Alarms List */}
      <div className="space-y-2.5">
        {alarms.map(alarm => {
          const isHard = alarm.deliveryMode === 'hard';
          return (
            <div
              key={alarm.id}
              className={`p-3 rounded-2xl border transition-all flex items-center justify-between gap-3 ${
                alarm.enabled
                  ? 'bg-[#181E1B] border-[#384A41] text-[#F4F7F4] light:bg-[#FAFAF8] light:border-[#E5E3DA] light:text-[#1C221E]'
                  : 'bg-[#141816] border-[#2B3530] opacity-50'
              }`}
            >
              <div className="flex items-center gap-3 min-w-0">
                <button
                  type="button"
                  onClick={() => toggleMultiDayAlarm(alarm.id)}
                  className={`w-6 h-6 rounded-lg border flex items-center justify-center transition-all ${
                    alarm.enabled
                      ? 'bg-[#3D7D62] border-[#3D7D62] text-white'
                      : 'border-[#4A5952] bg-transparent text-transparent'
                  }`}
                >
                  <Check className="w-3.5 h-3.5 stroke-[3]" />
                </button>

                <div className="min-w-0">
                  <div className="flex items-center gap-2 flex-wrap">
                    <span className="text-sm font-bold truncate">{alarm.label}</span>
                    {isHard ? (
                      <span className="px-1.5 py-0.5 rounded-md text-[10px] font-black uppercase tracking-wider bg-rose-950 text-rose-300 border border-rose-600 flex items-center gap-1 animate-pulse">
                        <AlertTriangle className="w-2.5 h-2.5" />
                        <span>Hard Alarm</span>
                      </span>
                    ) : (
                      <span className="px-1.5 py-0.5 rounded-md text-[10px] font-semibold bg-[#252D22] text-[#87A96B] border border-[#33402E]">
                        Normal
                      </span>
                    )}
                    <span className="text-[10px] px-2 py-0.5 rounded-full font-bold uppercase bg-[#384A41]/40 text-[#859A90]">
                      {alarm.category || 'general'}
                    </span>
                  </div>

                  <div className="flex items-center gap-3 text-[11px] text-[#859A90] light:text-[#5C655E] mt-1 flex-wrap">
                    <span className="flex items-center gap-1">
                      <Clock className="w-3 h-3 text-[#E5A93C]" />
                      <span>{alarm.times.join(', ')}</span>
                    </span>
                    <span>•</span>
                    <span>{alarm.intervalDays === 1 ? 'Every day' : `Every ${alarm.intervalDays} days`}</span>
                    {alarm.targetDate && (
                      <>
                        <span>•</span>
                        <span className="flex items-center gap-1">
                          <Calendar className="w-3 h-3" />
                          <span>Target: {alarm.targetDate}</span>
                        </span>
                      </>
                    )}
                  </div>
                </div>
              </div>

              <button
                type="button"
                onClick={() => deleteMultiDayAlarm(alarm.id)}
                className="p-1.5 rounded-lg text-[#859A90] hover:text-[#E55353] hover:bg-[#E55353]/10 transition-colors"
                title="Delete alarm"
              >
                <Trash2 className="w-4 h-4" />
              </button>
            </div>
          );
        })}
      </div>

      {/* Add Alarm Modal */}
      {isAddModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/70 backdrop-blur-xs">
          <div className="w-full max-w-md p-5 rounded-3xl bg-[#1B211E] border border-[#384A41] text-[#F4F7F4] shadow-2xl space-y-4 light:bg-white light:border-[#E5E3DA] light:text-[#1C221E]">
            <div className="flex items-center justify-between pb-2 border-b border-[#384A41]/60 light:border-[#E5E3DA]">
              <h4 className="text-sm font-black flex items-center gap-2">
                <span>⏰ Configure Multi-Day Alarm</span>
              </h4>
              <button
                onClick={() => setIsAddModalOpen(false)}
                className="p-1 text-[#859A90] hover:text-white"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            <form onSubmit={handleCreateAlarm} className="space-y-3.5 text-xs">
              <div>
                <label className="block text-[11px] font-bold text-[#859A90] mb-1">Alarm Title / Habit Cue</label>
                <input
                  type="text"
                  required
                  placeholder="e.g. Magnesium Glycinate & Evening Journal"
                  value={newLabel}
                  onChange={e => setNewLabel(e.target.value)}
                  className="w-full p-2.5 rounded-xl bg-[#141816] border border-[#384A41] text-xs text-[#F4F7F4] focus:outline-none focus:border-[#3D7D62] light:bg-[#FAF9F5] light:border-[#E5E3DA] light:text-[#1C221E]"
                />
              </div>

              {/* Delivery Mode Selection: Normal vs Hard Alarm */}
              <div>
                <label className="block text-[11px] font-bold text-[#859A90] mb-1.5">Alert Presentation Intensity</label>
                <div className="grid grid-cols-2 gap-2">
                  <button
                    type="button"
                    onClick={() => setNewDeliveryMode('normal')}
                    className={`p-2.5 rounded-xl border text-left transition-all ${
                      newDeliveryMode === 'normal'
                        ? 'bg-[#242D29] border-[#3D7D62] text-white shadow-xs'
                        : 'bg-[#141816] border-[#2B3530] text-[#859A90]'
                    }`}
                  >
                    <div className="font-bold flex items-center gap-1.5 text-xs">
                      <span>🔔 Normal Reminder</span>
                    </div>
                    <div className="text-[10px] text-[#859A90] mt-0.5">High-importance notification chime</div>
                  </button>

                  <button
                    type="button"
                    onClick={() => setNewDeliveryMode('hard')}
                    className={`p-2.5 rounded-xl border text-left transition-all ${
                      newDeliveryMode === 'hard'
                        ? 'bg-rose-950/60 border-rose-500 text-rose-200 shadow-xs'
                        : 'bg-[#141816] border-[#2B3530] text-[#859A90]'
                    }`}
                  >
                    <div className="font-bold flex items-center gap-1.5 text-xs text-rose-300">
                      <span>🚨 Hard Alarm</span>
                    </div>
                    <div className="text-[10px] text-[#859A90] mt-0.5">Full-screen takeover + continuous sound</div>
                  </button>
                </div>
              </div>

              <div>
                <label className="block text-[11px] font-bold text-[#859A90] mb-1">
                  Times of Day (Comma-separated 24h, e.g. 08:00, 14:00, 20:00)
                </label>
                <input
                  type="text"
                  required
                  placeholder="08:00, 14:00"
                  value={newTimesStr}
                  onChange={e => setNewTimesStr(e.target.value)}
                  className="w-full p-2.5 rounded-xl bg-[#141816] border border-[#384A41] text-xs text-[#F4F7F4] focus:outline-none focus:border-[#3D7D62] light:bg-[#FAF9F5] light:border-[#E5E3DA] light:text-[#1C221E]"
                />
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-[11px] font-bold text-[#859A90] mb-1">Repeat Interval</label>
                  <select
                    value={newInterval}
                    onChange={e => setNewInterval(Number(e.target.value))}
                    className="w-full p-2.5 rounded-xl bg-[#141816] border border-[#384A41] text-xs text-[#F4F7F4] focus:outline-none focus:border-[#3D7D62] light:bg-[#FAF9F5] light:border-[#E5E3DA] light:text-[#1C221E]"
                  >
                    <option value={1}>Every Day (Daily)</option>
                    <option value={2}>Every 2 Days (Alternate)</option>
                    <option value={3}>Every 3 Days</option>
                    <option value={5}>Every 5 Days</option>
                    <option value={7}>Weekly (Every 7 Days)</option>
                  </select>
                </div>

                <div>
                  <label className="block text-[11px] font-bold text-[#859A90] mb-1">Target End Date</label>
                  <input
                    type="date"
                    value={newTargetDate}
                    onChange={e => setNewTargetDate(e.target.value)}
                    className="w-full p-2 rounded-xl bg-[#141816] border border-[#384A41] text-xs text-[#F4F7F4] focus:outline-none focus:border-[#3D7D62] light:bg-[#FAF9F5] light:border-[#E5E3DA] light:text-[#1C221E]"
                  />
                </div>
              </div>

              <div>
                <label className="block text-[11px] font-bold text-[#859A90] mb-1">Domain Pillar</label>
                <div className="grid grid-cols-3 gap-2">
                  {(['focus', 'fitness', 'health', 'virtue', 'general'] as const).map(cat => (
                    <button
                      key={cat}
                      type="button"
                      onClick={() => setNewCategory(cat)}
                      className={`p-2 rounded-xl border text-center font-bold capitalize transition-all ${
                        newCategory === cat
                          ? 'bg-[#3D7D62] border-[#3D7D62] text-white'
                          : 'bg-[#141816] border-[#2B3530] text-[#859A90]'
                      }`}
                    >
                      {cat}
                    </button>
                  ))}
                </div>
              </div>

              <div className="flex gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => setIsAddModalOpen(false)}
                  className="flex-1 py-2.5 rounded-xl bg-[#242D29] text-[#859A90] font-bold text-xs"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="flex-1 py-2.5 rounded-xl bg-[#3D7D62] text-white font-bold text-xs hover:bg-[#2D6A4F] transition-all"
                >
                  Schedule Alarm
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};
