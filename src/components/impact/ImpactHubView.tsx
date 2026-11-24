import React, { useState } from 'react';
import { useApp } from '../../context/AppContext';
import {
  RelationshipContact,
  ContactChannel
} from '../../types';
import {
  Heart,
  Plus,
  Users,
  Sparkles,
  Star,
  Trash2,
  Edit2,
  CheckCircle2,
  AlertTriangle,
  Phone,
  MessageSquare,
  Coffee,
  Mail,
  Compass,
  Search,
  Flame,
  Sprout,
  Globe,
  Award
} from 'lucide-react';
import { soundManager } from '../../utils/soundHaptics';
import { DateUtils } from '../../utils/dateUtils';
import { ImpactDeedModal } from './ImpactDeedModal';
import { RelationshipContactModal } from './RelationshipContactModal';

export const ImpactHubView: React.FC = () => {
  const {
    state,
    deleteImpactDeed,
    deleteRelationshipContact,
    logRelationshipCheckIn
  } = useApp();

  const [activeSubTab, setActiveSubTab] = useState<'relationships' | 'deeds'>('relationships');
  const [isDeedModalOpen, setIsDeedModalOpen] = useState(false);
  const [isContactModalOpen, setIsContactModalOpen] = useState(false);
  const [editingContact, setEditingContact] = useState<RelationshipContact | null>(null);
  const [quickDeedContactId, setQuickDeedContactId] = useState<string | undefined>(undefined);

  const [contactFilter, setContactFilter] = useState<'all' | 'overdue' | 'favorites' | 'family' | 'friends'>('all');
  const [deedCategoryFilter, setDeedCategoryFilter] = useState<string>('all');
  const [searchQuery, setSearchQuery] = useState('');

  const [confirmDeleteContactId, setConfirmDeleteContactId] = useState<string | null>(null);
  const [confirmDeleteDeedId, setConfirmDeleteDeedId] = useState<string | null>(null);

  const today = DateUtils.todayStr();

  const deeds = state.impactDeeds || [];
  const contacts = state.relationshipContacts || [];

  const todayDeeds = deeds.filter(d => d.date === today);
  const totalDeedsCount = deeds.length;

  const totalRatingsSum = deeds.reduce((sum, d) => sum + (d.impactRating || 3), 0);
  const totalCheckInsSum = contacts.reduce((sum, c) => sum + (c.totalCheckIns || 0), 0);
  const altruismScore = totalDeedsCount * 10 + totalRatingsSum * 5 + totalCheckInsSum * 3;

  const overdueContacts = contacts.filter(c => {
    const daysSince = DateUtils.daysBetween(c.lastCheckInDate, today);
    return daysSince > c.targetCadenceDays;
  });

  const uniqueActionDates = Array.from(new Set(deeds.map(d => d.date))).sort();
  let currentStreak = 0;
  let checkDate = today;
  if (!uniqueActionDates.includes(today)) {
    checkDate = DateUtils.daysAgoStr(1);
  }
  let checkIdx = 0;
  while (true) {
    const dStr = DateUtils.daysAgoStr(checkIdx + (checkDate === today ? 0 : 1));
    if (uniqueActionDates.includes(dStr)) {
      currentStreak++;
      checkIdx++;
    } else {
      break;
    }
  }

  const filteredContacts = contacts.filter(c => {
    const daysSince = DateUtils.daysBetween(c.lastCheckInDate, today);
    const isOverdue = daysSince > c.targetCadenceDays;

    if (contactFilter === 'overdue' && !isOverdue) return false;
    if (contactFilter === 'favorites' && !c.isFavorite) return false;
    if (contactFilter === 'family' && c.relationshipType !== 'family') return false;
    if (contactFilter === 'friends' && c.relationshipType !== 'friend') return false;

    if (searchQuery.trim()) {
      const q = searchQuery.toLowerCase();
      return (
        c.name.toLowerCase().includes(q) ||
        (c.notes && c.notes.toLowerCase().includes(q)) ||
        c.relationshipType.toLowerCase().includes(q)
      );
    }
    return true;
  });

  const filteredDeeds = deeds.filter(d => {
    if (deedCategoryFilter !== 'all' && d.category !== deedCategoryFilter) return false;
    if (searchQuery.trim() && activeSubTab === 'deeds') {
      const q = searchQuery.toLowerCase();
      return (
        d.title.toLowerCase().includes(q) ||
        (d.recipientName && d.recipientName.toLowerCase().includes(q)) ||
        (d.notes && d.notes.toLowerCase().includes(q))
      );
    }
    return true;
  });

  const handleOpenAddContact = () => {
    soundManager.playChime('click');
    setEditingContact(null);
    setIsContactModalOpen(true);
  };

  const handleOpenEditContact = (c: RelationshipContact) => {
    soundManager.playChime('click');
    setEditingContact(c);
    setIsContactModalOpen(true);
  };

  const handleOpenLogDeedForContact = (c: RelationshipContact) => {
    soundManager.playChime('click');
    setQuickDeedContactId(c.id);
    setIsDeedModalOpen(true);
  };

  const handleQuickCheckIn = (c: RelationshipContact, channel?: ContactChannel) => {
    logRelationshipCheckIn(c.id, undefined, channel || c.preferredChannel);
  };

  const getChannelIcon = (ch?: ContactChannel) => {
    switch (ch) {
      case 'call':
        return <Phone className="w-3.5 h-3.5" />;
      case 'text':
        return <MessageSquare className="w-3.5 h-3.5" />;
      case 'coffee':
        return <Coffee className="w-3.5 h-3.5" />;
      case 'letter':
        return <Mail className="w-3.5 h-3.5" />;
      case 'in_person':
        return <Users className="w-3.5 h-3.5" />;
      default:
        return <Phone className="w-3.5 h-3.5" />;
    }
  };

  const getCategoryMeta = (cat: string) => {
    switch (cat) {
      case 'kindness_other':
        return {
          label: 'Others',
          icon: <Users className="w-4 h-4 text-[var(--good)]" />,
          badgeClass: 'text-[var(--good)] border-[var(--good)]'
        };
      case 'kindness_self':
        return {
          label: 'Self',
          icon: <Sprout className="w-4 h-4 text-[var(--info)]" />,
          badgeClass: 'text-[var(--info)] border-[var(--info)]'
        };
      case 'gratitude_expression':
        return {
          label: 'Gratitude',
          icon: <Mail className="w-4 h-4 text-[var(--warn)]" />,
          badgeClass: 'text-[var(--warn)] border-[var(--warn)]'
        };
      case 'mentorship_help':
        return {
          label: 'Mentorship',
          icon: <Compass className="w-4 h-4 text-[var(--ember)]" />,
          badgeClass: 'text-[var(--ember)] border-[var(--ember)]'
        };
      case 'community_service':
        return {
          label: 'Community',
          icon: <Globe className="w-4 h-4 text-[var(--good)]" />,
          badgeClass: 'text-[var(--good)] border-[var(--good)]'
        };
      default:
        return {
          label: 'Deed',
          icon: <Sparkles className="w-4 h-4 text-[var(--text-muted)]" />,
          badgeClass: 'text-[var(--text-muted)] border-[var(--border-subtle)]'
        };
    }
  };

  const kindnessTarget = state.measurableTargets.find(
    t => t.id === 'target_kindness' || t.category === 'impact'
  );

  return (
    <div className="flex flex-col gap-4">
      {/* 1. TOP KPI DASHBOARD TILES */}
      <div className="grid grid-cols-2 sm:grid-cols-4 gap-2.5">
        <div className="p-3.5 rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] flex flex-col justify-between">
          <div className="flex items-center justify-between">
            <span className="text-[10px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
              Deeds Logged
            </span>
            <Sprout className="w-4 h-4 text-[var(--good)]" />
          </div>
          <div className="flex items-baseline gap-1.5 mt-1 tabular-nums">
            <span className="text-xl font-semibold text-[var(--text-primary)] font-mono">
              {totalDeedsCount}
            </span>
            <span className="text-[11px] text-[var(--good)] font-semibold">
              ({todayDeeds.length} today)
            </span>
          </div>
        </div>

        <div className="p-3.5 rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] flex flex-col justify-between">
          <div className="flex items-center justify-between">
            <span className="text-[10px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
              Impact Points
            </span>
            <Sparkles className="w-4 h-4 text-[var(--warn)]" />
          </div>
          <div className="flex items-baseline gap-1.5 mt-1 tabular-nums">
            <span className="text-xl font-semibold text-[var(--warn)] font-mono">
              {altruismScore}
            </span>
            <span className="text-[11px] text-[var(--text-muted)]">pts</span>
          </div>
        </div>

        <div className="p-3.5 rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] flex flex-col justify-between">
          <div className="flex items-center justify-between">
            <span className="text-[10px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
              Cadence Status
            </span>
            {overdueContacts.length > 0 ? (
              <AlertTriangle className="w-4 h-4 text-[var(--warn)]" />
            ) : (
              <CheckCircle2 className="w-4 h-4 text-[var(--good)]" />
            )}
          </div>
          <div className="flex items-baseline gap-1.5 mt-1 tabular-nums">
            <span
              className={`text-xl font-semibold font-mono ${
                overdueContacts.length > 0 ? 'text-[var(--warn)]' : 'text-[var(--good)]'
              }`}
            >
              {overdueContacts.length > 0 ? `${overdueContacts.length} Due` : 'Up to Date'}
            </span>
            <span className="text-[11px] text-[var(--text-muted)]">
              ({contacts.length} total)
            </span>
          </div>
        </div>

        <div className="p-3.5 rounded-2xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] flex flex-col justify-between">
          <div className="flex items-center justify-between">
            <span className="text-[10px] font-semibold text-[var(--text-muted)] uppercase tracking-wider">
              Active Days
            </span>
            <Flame className="w-4 h-4 text-[var(--ember)]" />
          </div>
          <div className="flex items-baseline gap-1.5 mt-1 tabular-nums">
            <span className="text-xl font-semibold text-[var(--good)] font-mono">
              {currentStreak}d
            </span>
            <span className="text-[11px] text-[var(--text-muted)]">consecutive</span>
          </div>
        </div>
      </div>

      {/* 2. OVERDUE TOUCHPOINT BANNER */}
      {overdueContacts.length > 0 && (
        <div className="p-4 rounded-3xl bg-[var(--bg-surface)] border border-[var(--warn)] text-[var(--text-primary)] flex flex-col sm:flex-row items-start sm:items-center justify-between gap-3">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-2xl bg-[var(--bg-raised)] border border-[var(--warn)] text-[var(--warn)] flex items-center justify-center shrink-0">
              <Mail className="w-5 h-5" />
            </div>
            <div>
              <h4 className="text-xs font-semibold tabular-nums">
                {overdueContacts.length} Touchpoint{overdueContacts.length > 1 ? 's' : ''} Due to Connect
              </h4>
              <p className="text-[11px] text-[var(--text-muted)] mt-0.5">
                {overdueContacts
                  .map(c => `${c.name} (${DateUtils.daysBetween(c.lastCheckInDate, today)}d ago)`)
                  .join(', ')}
              </p>
            </div>
          </div>

          <div className="flex items-center gap-2 self-end sm:self-center shrink-0">
            <button
              type="button"
              onClick={() => handleQuickCheckIn(overdueContacts[0])}
              className="min-h-[44px] px-4 rounded-xl bg-[var(--warn)] hover:opacity-90 text-black text-xs font-semibold transition-opacity flex items-center gap-1.5"
            >
              {getChannelIcon(overdueContacts[0].preferredChannel)}
              <span>Check In with {overdueContacts[0].name.split(' ')[0]}</span>
            </button>
          </div>
        </div>
      )}

      {/* 3. PROGRESSION TARGET CARD FOR KINDNESS */}
      {kindnessTarget && (
        <div className="p-4 rounded-3xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] flex flex-col gap-2.5">
          <div className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-2.5 min-w-0">
              <span className="text-xl shrink-0">{kindnessTarget.icon || '🌱'}</span>
              <div className="min-w-0">
                <h4 className="text-xs font-semibold text-[var(--text-primary)] truncate">
                  {kindnessTarget.title}
                </h4>
                <p className="text-[11px] text-[var(--text-muted)] truncate">
                  {kindnessTarget.description}
                </p>
              </div>
            </div>

            <div className="text-right shrink-0">
              <span className="text-xs font-semibold font-mono tabular-nums text-[var(--good)]">
                {kindnessTarget.currentProgress} / {kindnessTarget.targetValue} {kindnessTarget.unit}
              </span>
            </div>
          </div>

          <div className="w-full h-2 rounded-full bg-[var(--bg-canvas)] overflow-hidden">
            <div
              className="h-full bg-[var(--primary)] transition-all duration-300 rounded-full"
              style={{
                width: `${Math.min(
                  100,
                  (kindnessTarget.currentProgress / (kindnessTarget.targetValue || 1)) * 100
                )}%`
              }}
            />
          </div>
        </div>
      )}

      {/* 4. ACTIONS & VIEW TOGGLE BAR */}
      <div className="flex flex-col sm:flex-row items-stretch sm:items-center justify-between gap-2.5">
        <div className="flex items-center p-1 rounded-2xl bg-[var(--bg-canvas)] border border-[var(--border-subtle)] gap-1">
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setActiveSubTab('relationships');
            }}
            className={`flex-1 sm:flex-none min-h-[44px] px-4 rounded-xl text-xs font-semibold transition-colors flex items-center justify-center gap-1.5 tabular-nums ${
              activeSubTab === 'relationships'
                ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                : 'text-[var(--text-muted)] hover:text-[var(--text-primary)]'
            }`}
          >
            <Users className="w-3.5 h-3.5" />
            <span>Contacts ({contacts.length})</span>
          </button>

          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setActiveSubTab('deeds');
            }}
            className={`flex-1 sm:flex-none min-h-[44px] px-4 rounded-xl text-xs font-semibold transition-colors flex items-center justify-center gap-1.5 tabular-nums ${
              activeSubTab === 'deeds'
                ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                : 'text-[var(--text-muted)] hover:text-[var(--text-primary)]'
            }`}
          >
            <Heart className="w-3.5 h-3.5" />
            <span>Impact Ledger ({deeds.length})</span>
          </button>
        </div>

        <div className="flex items-center gap-2">
          {activeSubTab === 'relationships' ? (
            <button
              type="button"
              onClick={handleOpenAddContact}
              className="flex-1 sm:flex-none min-h-[44px] px-4 rounded-xl bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] text-xs font-semibold transition-opacity flex items-center justify-center gap-1.5"
            >
              <Plus className="w-3.5 h-3.5" />
              <span>Add Contact</span>
            </button>
          ) : (
            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setQuickDeedContactId(undefined);
                setIsDeedModalOpen(true);
              }}
              className="flex-1 sm:flex-none min-h-[44px] px-4 rounded-xl bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] text-xs font-semibold transition-opacity flex items-center justify-center gap-1.5"
            >
              <Plus className="w-3.5 h-3.5" />
              <span>Record Action</span>
            </button>
          )}

          {activeSubTab === 'relationships' && (
            <button
              type="button"
              onClick={() => {
                soundManager.playChime('click');
                setQuickDeedContactId(undefined);
                setIsDeedModalOpen(true);
              }}
              className="min-h-[44px] px-3.5 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] hover:border-[var(--primary)] text-[var(--good)] text-xs font-semibold transition-colors flex items-center gap-1.5"
            >
              <Heart className="w-3.5 h-3.5 text-[var(--warn)]" />
              <span className="hidden sm:inline">Record Deed</span>
            </button>
          )}
        </div>
      </div>

      {/* 5. FILTER CHIPS & SEARCH */}
      <div className="flex flex-col sm:flex-row items-stretch sm:items-center justify-between gap-2">
        {activeSubTab === 'relationships' ? (
          <div className="flex items-center gap-1.5 overflow-x-auto pb-1">
            {[
              { id: 'all', label: 'All Contacts' },
              { id: 'overdue', label: 'Overdue' },
              { id: 'favorites', label: 'Pinned' },
              { id: 'family', label: 'Family' },
              { id: 'friends', label: 'Friends' }
            ].map(f => (
              <button
                key={f.id}
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setContactFilter(f.id as typeof contactFilter);
                }}
                className={`min-h-[44px] px-3.5 rounded-xl text-xs font-semibold border shrink-0 transition-colors ${
                  contactFilter === f.id
                    ? 'bg-[var(--bg-raised)] border-[var(--good)] text-[var(--good)]'
                    : 'bg-[var(--bg-surface)] border-[var(--border-subtle)] text-[var(--text-muted)] hover:text-[var(--text-primary)]'
                }`}
              >
                {f.label}
              </button>
            ))}
          </div>
        ) : (
          <div className="flex items-center gap-1.5 overflow-x-auto pb-1">
            {[
              { id: 'all', label: 'All Deeds' },
              { id: 'kindness_other', label: 'Others' },
              { id: 'gratitude_expression', label: 'Gratitude' },
              { id: 'mentorship_help', label: 'Mentorship' },
              { id: 'community_service', label: 'Community' },
              { id: 'kindness_self', label: 'Self' }
            ].map(cat => (
              <button
                key={cat.id}
                type="button"
                onClick={() => {
                  soundManager.playChime('click');
                  setDeedCategoryFilter(cat.id);
                }}
                className={`min-h-[44px] px-3.5 rounded-xl text-xs font-semibold border shrink-0 transition-colors ${
                  deedCategoryFilter === cat.id
                    ? 'bg-[var(--bg-raised)] border-[var(--good)] text-[var(--good)]'
                    : 'bg-[var(--bg-surface)] border-[var(--border-subtle)] text-[var(--text-muted)] hover:text-[var(--text-primary)]'
                }`}
              >
                {cat.label}
              </button>
            ))}
          </div>
        )}

        <div className="relative w-full sm:w-60">
          <Search className="w-3.5 h-3.5 text-[var(--text-muted)] absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
          <input
            type="text"
            value={searchQuery}
            onChange={e => setSearchQuery(e.target.value)}
            placeholder={activeSubTab === 'relationships' ? 'Search contacts...' : 'Search deeds...'}
            className="w-full min-h-[44px] pl-9 pr-3 rounded-xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] text-xs text-[var(--text-primary)] placeholder:text-[var(--text-muted)] focus:border-[var(--primary)] focus:outline-hidden"
          />
        </div>
      </div>

      {/* 6. MAIN CONTENT */}
      {activeSubTab === 'relationships' ? (
        filteredContacts.length === 0 ? (
          <div className="p-8 rounded-3xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] text-center flex flex-col items-center gap-2">
            <Users className="w-8 h-8 text-[var(--text-muted)]" />
            <h4 className="text-sm font-semibold text-[var(--text-primary)]">
              No contacts matching filter
            </h4>
            <p className="text-xs text-[var(--text-muted)] max-w-sm">
              Add friends, family, mentors, or colleagues to keep meaningful relationships steady.
            </p>
            <button
              type="button"
              onClick={handleOpenAddContact}
              className="mt-2 min-h-[44px] px-4 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold"
            >
              + Add First Contact
            </button>
          </div>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
            {filteredContacts.map(contact => {
              const daysSince = DateUtils.daysBetween(contact.lastCheckInDate, today);
              const isOverdue = daysSince > contact.targetCadenceDays;
              const daysRemaining = contact.targetCadenceDays - daysSince;
              const isConfirming = confirmDeleteContactId === contact.id;

              return (
                <div
                  key={contact.id}
                  className={`p-4 rounded-3xl bg-[var(--bg-surface)] border flex flex-col justify-between gap-3 transition-colors ${
                    isOverdue
                      ? 'border-[var(--warn)]'
                      : 'border-[var(--border-subtle)] hover:border-[var(--primary)]'
                  }`}
                >
                  <div className="flex items-start justify-between gap-2">
                    <div className="flex items-center gap-3 min-w-0">
                      <div className="w-11 h-11 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] flex items-center justify-center text-xl shrink-0">
                        {contact.avatarEmoji || '✨'}
                      </div>
                      <div className="min-w-0">
                        <div className="flex items-center gap-1.5">
                          <h4 className="text-xs font-semibold text-[var(--text-primary)] truncate">
                            {contact.name}
                          </h4>
                          {contact.isFavorite && (
                            <Star className="w-3.5 h-3.5 text-[var(--warn)] fill-[var(--warn)] shrink-0" />
                          )}
                        </div>
                        <div className="flex items-center gap-1.5 mt-0.5 tabular-nums">
                          <span className="text-[10px] px-1.5 py-0.5 rounded-md bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-[var(--text-muted)] uppercase font-semibold tracking-wider">
                            {contact.relationshipType}
                          </span>
                          <span className="text-[11px] text-[var(--text-muted)]">
                            Cadence: {contact.targetCadenceDays}d
                          </span>
                        </div>
                      </div>
                    </div>

                    <div className="flex items-center gap-1 shrink-0">
                      {isConfirming ? (
                        <div className="flex items-center gap-1">
                          <button
                            type="button"
                            onClick={() => {
                              deleteRelationshipContact(contact.id);
                              setConfirmDeleteContactId(null);
                            }}
                            className="min-h-[44px] px-2.5 rounded-xl bg-[var(--danger)] text-white text-xs font-semibold"
                          >
                            Remove
                          </button>
                          <button
                            type="button"
                            onClick={() => setConfirmDeleteContactId(null)}
                            className="min-h-[44px] px-2.5 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-[var(--text-muted)] text-xs font-semibold"
                          >
                            Cancel
                          </button>
                        </div>
                      ) : (
                        <>
                          <button
                            type="button"
                            onClick={() => handleOpenEditContact(contact)}
                            aria-label={`Edit ${contact.name}`}
                            className="min-w-[44px] min-h-[44px] rounded-xl flex items-center justify-center text-[var(--text-muted)] hover:text-[var(--text-primary)] hover:bg-[var(--bg-raised)] transition-colors"
                          >
                            <Edit2 className="w-4 h-4" />
                          </button>
                          <button
                            type="button"
                            onClick={() => setConfirmDeleteContactId(contact.id)}
                            aria-label={`Remove ${contact.name}`}
                            className="min-w-[44px] min-h-[44px] rounded-xl flex items-center justify-center text-[var(--text-muted)] hover:text-[var(--danger)] hover:bg-[var(--bg-raised)] transition-colors"
                          >
                            <Trash2 className="w-4 h-4" />
                          </button>
                        </>
                      )}
                    </div>
                  </div>

                  {/* Cadence Indicator */}
                  <div className="p-2.5 rounded-2xl bg-[var(--bg-canvas)] border border-[var(--border-subtle)] flex items-center justify-between text-xs gap-2 tabular-nums">
                    <div>
                      {isOverdue ? (
                        <div className="flex items-center gap-1 text-[var(--warn)] font-semibold text-[11px]">
                          <AlertTriangle className="w-3.5 h-3.5 shrink-0" />
                          <span>Overdue by {daysSince - contact.targetCadenceDays}d</span>
                        </div>
                      ) : (
                        <div className="flex items-center gap-1 text-[var(--good)] font-semibold text-[11px]">
                          <CheckCircle2 className="w-3.5 h-3.5 shrink-0" />
                          <span>
                            Connected ({daysRemaining === 0 ? 'Due today' : `${daysRemaining}d left`})
                          </span>
                        </div>
                      )}
                    </div>

                    <span className="text-[11px] text-[var(--text-muted)] font-mono shrink-0">
                      Last: {daysSince === 0 ? 'Today' : `${daysSince}d ago`}
                    </span>
                  </div>

                  {contact.notes && (
                    <p className="text-[11px] text-[var(--text-muted)] line-clamp-2 italic">
                      &ldquo;{contact.notes}&rdquo;
                    </p>
                  )}

                  <div className="pt-2 border-t border-[var(--border-subtle)] flex items-center justify-between gap-2 flex-wrap">
                    <span className="text-[11px] text-[var(--text-muted)] font-mono tabular-nums">
                      {contact.totalCheckIns || 0} touchpoints
                    </span>

                    <div className="flex items-center gap-1.5">
                      <button
                        type="button"
                        onClick={() => handleOpenLogDeedForContact(contact)}
                        className="min-h-[44px] px-3 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] hover:border-[var(--primary)] text-[var(--text-muted)] hover:text-[var(--text-primary)] text-xs font-semibold transition-colors flex items-center gap-1.5"
                      >
                        <Heart className="w-3.5 h-3.5 text-[var(--warn)]" />
                        <span>Log Deed</span>
                      </button>

                      <button
                        type="button"
                        onClick={() => handleQuickCheckIn(contact)}
                        className="min-h-[44px] px-3.5 rounded-xl bg-[var(--primary)] hover:opacity-90 text-[var(--on-primary)] text-xs font-semibold transition-opacity flex items-center gap-1.5"
                      >
                        {getChannelIcon(contact.preferredChannel)}
                        <span>Touchpoint</span>
                      </button>
                    </div>
                  </div>
                </div>
              );
            })}
          </div>
        )
      ) : filteredDeeds.length === 0 ? (
        <div className="p-8 rounded-3xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] text-center flex flex-col items-center gap-2">
          <Sprout className="w-8 h-8 text-[var(--good)]" />
          <h4 className="text-sm font-semibold text-[var(--text-primary)]">
            No impact deeds recorded
          </h4>
          <p className="text-xs text-[var(--text-muted)] max-w-sm">
            Track acts of kindness, mentorship moments, expressions of gratitude, or self-care.
          </p>
          <button
            type="button"
            onClick={() => {
              soundManager.playChime('click');
              setQuickDeedContactId(undefined);
              setIsDeedModalOpen(true);
            }}
            className="mt-2 min-h-[44px] px-4 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] text-xs font-semibold"
          >
            + Record Meaningful Action
          </button>
        </div>
      ) : (
        <div className="flex flex-col gap-2.5">
          {filteredDeeds.map(deed => {
            const meta = getCategoryMeta(deed.category);
            const isConfirming = confirmDeleteDeedId === deed.id;

            return (
              <div
                key={deed.id}
                className="p-4 rounded-3xl bg-[var(--bg-surface)] border border-[var(--border-subtle)] flex flex-col gap-2.5"
              >
                <div className="flex items-start justify-between gap-2 flex-wrap">
                  <div className="flex items-start gap-3 min-w-0">
                    <div className="w-9 h-9 rounded-2xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] flex items-center justify-center shrink-0 mt-0.5">
                      {meta.icon}
                    </div>

                    <div className="flex flex-col min-w-0">
                      <div className="flex items-center gap-2 flex-wrap">
                        <h4 className="text-xs font-semibold text-[var(--text-primary)]">
                          {deed.title}
                        </h4>
                        <span
                          className={`text-[10px] px-2 py-0.5 rounded-md border bg-[var(--bg-raised)] font-semibold uppercase ${meta.badgeClass}`}
                        >
                          {meta.label}
                        </span>
                      </div>

                      <div className="flex items-center gap-2 mt-0.5 text-[11px] text-[var(--text-muted)] tabular-nums">
                        {deed.recipientName && (
                          <span>
                            Recipient: <strong className="text-[var(--text-primary)]">{deed.recipientName}</strong>
                          </span>
                        )}
                        {deed.recipientName && <span>•</span>}
                        <span className="font-mono">{deed.date}</span>
                      </div>
                    </div>
                  </div>

                  <div className="flex items-center gap-2 shrink-0">
                    <div className="flex items-center gap-0.5" aria-label={`Impact rating ${deed.impactRating} out of 5`}>
                      {[1, 2, 3, 4, 5].map(star => (
                        <Star
                          key={star}
                          className={`w-3.5 h-3.5 ${
                            star <= deed.impactRating
                              ? 'text-[var(--warn)] fill-[var(--warn)]'
                              : 'text-[var(--border-subtle)]'
                          }`}
                        />
                      ))}
                    </div>

                    {isConfirming ? (
                      <div className="flex items-center gap-1">
                        <button
                          type="button"
                          onClick={() => {
                            deleteImpactDeed(deed.id);
                            setConfirmDeleteDeedId(null);
                          }}
                          className="min-h-[44px] px-2.5 rounded-xl bg-[var(--danger)] text-white text-xs font-semibold"
                        >
                          Delete
                        </button>
                        <button
                          type="button"
                          onClick={() => setConfirmDeleteDeedId(null)}
                          className="min-h-[44px] px-2.5 rounded-xl bg-[var(--bg-raised)] border border-[var(--border-subtle)] text-[var(--text-muted)] text-xs font-semibold"
                        >
                          Cancel
                        </button>
                      </div>
                    ) : (
                      <button
                        type="button"
                        onClick={() => setConfirmDeleteDeedId(deed.id)}
                        aria-label={`Delete ${deed.title}`}
                        className="min-w-[44px] min-h-[44px] rounded-xl flex items-center justify-center text-[var(--text-muted)] hover:text-[var(--danger)] hover:bg-[var(--bg-raised)] transition-colors"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    )}
                  </div>
                </div>

                {deed.notes && (
                  <p className="text-xs text-[var(--text-muted)] bg-[var(--bg-canvas)] p-2.5 rounded-xl border border-[var(--border-subtle)] whitespace-pre-line">
                    {deed.notes}
                  </p>
                )}

                <div className="flex items-center justify-between text-[11px] pt-2 border-t border-[var(--border-subtle)] tabular-nums">
                  <div className="flex items-center gap-2.5">
                    <span className="text-[var(--good)] font-mono font-semibold">
                      +{deed.xpEarned || 20} XP
                    </span>
                    <span className="text-[var(--warn)] font-mono font-semibold flex items-center gap-1">
                      <Award className="w-3 h-3" />
                      <span>+{deed.coinsEarned || 1}</span>
                    </span>
                  </div>

                  <span className="text-[var(--text-muted)] uppercase font-semibold tracking-wider">
                    Role: {deed.recipientType}
                  </span>
                </div>
              </div>
            );
          })}
        </div>
      )}

      {/* Modals */}
      {isDeedModalOpen && (
        <ImpactDeedModal
          isOpen={true}
          onClose={() => {
            setIsDeedModalOpen(false);
            setQuickDeedContactId(undefined);
          }}
          initialContactId={quickDeedContactId}
        />
      )}

      {isContactModalOpen && (
        <RelationshipContactModal
          isOpen={true}
          onClose={() => {
            setIsContactModalOpen(false);
            setEditingContact(null);
          }}
          contactToEdit={editingContact}
        />
      )}
    </div>
  );
};
