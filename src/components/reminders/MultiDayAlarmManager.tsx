import React, { useState } from 'react';
import { useApp } from '../../context/AppContext';
import { MultiDayAlarm } from '../../types';
import { Bell, Plus, Trash2, Clock, Calendar, Check, Volume2, ShieldCheck, X } from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';
import { DateUtils } from '../../utils/dateUtils';

export const MultiDayAlarmManager: React.FC = () => {
  const { state, setState, showToast } = useApp();

  const alarms: MultiDayAlarm[] = state.multiDayAlarms || [
    {
      id: 'alarm_1',
      label: 'Deep Work Standup & Hydro Intake',
      times: ['08:00', '13:30', '17:00'],
      intervalDays: 1,
      startDate: DateUtils.todayStr(),
      enabled: true,
      category: 'focus'
    },
    {
      id: 'alarm_2',
      label: 'Calisthenics Hypertrophy Reminder',
      times: ['17:30'],
      intervalDays: 2,
      startDate: DateUtils.todayStr(),
      enabled: true,
      category: 'fitness'
    },
    {
      id: 'alarm_3',
      label: 'Franklin Virtue Evening Reflection',
      times: ['21:45'],
      intervalDays: 1,
      startDate: DateUtils.todayStr(),
      enabled: true,
      category: 'virtue'
    }
  ];

  const [isAddModalOpen, setIsAddModalOpen] = useState(false);
  const [newLabel, setNewLabel] = useState('');
  const [newTimesStr, setNewTimesStr] = useState('08:00, 14:00');
  const [newInterval, setNewInterval] = useState(1);
  const [newTargetDate, setNewTargetDate] = useState('');
  const [newCategory, setNewCategory] = useState<'focus' | 'fitness' | 'health' | 'virtue' | 'general'>('focus');

  const handleToggleAlarm = (id: string) => {
    soundManager.playChime('click');
    const updated = alarms.map(a => (a.id === id ? { ...a, enabled: !a.enabled } : a));
    setState(prev => ({
      ...prev,
      multiDayAlarms: updated
    }));
    showToast('Alarm schedule toggled');
  };

  const handleDeleteAlarm = (id: string) => {
    soundManager.playChime('click');
    const updated = alarms.filter(a => a.id !== id);
    setState(prev => ({
      ...prev,
      multiDayAlarms: updated
    }));
    showToast('Alarm removed');
  };

  const handleCreateAlarm = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newLabel.trim()) return;

    const times = newTimesStr
      .split(',')
      .map(t => t.trim())
      .filter(t => /^\d{1,2}:\d{2}$/.test(t))
      .map(t => (t.length === 4 ? `0${t}` : t));

    const newAlarm: MultiDayAlarm = {
      id: 'mda_' + Date.now(),
      label: newLabel.trim(),
      times: times.length > 0 ? times : ['09:00'],
      intervalDays: Math.max(1, newInterval),
      startDate: DateUtils.todayStr(),
      targetDate: newTargetDate || undefined,
      enabled: true,
      category: newCategory
    };

    const updated = [...alarms, newAlarm];
    setState(prev => ({
      ...prev,
      multiDayAlarms: updated
    }));

    setIsAddModalOpen(false);
    setNewLabel('');
    setNewTimesStr('08:00, 14:00');
    setNewTargetDate('');
    soundManager.playChime('success');
    showToast(`Created alarm: ${newAlarm.label}`);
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
              Multiple alerts per day, multi-day interval gaps (every 2/3 days), and targeted deadlines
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

      {/* Alarms List */}
      <div className="space-y-2.5">
        {alarms.map(alarm => (
          <div
            key={alarm.id}
            className={`p-3 rounded-2xl border transition-all flex items-center justify-between gap-3 ${
              alarm.enabled
                ? 'bg-[#181E1B] border-[#384A41] text-[#F4F7F4] light:bg-[#FAFAF8] light:border-[#E5E3DA] light:text-[#1C221E]'
                : 'bg-[#141816] border-[#2B3530] opacity-50'
            }`}
          >
            <div className="flex items-center gap-3">
              <button
                onClick={() => handleToggleAlarm(alarm.id)}
                className={`w-9 h-9 rounded-xl flex items-center justify-center border transition-all ${
                  alarm.enabled
                    ? 'bg-[#3D7D62]/30 border-[#3D7D62] text-[#34D399]'
                    : 'bg-[#242D29] border-[#384A41] text-[#859A90]'
                }`}
              >
                <Bell className="w-4 h-4" />
              </button>

              <div>
                <div className="text-xs font-bold">{alarm.label}</div>
                <div className="flex flex-wrap items-center gap-2 mt-0.5 text-[10px] text-[#859A90]">
                  <span className="flex items-center gap-1 font-mono text-[#E5A93C]">
                    <Clock className="w-3 h-3" />
                    {alarm.times.join(' • ')}
                  </span>
                  <span>•</span>
                  <span>
                    {alarm.intervalDays === 1 ? 'Every Day' : `Every ${alarm.intervalDays} Days`}
                  </span>
                  {alarm.targetDate && (
                    <>
                      <span>•</span>
                      <span className="text-rose-400">Until {alarm.targetDate}</span>
                    </>
                  )}
                </div>
              </div>
            </div>

            <div className="flex items-center gap-2">
              <input
                type="checkbox"
                checked={alarm.enabled}
                onChange={() => handleToggleAlarm(alarm.id)}
                className="w-4 h-4 accent-[#3D7D62] cursor-pointer"
              />
              <button
                onClick={() => handleDeleteAlarm(alarm.id)}
                className="p-1.5 rounded-lg text-[#859A90] hover:text-rose-400 transition-all"
                title="Delete alarm"
              >
                <Trash2 className="w-3.5 h-3.5" />
              </button>
            </div>
          </div>
        ))}
      </div>

      {/* Add Alarm Modal */}
      {isAddModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/80">
          <form
            onSubmit={handleCreateAlarm}
            className="w-full max-w-md rounded-3xl bg-[#1B211E] border border-[#384A41] p-5 flex flex-col gap-3 shadow-2xl light:bg-white light:border-[#E5E3DA]"
          >
            <div className="flex items-center justify-between pb-2 border-b border-[#384A41]/60">
              <h4 className="text-sm font-bold text-[#F4F7F4] light:text-[#1C221E]">
                Configure Multi-Day Alarm Schedule
              </h4>
              <button
                type="button"
                onClick={() => setIsAddModalOpen(false)}
                className="text-[#859A90] hover:text-white"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <div>
              <label className="text-[10px] font-bold text-[#859A90] uppercase">Label / Task Name</label>
              <input
                type="text"
                value={newLabel}
                onChange={e => setNewLabel(e.target.value)}
                placeholder="e.g. Calisthenics Pushups Session"
                className="w-full mt-1 p-2.5 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] outline-hidden focus:border-[#3D7D62] light:bg-[#F7F6F2] light:text-[#1C221E]"
              />
            </div>

            <div>
              <label className="text-[10px] font-bold text-[#859A90] uppercase">
                Alert Times (comma-separated HH:MM)
              </label>
              <input
                type="text"
                value={newTimesStr}
                onChange={e => setNewTimesStr(e.target.value)}
                placeholder="07:30, 13:00, 19:30"
                className="w-full mt-1 p-2.5 rounded-xl bg-[#242D29] border border-[#384A41] text-xs font-mono text-[#F4F7F4] outline-hidden focus:border-[#3D7D62] light:bg-[#F7F6F2] light:text-[#1C221E]"
              />
            </div>

            <div className="grid grid-cols-2 gap-2">
              <div>
                <label className="text-[10px] font-bold text-[#859A90] uppercase">Repeat Interval</label>
                <select
                  value={newInterval}
                  onChange={e => setNewInterval(parseInt(e.target.value, 10))}
                  className="w-full mt-1 p-2 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] outline-hidden light:bg-[#F7F6F2] light:text-[#1C221E]"
                >
                  <option value={1}>Every Day (Daily)</option>
                  <option value={2}>Every 2 Days (Alternate)</option>
                  <option value={3}>Every 3 Days</option>
                  <option value={7}>Weekly (Every 7 Days)</option>
                </select>
              </div>

              <div>
                <label className="text-[10px] font-bold text-[#859A90] uppercase">Target Future Date</label>
                <input
                  type="date"
                  value={newTargetDate}
                  onChange={e => setNewTargetDate(e.target.value)}
                  className="w-full mt-1 p-2 rounded-xl bg-[#242D29] border border-[#384A41] text-xs text-[#F4F7F4] outline-hidden light:bg-[#F7F6F2] light:text-[#1C221E]"
                />
              </div>
            </div>

            <div className="flex items-center justify-end gap-2 pt-2 border-t border-[#384A41]/60">
              <button
                type="button"
                onClick={() => setIsAddModalOpen(false)}
                className="px-3 py-1.5 rounded-xl text-xs font-bold text-[#859A90]"
              >
                Cancel
              </button>
              <button
                type="submit"
                disabled={!newLabel.trim()}
                className="px-4 py-2 rounded-xl bg-[#3D7D62] text-white text-xs font-bold disabled:opacity-40"
              >
                Save Alarm
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
