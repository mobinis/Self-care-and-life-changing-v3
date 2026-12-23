import type { MoneyTabId } from '../../types';

export type MoneyPrimarySectionId = 'overview' | 'ledger' | 'ventures' | 'learn';

export type MoneyLedgerSubsectionId = 'transactions' | 'accounts' | 'budgets' | 'commitments';

export interface MoneyPrimaryNavItem {
  id: MoneyPrimarySectionId;
  label: string;
  shortLabel: string;
  defaultTab: MoneyTabId;
  description: string;
}

export interface MoneySecondaryNavItem {
  id: MoneyTabId;
  label: string;
  shortLabel: string;
  description: string;
}

export const MONEY_PRIMARY_SECTIONS: MoneyPrimaryNavItem[] = [
  {
    id: 'overview',
    label: 'Overview',
    shortLabel: 'Overview',
    defaultTab: 'overview',
    description: 'Personal vs business health, cash summaries & next action',
  },
  {
    id: 'ledger',
    label: 'Ledger',
    shortLabel: 'Ledger',
    defaultTab: 'ledger',
    description: 'Transactions, accounts, budgets & recurring bills',
  },
  {
    id: 'ventures',
    label: 'Ventures',
    shortLabel: 'Ventures',
    defaultTab: 'ventures',
    description: 'Active ventures, evidence validation & model playbooks',
  },
  {
    id: 'learn',
    label: 'Learn & Tools',
    shortLabel: 'Learn & Tools',
    defaultTab: 'learn',
    description: 'Lessons, programmes & financial planning tools (not records)',
  },
];

export const MONEY_VENTURES_SECONDARY_TABS: MoneySecondaryNavItem[] = [
  {
    id: 'ventures',
    label: 'Active & Pipeline',
    shortLabel: 'Active & Pipeline',
    description: 'Your tracked ventures, validation evidence, leads & deliveries',
  },
  {
    id: 'models',
    label: 'Business Models',
    shortLabel: 'Business Models',
    description: 'Compare 10 model playbooks before committing time or cash',
  },
];

export const MONEY_LEARN_SECONDARY_TABS: MoneySecondaryNavItem[] = [
  {
    id: 'learn',
    label: 'Lessons',
    shortLabel: 'Lessons',
    description: '7-track curriculum & applied comprehension checks',
  },
  {
    id: 'programs',
    label: 'Programmes',
    shortLabel: 'Programmes',
    description: 'Guided multi-week execution pathways & retros',
  },
  {
    id: 'tools',
    label: 'Plan & Tools',
    shortLabel: 'Plan & Tools',
    description: 'Runway baseline, unit economics, forecast & bias checks',
  },
];

export const MONEY_LEDGER_SUBSECTIONS: Array<{
  id: MoneyLedgerSubsectionId;
  label: string;
  description: string;
}> = [
  {
    id: 'transactions',
    label: 'Transactions',
    description: 'Log, edit & filter settled or expected entries',
  },
  {
    id: 'accounts',
    label: 'Accounts',
    description: 'Bank, cash, wallet, asset & liability balances',
  },
  {
    id: 'budgets',
    label: 'Budgets',
    description: 'Monthly spending caps separated by scope & currency',
  },
  {
    id: 'commitments',
    label: 'Commitments',
    description: 'Recurring bills & retainers with explicit due logging',
  },
];

export function resolveMoneyPrimarySection(activeTab: MoneyTabId | string | undefined): MoneyPrimarySectionId {
  switch (activeTab) {
    case 'ledger':
      return 'ledger';
    case 'ventures':
    case 'models':
      return 'ventures';
    case 'learn':
    case 'programs':
    case 'tools':
      return 'learn';
    case 'overview':
    default:
      return 'overview';
  }
}

export function getMoneySecondaryTabs(section: MoneyPrimarySectionId): MoneySecondaryNavItem[] {
  if (section === 'ventures') return MONEY_VENTURES_SECONDARY_TABS;
  if (section === 'learn') return MONEY_LEARN_SECONDARY_TABS;
  return [];
}

export function getMoneySecondaryHeaderLabel(section: MoneyPrimarySectionId): string | null {
  if (section === 'ventures') return 'Ventures & Models';
  if (section === 'learn') return 'Education & Planning (separate from ledger)';
  return null;
}

export function normalizeMoneyActiveTab(tab: string | undefined): MoneyTabId {
  switch (tab) {
    case 'overview':
    case 'ledger':
    case 'ventures':
    case 'models':
    case 'learn':
    case 'programs':
    case 'tools':
      return tab;
    default:
      return 'overview';
  }
}

export function getMoneyPrimarySectionForTabRestore(
  tab: string | undefined
): { activeTab: MoneyTabId; primarySection: MoneyPrimarySectionId } {
  const activeTab = normalizeMoneyActiveTab(tab);
  return {
    activeTab,
    primarySection: resolveMoneyPrimarySection(activeTab),
  };
}
