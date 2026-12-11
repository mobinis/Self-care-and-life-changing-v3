import {
  ALLOWED_PLUGIN_CAPABILITIES,
  APPROVED_PLUGIN_SLOTS,
  createHostCompatibilityProfile,
  isExplicitlyDeniedCapability,
  NODE_DEFAULT_CAPABILITIES,
  PLUGIN_NODE_TYPE_LABELS,
  quotasForTier,
  TIER3_CONTRIBUTION_SLOTS,
  TIER3_PLUGIN_CAPABILITIES,
  TIER4_PLUGIN_CAPABILITIES,
  type BuilderComponentDef,
  type BuilderDropPlacement,
  type BuilderOperationAvailability,
  type BuilderOutlineOp,
  type DeleteImpactReport,
  type EditorDraftDocument,
  type EditorMutationResult,
  type HostCompatibilityProfile,
  type PluginDocument,
  type PluginEditorSession,
  type PluginInstanceState,
  type PluginManifest,
  type PluginNodeDef,
  type PluginNodeTypeId,
  type PluginPaletteCategory,
  type PluginPaletteItem,
  type PluginSimulationPresetId,
  type PluginSimulationReport,
  type PluginSlotId,
  type PluginStarterTemplate,
  type PluginValidationIssue,
  type PluginVariableDef,
} from './pluginSchema';
import {
  BUILTIN_AUDIO_PACK,
  BUILTIN_FONT_PACKS,
  BUILTIN_MOTION_PACKS,
  BUILTIN_THEME_PACKS,
  BUILTIN_WATCH_DIAL_CATALOG,
} from './pluginAppearanceEngine';
import { executePluginNodeAction, renderPluginDocument } from './pluginInterpreter';
import { validatePluginEntries } from './pluginValidator';
import {
  encodeUtf8,
  readPluginZipAsync,
  sha256Hex,
  writeDeterministicPluginZip,
} from './pluginZip';

export const PALETTE_CATEGORIES: PluginPaletteCategory[] = [
  'All',
  'Display',
  'Forms & Storage',
  'Logic',
  'Tier-2 Hubs',
];

export const PALETTE_ITEMS: PluginPaletteItem[] = [
  {
    id: 'pal_card',
    category: 'Display',
    title: 'Summary Card',
    description: 'Display read-only offline guidance using semantic theme tokens.',
    nodeType: 'card',
    defaultTitle: 'Offline Note Card',
    defaultBody: 'Plugin-owned offline display.',
    capabilityRequired: 'plugin.metadata',
  },
  {
    id: 'pal_container',
    category: 'Display',
    title: 'Section Container',
    description: 'Visual group container accepting nested child blocks cleanly.',
    nodeType: 'container',
    defaultTitle: 'Section Group',
    defaultBody: 'Grouped offline blocks.',
    capabilityRequired: null,
  },
  {
    id: 'pal_form',
    category: 'Forms & Storage',
    title: 'Check-In Form',
    description: 'Structured form writing to isolated plugin storage only.',
    nodeType: 'form',
    defaultTitle: 'Daily Check-In',
    defaultBody: 'Saved locally in plugin storage only.',
    defaultActionLabel: 'Save Check-In',
    capabilityRequired: 'plugin.storage',
    defaultCollection: 'checkins',
  },
  {
    id: 'pal_list',
    category: 'Forms & Storage',
    title: 'Recent Records List',
    description: 'Display plugin-owned records with confirmed deletion.',
    nodeType: 'record_list',
    defaultTitle: 'Recent Check-Ins',
    defaultBody: 'Plugin-owned records only.',
    capabilityRequired: 'plugin.storage',
    defaultCollection: 'checkins',
  },
  {
    id: 'pal_delete',
    category: 'Forms & Storage',
    title: 'Confirmed Delete Action',
    description: "Delete a selected record strictly inside this plugin's storage.",
    nodeType: 'delete_record',
    defaultTitle: 'Delete Selected Entry',
    defaultBody: 'Requires explicit confirmation.',
    defaultActionLabel: 'Delete Entry',
    capabilityRequired: 'plugin.storage',
    defaultCollection: 'checkins',
  },
  {
    id: 'pal_var_set',
    category: 'Logic',
    title: 'Set Local Variable',
    description: 'Update a declared typed variable offline.',
    nodeType: 'variable_set',
    defaultTitle: 'Update Variable',
    defaultBody: 'Updates local variable deterministically.',
    defaultActionLabel: 'Apply',
    capabilityRequired: 'plugin.localComputation',
  },
  {
    id: 'pal_confirm',
    category: 'Logic',
    title: 'Confirmation Step',
    description: 'Explicit user confirmation or cancellation branch.',
    nodeType: 'confirmation',
    defaultTitle: 'Confirm Choice',
    defaultBody: 'Proceed only on explicit tap.',
    defaultActionLabel: 'Confirm',
    capabilityRequired: 'plugin.localComputation',
  },
  {
    id: 'pal_nav_route',
    category: 'Tier-2 Hubs',
    title: 'Navigate Route',
    description: 'Switch between plugin-owned sub-screens inside approved.plugin.detail.',
    nodeType: 'navigate_route',
    defaultTitle: 'Open Sub-Screen',
    defaultBody: 'Stays strictly inside host plugin slot.',
    defaultActionLabel: 'Open Screen',
    capabilityRequired: 'plugin.localComputation',
  },
  {
    id: 'pal_search',
    category: 'Tier-2 Hubs',
    title: 'Search & Filter Bar',
    description: 'Offline keyword, tag, PARA, draft, favorite, and archive search.',
    nodeType: 'search_bar',
    defaultTitle: 'Search Records',
    defaultBody: 'Searches isolated plugin records offline.',
    defaultActionLabel: 'Search',
    capabilityRequired: 'plugin.storage',
    defaultCollection: 'notes',
  },
  {
    id: 'pal_timer',
    category: 'Tier-2 Hubs',
    title: 'Bounded UI Countdown',
    description: 'In-memory 1-30 min UI countdown timer (zero alarms/FGS/notifications).',
    nodeType: 'timer_countdown',
    defaultTitle: 'Focus Countdown',
    defaultBody: 'Bounded in-memory UI timer only.',
    defaultActionLabel: 'Start 5-Min Timer',
    capabilityRequired: 'plugin.localComputation',
  },
  {
    id: 'pal_distill',
    category: 'Tier-2 Hubs',
    title: 'Rule-Based Distiller',
    description: '9-step deterministic offline rule extraction (no AI used).',
    nodeType: 'distill_note',
    defaultTitle: 'Distill Note (Rule-Based)',
    defaultBody: 'Deterministic rule-based local extraction — no AI used',
    defaultActionLabel: 'Distill Note',
    capabilityRequired: 'plugin.localComputation',
    defaultCollection: 'distillations',
  },
  {
    id: 'pal_wikilinks',
    category: 'Tier-2 Hubs',
    title: 'WikiLink & Backlinks Index',
    description: 'Offline [[WikiLink]] graph, backlinks, and safe dangling note creation.',
    nodeType: 'wikilink_index',
    defaultTitle: 'WikiLinks & Backlinks',
    defaultBody: 'Indexed deterministically from isolated plugin notes.',
    defaultActionLabel: 'Create Linked Note',
    capabilityRequired: 'plugin.storage',
    defaultCollection: 'notes',
  },
];

export function createDefaultDraft(
  draftId: string = 'draft_calm',
  pluginId: string = 'org.cairn.daily-calm-checkin',
  displayName: string = 'Daily Calm Check-in'
): EditorDraftDocument {
  return {
    draftId,
    pluginId,
    displayName,
    description: 'An optional short offline check-in stored in plugin-owned data.',
    version: '1.0.0',
    tier: 1,
    targetSlots: ['approved.plugin.detail'],
    requestedCapabilities: [
      'plugin.metadata',
      'plugin.storage',
      'plugin.themeTokens',
      'plugin.localComputation',
    ],
    document: {
      schemaVersion: 1,
      variables: [
        {
          key: 'state',
          label: 'How things feel',
          type: 'enum',
          defaultValue: '',
          required: true,
          enumOptions: ['calm', 'mixed', 'strained'],
          maxLength: null,
          minNumber: null,
          maxNumber: null,
        },
        {
          key: 'note',
          label: 'Optional note (max 280 characters)',
          type: 'text',
          defaultValue: '',
          required: false,
          enumOptions: [],
          maxLength: 280,
          minNumber: null,
          maxNumber: null,
        },
      ],
      nodes: [
        {
          nodeId: 'card_header',
          type: 'card',
          title: 'Daily Calm Check-in',
          body: "Select calm, mixed, or strained and optionally add a brief offline note. Stored only inside this plugin's private namespace.",
          orderIndex: 0,
          themeToken: 'primary',
          actionLabel: '',
          capabilityRequired: 'plugin.metadata',
          recordCollection: null,
          requiresConfirmation: false,
          confirmationPrompt: '',
          emptyStateMessage: 'No saved entries yet.',
          fields: [],
          accessibilityLabel: 'Daily Calm Check-in overview card',
          minTouchTargetDp: 48,
        },
        {
          nodeId: 'form_checkin',
          type: 'form',
          title: 'New Check-in',
          body: 'Saved locally in plugin storage.',
          orderIndex: 1,
          themeToken: 'surface',
          actionLabel: 'Save Check-in',
          capabilityRequired: 'plugin.storage',
          recordCollection: 'checkins',
          requiresConfirmation: false,
          fields: [
            {
              fieldId: 'field_state',
              label: 'Current state',
              targetVariable: 'state',
              valueType: 'enum',
              required: true,
              enumOptions: ['calm', 'mixed', 'strained'],
              maxLength: null,
              placeholder: '',
              accessibilityHint: 'Choose calm, mixed, or strained',
            },
            {
              fieldId: 'field_note',
              label: 'Optional note',
              targetVariable: 'note',
              valueType: 'text',
              required: false,
              enumOptions: [],
              maxLength: 280,
              placeholder: 'Optional note (up to 280 characters)',
              accessibilityHint: 'Optional short note of up to 280 Unicode characters',
            },
          ],
          accessibilityLabel: 'Daily Calm Check-in input form',
          minTouchTargetDp: 48,
        },
        {
          nodeId: 'list_recent',
          type: 'record_list',
          title: 'Recent Check-ins',
          body: 'Stored only inside org.cairn.daily-calm-checkin.',
          orderIndex: 2,
          themeToken: 'surfaceVariant',
          capabilityRequired: 'plugin.storage',
          recordCollection: 'checkins',
          emptyStateMessage:
            'No check-ins recorded yet. Choose calm, mixed, or strained above to add one.',
          accessibilityLabel: 'Recent plugin-owned check-ins',
          minTouchTargetDp: 48,
        },
        {
          nodeId: 'delete_checkin',
          type: 'delete_record',
          title: 'Delete Check-in',
          body: 'Remove one selected plugin check-in record after confirmation.',
          orderIndex: 3,
          themeToken: 'error',
          actionLabel: 'Delete Record',
          capabilityRequired: 'plugin.storage',
          recordCollection: 'checkins',
          requiresConfirmation: true,
          confirmationPrompt:
            'Delete this check-in from plugin storage? This cannot be undone.',
          accessibilityLabel: 'Delete plugin-owned check-in record',
          minTouchTargetDp: 48,
        },
      ],
      connections: [
        {
          edgeId: 'edge_header_to_form',
          fromNodeId: 'card_header',
          fromPort: 'out',
          toNodeId: 'form_checkin',
          toPort: 'in',
          dataType: 'text',
        },
      ],
    },
    updatedAtEpochMs: Date.now(),
  };
}

function createPsychoCyberneticsDraft(): EditorDraftDocument {
  return {
    draftId: 'tpl_psycho_cybernetics',
    pluginId: 'org.cairn.psycho-cybernetics',
    displayName: 'Psycho-Cybernetics',
    description:
      'Reflective self-image audit, Theater of the Mind rehearsal, and Success Log inspired by Maxwell Maltz (non-clinical reflection only).',
    version: '1.0.0',
    tier: 2,
    targetSlots: ['approved.plugin.detail'],
    requestedCapabilities: [
      'plugin.metadata',
      'plugin.storage',
      'plugin.themeTokens',
      'plugin.localComputation',
    ],
    document: {
      schemaVersion: 1,
      routes: [
        { routeId: 'overview', title: 'Overview', description: 'Non-clinical disclaimer & hub navigation' },
        { routeId: 'belief_audit', title: 'Belief Audit', description: 'Separate observable facts from opinion and optional reframe' },
        { routeId: 'theater_of_mind', title: 'Theater of the Mind', description: '4-step guided mental rehearsal + bounded countdown' },
        { routeId: 'success_log', title: 'Success Log', description: 'Track wins and Course-Correction adjustments' },
      ],
      collections: [
        { collectionId: 'beliefs', title: 'Self-Image Beliefs', searchableFields: ['belief', 'evidence_facts', 'assumptions_opinion', 'reframe_optional'] },
        { collectionId: 'theater_sessions', title: 'Mental Rehearsal Sessions', searchableFields: ['step_1_cue', 'step_2_sensory', 'step_4_reflection'] },
        { collectionId: 'success_logs', title: 'Success & Course-Correction Log', searchableFields: ['success_win', 'trigger', 'automatic_response', 'objective_observation', 'next_small_adjustment'] },
      ],
      variables: [
        { key: 'belief', label: 'Self-image belief to examine', type: 'text', defaultValue: '', required: true, maxLength: 400 },
        { key: 'evidence_facts', label: 'Observable facts (what a camera would see)', type: 'text', defaultValue: '', required: true, maxLength: 1_000 },
        { key: 'assumptions_opinion', label: 'Unverified assumptions or opinion', type: 'text', defaultValue: '', required: true, maxLength: 1_000 },
        { key: 'reframe_optional', label: 'Optional grounded reframe', type: 'text', defaultValue: '', required: false, maxLength: 600 },
        { key: 'step_1_cue', label: 'Step 1: Physical relaxation cue', type: 'text', defaultValue: '', required: true, maxLength: 400 },
        { key: 'step_2_sensory', label: 'Step 2: Calm sensory rehearsal detail', type: 'text', defaultValue: '', required: true, maxLength: 800 },
        { key: 'step_3_action', label: 'Step 3: Intended steady response', type: 'text', defaultValue: '', required: true, maxLength: 600 },
        { key: 'step_4_reflection', label: 'Step 4: Post-session reflection', type: 'text', defaultValue: '', required: false, maxLength: 800 },
        { key: 'success_win', label: 'Completed win or steady follow-through', type: 'text', defaultValue: '', required: true, maxLength: 400 },
        { key: 'trigger', label: 'Trigger situation', type: 'text', defaultValue: '', required: true, maxLength: 400 },
        { key: 'automatic_response', label: 'Automatic habit response', type: 'text', defaultValue: '', required: true, maxLength: 400 },
        { key: 'objective_observation', label: 'Objective observation (no judgment)', type: 'text', defaultValue: '', required: true, maxLength: 600 },
        { key: 'next_small_adjustment', label: 'Next small adjustment', type: 'text', defaultValue: '', required: true, maxLength: 500 },
        { key: 'tags', label: 'Comma-separated tags (optional)', type: 'text', defaultValue: '', required: false, maxLength: 120 },
      ],
      nodes: [
        {
          nodeId: 'card_pc_disclaimer',
          routeId: 'overview',
          type: 'card',
          title: 'Reflective Practice Notice (Non-Clinical)',
          body: "Inspired by Maxwell Maltz's Psycho-Cybernetics. This offline workspace is a self-guided reflective exercise only — it is not medical care, therapy, psychological diagnosis, or treatment.",
          orderIndex: 0,
          themeToken: 'primary',
          capabilityRequired: 'plugin.metadata',
          accessibilityLabel: 'Non-clinical reflection disclaimer',
        },
        {
          nodeId: 'nav_pc_belief',
          routeId: 'overview',
          type: 'navigate_route',
          title: 'Self-Image Belief Audit',
          body: 'Separate observable facts from opinion and draft an optional grounded reframe.',
          orderIndex: 1,
          themeToken: 'surface',
          actionLabel: 'Open Belief Audit',
          targetRouteId: 'belief_audit',
          capabilityRequired: 'plugin.localComputation',
        },
        {
          nodeId: 'nav_pc_theater',
          routeId: 'overview',
          type: 'navigate_route',
          title: 'Theater of the Mind (Guided)',
          body: '4-step sensory rehearsal with bounded 5-minute countdown and post-session reflection.',
          orderIndex: 2,
          themeToken: 'surfaceVariant',
          actionLabel: 'Open Mental Rehearsal',
          targetRouteId: 'theater_of_mind',
          capabilityRequired: 'plugin.localComputation',
        },
        {
          nodeId: 'nav_pc_success',
          routeId: 'overview',
          type: 'navigate_route',
          title: 'Success Log & Course Correction',
          body: 'Record wins and step through trigger -> response -> observation -> next small adjustment.',
          orderIndex: 3,
          themeToken: 'surface',
          actionLabel: 'Open Success Log',
          targetRouteId: 'success_log',
          capabilityRequired: 'plugin.localComputation',
        },
        {
          nodeId: 'form_belief_audit',
          routeId: 'belief_audit',
          type: 'form',
          title: 'Self-Image Belief Audit',
          body: 'Write the belief, separate objective facts from assumptions/opinion, and add an optional reframe.',
          orderIndex: 4,
          themeToken: 'surface',
          actionLabel: 'Save Belief Audit',
          capabilityRequired: 'plugin.storage',
          recordCollection: 'beliefs',
          fields: [
            { fieldId: 'f_pc_belief', label: 'Belief under review', targetVariable: 'belief', valueType: 'text', required: true, maxLength: 400, placeholder: 'e.g. I always freeze on hard tasks' },
            { fieldId: 'f_pc_facts', label: 'Observable Facts (objective evidence)', targetVariable: 'evidence_facts', valueType: 'text', required: true, maxLength: 1_000, placeholder: 'e.g. Completed 3 small sprints this week' },
            { fieldId: 'f_pc_opinion', label: 'Assumptions / Opinion', targetVariable: 'assumptions_opinion', valueType: 'text', required: true, maxLength: 1_000, placeholder: 'e.g. Discomfort means inability' },
            { fieldId: 'f_pc_reframe', label: 'Optional Balanced Reframe', targetVariable: 'reframe_optional', valueType: 'text', required: false, maxLength: 600, placeholder: 'e.g. Pausing before starting is trainable' },
            { fieldId: 'f_pc_belief_tags', label: 'Tags', targetVariable: 'tags', valueType: 'text', required: false, maxLength: 120, placeholder: 'self-image, focus' },
          ],
        },
        {
          nodeId: 'list_beliefs',
          routeId: 'belief_audit',
          type: 'record_list',
          title: 'Saved Belief Audits',
          body: 'Stored privately inside org.cairn.psycho-cybernetics.',
          orderIndex: 5,
          themeToken: 'surfaceVariant',
          capabilityRequired: 'plugin.storage',
          recordCollection: 'beliefs',
          emptyStateMessage: 'No belief audits recorded yet.',
        },
        {
          nodeId: 'del_belief',
          routeId: 'belief_audit',
          type: 'delete_record',
          title: 'Delete Belief Audit',
          body: 'Remove selected audit from isolated storage.',
          orderIndex: 6,
          themeToken: 'error',
          actionLabel: 'Delete Audit',
          capabilityRequired: 'plugin.storage',
          recordCollection: 'beliefs',
          requiresConfirmation: true,
          confirmationPrompt: 'Remove this belief audit from plugin storage?',
        },
        {
          nodeId: 'timer_theater',
          routeId: 'theater_of_mind',
          type: 'timer_countdown',
          title: 'Guided Rehearsal Countdown (5 min UI timer)',
          body: 'Optional calm visual timer (in-memory UI only — never schedules system alarms).',
          orderIndex: 7,
          themeToken: 'secondary',
          timerMinutes: 5,
          capabilityRequired: 'plugin.localComputation',
        },
        {
          nodeId: 'form_theater',
          routeId: 'theater_of_mind',
          type: 'form',
          title: 'Theater of the Mind — 4-Step Practice',
          body: 'Follow steps 1 through 4 calmly and save your post-session reflection.',
          orderIndex: 8,
          themeToken: 'surface',
          actionLabel: 'Save Rehearsal Session',
          capabilityRequired: 'plugin.storage',
          recordCollection: 'theater_sessions',
          fields: [
            { fieldId: 'f_th_1', label: 'Step 1: Relaxation cue (shoulders/breath)', targetVariable: 'step_1_cue', valueType: 'text', required: true, maxLength: 400, placeholder: 'Unclench jaw, slow exhale' },
            { fieldId: 'f_th_2', label: 'Step 2: Sensory rehearsal detail', targetVariable: 'step_2_sensory', valueType: 'text', required: true, maxLength: 800, placeholder: 'See workspace clearly, calm posture' },
            { fieldId: 'f_th_3', label: 'Step 3: Intended steady action', targetVariable: 'step_3_action', valueType: 'text', required: true, maxLength: 600, placeholder: 'Open first file for 10 calm minutes' },
            { fieldId: 'f_th_4', label: 'Step 4: Post-session reflection', targetVariable: 'step_4_reflection', valueType: 'text', required: false, maxLength: 800, placeholder: 'Noticed less resistance' },
          ],
        },
        {
          nodeId: 'list_theater',
          routeId: 'theater_of_mind',
          type: 'record_list',
          title: 'Recent Rehearsal Sessions',
          body: 'Plugin-owned session logs.',
          orderIndex: 9,
          themeToken: 'surfaceVariant',
          capabilityRequired: 'plugin.storage',
          recordCollection: 'theater_sessions',
          emptyStateMessage: 'No rehearsal sessions saved yet.',
        },
        {
          nodeId: 'form_success_log',
          routeId: 'success_log',
          type: 'form',
          title: 'Success Log & Course-Correction Loop',
          body: 'Log a win and trace: Trigger -> Automatic Response -> Objective Observation -> Next Small Adjustment.',
          orderIndex: 10,
          themeToken: 'surface',
          actionLabel: 'Save Course Correction',
          capabilityRequired: 'plugin.storage',
          recordCollection: 'success_logs',
          fields: [
            { fieldId: 'f_sl_win', label: 'Success / Steady Moment', targetVariable: 'success_win', valueType: 'text', required: true, maxLength: 400, placeholder: 'Stayed with single task 20m' },
            { fieldId: 'f_sl_trig', label: 'Trigger', targetVariable: 'trigger', valueType: 'text', required: true, maxLength: 400, placeholder: 'Felt rushed at 2pm' },
            { fieldId: 'f_sl_auto', label: 'Automatic Response', targetVariable: 'automatic_response', valueType: 'text', required: true, maxLength: 400, placeholder: 'Reached for phone' },
            { fieldId: 'f_sl_obs', label: 'Objective Observation', targetVariable: 'objective_observation', valueType: 'text', required: true, maxLength: 600, placeholder: 'Needed a 2-min break between blocks' },
            { fieldId: 'f_sl_adj', label: 'Next Small Adjustment', targetVariable: 'next_small_adjustment', valueType: 'text', required: true, maxLength: 500, placeholder: 'Put phone outside reach before starting' },
          ],
        },
        {
          nodeId: 'search_success',
          routeId: 'success_log',
          type: 'search_bar',
          title: 'Filter Success Log',
          body: 'Offline local search across saved course-correction entries.',
          orderIndex: 11,
          themeToken: 'surfaceVariant',
          recordCollection: 'success_logs',
          capabilityRequired: 'plugin.storage',
        },
        {
          nodeId: 'list_success_log',
          routeId: 'success_log',
          type: 'record_list',
          title: 'Success & Adjustment History',
          body: 'Saved course-correction entries.',
          orderIndex: 12,
          themeToken: 'surfaceVariant',
          capabilityRequired: 'plugin.storage',
          recordCollection: 'success_logs',
          emptyStateMessage: 'No course-correction logs saved yet.',
        },
        {
          nodeId: 'del_success',
          routeId: 'success_log',
          type: 'delete_record',
          title: 'Delete Success Log Entry',
          body: 'Confirm before deleting entry.',
          orderIndex: 13,
          themeToken: 'error',
          actionLabel: 'Delete Entry',
          capabilityRequired: 'plugin.storage',
          recordCollection: 'success_logs',
          requiresConfirmation: true,
          confirmationPrompt: 'Delete this success log entry from plugin storage?',
        },
      ],
      connections: [],
    },
    updatedAtEpochMs: Date.now(),
  };
}

function createSecondBrainDraft(): EditorDraftDocument {
  return {
    draftId: 'tpl_second_brain',
    pluginId: 'org.cairn.second-brain',
    displayName: 'Second Brain Notes',
    description:
      'Daily scratchpad, atomic notes with [[WikiLink]] backlinks & PARA tags, deterministic 9-step rule distillation, and offline local search.',
    version: '1.0.0',
    tier: 2,
    targetSlots: ['approved.plugin.detail'],
    requestedCapabilities: [
      'plugin.metadata',
      'plugin.storage',
      'plugin.themeTokens',
      'plugin.localComputation',
    ],
    document: {
      schemaVersion: 1,
      routes: [
        { routeId: 'scratchpad', title: 'Scratchpad', description: 'Quick daily capture and links to atomic notes' },
        { routeId: 'notes', title: 'Atomic Notes', description: 'PARA notes with offline [[WikiLink]] parsing, backlinks, and dangling-link creation' },
        { routeId: 'distill', title: 'Rule Distill', description: 'Deterministic 9-step rule-based extraction (no AI used)' },
        { routeId: 'search', title: 'Search & PARA', description: 'Offline local full-text, PARA, tag, draft, and favorite filter' },
      ],
      collections: [
        { collectionId: 'scratchpad', title: 'Daily Scratchpad', searchableFields: ['scratch_text'] },
        { collectionId: 'notes', title: 'Atomic Notes', searchableFields: ['title', 'para_category', 'body', 'tags'] },
        { collectionId: 'distillations', title: 'Rule-Based Distillations', searchableFields: ['source_text', 'distilled_summary'] },
      ],
      variables: [
        { key: 'scratch_text', label: 'Quick daily capture', type: 'text', defaultValue: '', required: true, maxLength: 2_000 },
        { key: 'title', label: 'Atomic note title', type: 'text', defaultValue: '', required: true, maxLength: 120 },
        { key: 'para_category', label: 'PARA category', type: 'enum', defaultValue: 'Project', required: true, enumOptions: ['Project', 'Area', 'Resource', 'Archive'] },
        { key: 'body', label: 'Note content (supports [[WikiLink]] syntax)', type: 'text', defaultValue: '', required: true, maxLength: 8_000 },
        { key: 'tags', label: 'Tags (comma-separated)', type: 'text', defaultValue: '', required: false, maxLength: 200 },
        { key: 'is_draft', label: 'Save as draft', type: 'boolean', defaultValue: 'false', required: false },
        { key: 'distill_input', label: 'Source text to distill offline', type: 'text', defaultValue: '', required: false, maxLength: 8_000 },
      ],
      nodes: [
        {
          nodeId: 'card_sb_home',
          routeId: 'scratchpad',
          type: 'card',
          title: 'Second Brain Workspace (Zettelkasten & PARA)',
          body: 'Capture fast thoughts here, link concepts with [[Note Title]] inside Atomic Notes, and organize by Project, Area, Resource, or Archive — 100% offline.',
          orderIndex: 0,
          themeToken: 'primary',
          capabilityRequired: 'plugin.metadata',
        },
        {
          nodeId: 'form_scratchpad',
          routeId: 'scratchpad',
          type: 'form',
          title: 'Daily Scratchpad',
          body: 'Quick fleeting notes saved in isolated plugin storage.',
          orderIndex: 1,
          themeToken: 'surface',
          actionLabel: 'Capture Thought',
          capabilityRequired: 'plugin.storage',
          recordCollection: 'scratchpad',
          fields: [
            { fieldId: 'f_sb_scratch', label: 'Fleeting note', targetVariable: 'scratch_text', valueType: 'text', required: true, maxLength: 2_000, placeholder: 'Idea, quote, or [[Topic]] to revisit later' },
          ],
        },
        {
          nodeId: 'list_scratchpad',
          routeId: 'scratchpad',
          type: 'record_list',
          title: 'Recent Scratchpad Captures',
          body: 'Fleeting notes saved locally.',
          orderIndex: 2,
          themeToken: 'surfaceVariant',
          capabilityRequired: 'plugin.storage',
          recordCollection: 'scratchpad',
          emptyStateMessage: 'Scratchpad is empty.',
        },
        {
          nodeId: 'form_atomic_note',
          routeId: 'notes',
          type: 'form',
          title: 'Atomic Note Capture (PARA + [[WikiLink]])',
          body: 'Link existing or new ideas with [[Target Note]]. Safe text rendering prevents markup/formula injection.',
          orderIndex: 3,
          themeToken: 'surface',
          actionLabel: 'Save Atomic Note',
          capabilityRequired: 'plugin.storage',
          recordCollection: 'notes',
          fields: [
            { fieldId: 'f_sb_title', label: 'Note title', targetVariable: 'title', valueType: 'text', required: true, maxLength: 120, placeholder: 'e.g. Zettelkasten Method' },
            { fieldId: 'f_sb_para', label: 'PARA tag', targetVariable: 'para_category', valueType: 'enum', required: true, enumOptions: ['Project', 'Area', 'Resource', 'Archive'] },
            { fieldId: 'f_sb_body', label: 'Body (use [[Title]] links)', targetVariable: 'body', valueType: 'text', required: true, maxLength: 8_000, placeholder: 'Explain one atomic idea and connect [[Related Note]]' },
            { fieldId: 'f_sb_tags', label: 'Additional tags', targetVariable: 'tags', valueType: 'text', required: false, maxLength: 200, placeholder: 'pkm, synthesis' },
            { fieldId: 'f_sb_draft', label: 'Keep as Draft', targetVariable: 'is_draft', valueType: 'boolean', required: false },
          ],
        },
        {
          nodeId: 'wikilinks_notes',
          routeId: 'notes',
          type: 'wikilink_index',
          title: '[[WikiLink]] Backlinks & Dangling Links',
          body: 'Uncreated targets show a safe uncreated state. Tap Create Note to instantiate one cleanly.',
          orderIndex: 4,
          themeToken: 'secondary',
          recordCollection: 'notes',
          linkTargetCollection: 'notes',
          capabilityRequired: 'plugin.storage',
        },
        {
          nodeId: 'list_atomic_notes',
          routeId: 'notes',
          type: 'record_list',
          title: 'Atomic Notes Collection',
          body: 'Stored in isolated namespace.',
          orderIndex: 5,
          themeToken: 'surfaceVariant',
          capabilityRequired: 'plugin.storage',
          recordCollection: 'notes',
          emptyStateMessage: 'No atomic notes created yet.',
        },
        {
          nodeId: 'del_atomic_note',
          routeId: 'notes',
          type: 'delete_record',
          title: 'Delete Atomic Note',
          body: 'Remove an atomic note after confirmation.',
          orderIndex: 6,
          themeToken: 'error',
          actionLabel: 'Delete Note',
          capabilityRequired: 'plugin.storage',
          recordCollection: 'notes',
          requiresConfirmation: true,
          confirmationPrompt: 'Delete this atomic note from plugin storage?',
        },
        {
          nodeId: 'distill_notes',
          routeId: 'distill',
          type: 'distill_note',
          title: 'Note & Transcript Distillation (Rule-Based)',
          body: 'Deterministic 9-step rule-based local extraction — no AI used. Extracts headings, bullets, questions (?), fixed action prefixes, and [[WikiLinks]].',
          orderIndex: 7,
          themeToken: 'primary',
          actionLabel: 'Run 9-Step Rule Distillation',
          recordCollection: 'distillations',
          linkTargetCollection: 'notes',
          sourceNodeId: 'form_atomic_note',
          capabilityRequired: 'plugin.localComputation',
        },
        {
          nodeId: 'list_distillations',
          routeId: 'distill',
          type: 'record_list',
          title: 'Saved Distillations',
          body: 'Rule-based structured summaries.',
          orderIndex: 8,
          themeToken: 'surfaceVariant',
          capabilityRequired: 'plugin.storage',
          recordCollection: 'distillations',
          emptyStateMessage: 'No rule-based distillations saved yet.',
        },
        {
          nodeId: 'search_sb_all',
          routeId: 'search',
          type: 'search_bar',
          title: 'Local Search & PARA Filter',
          body: 'Filter notes by keyword, PARA category, tag, favorite, draft, or archive state.',
          orderIndex: 9,
          themeToken: 'surface',
          recordCollection: 'notes',
          capabilityRequired: 'plugin.storage',
        },
      ],
      connections: [],
    },
    updatedAtEpochMs: Date.now(),
  };
}

function createJournalHubDraft(): EditorDraftDocument {
  return {
    draftId: 'tpl_journal_hub',
    pluginId: 'org.cairn.journal-hub',
    displayName: 'Journal Hub',
    description:
      'Private multi-screen offline journal with entry templates, user-authored mood labels, drafts/tags/favorites, local search, and review prompts.',
    version: '1.0.0',
    tier: 2,
    targetSlots: ['approved.plugin.detail'],
    requestedCapabilities: [
      'plugin.metadata',
      'plugin.storage',
      'plugin.themeTokens',
      'plugin.localComputation',
    ],
    document: {
      schemaVersion: 1,
      routes: [
        { routeId: 'journal_home', title: 'Journal Home', description: 'Chronological entry feed, quick search, and sub-route links' },
        { routeId: 'new_entry', title: 'New Entry', description: 'Structured templates, user-authored mood label, tags, and draft/publish' },
        { routeId: 'search_prompts', title: 'Search & Prompts', description: 'Local filter + evening/weekly review prompts' },
        { routeId: 'privacy_archive', title: 'Privacy & Archive', description: 'Isolated quota disclosure, archive browse, and plugin-only export notes' },
      ],
      collections: [
        { collectionId: 'entries', title: 'Journal Entries', searchableFields: ['title', 'mood_label', 'template', 'body', 'tags'] },
      ],
      variables: [
        { key: 'template', label: 'Entry template', type: 'enum', defaultValue: 'Daily Reflection', required: true, enumOptions: ['Daily Reflection', 'Gratitude', 'Check-in', 'Freeform'] },
        { key: 'title', label: 'Entry title', type: 'text', defaultValue: '', required: true, maxLength: 120 },
        { key: 'mood_label', label: 'Mood label (user-authored, optional)', type: 'text', defaultValue: '', required: false, maxLength: 60 },
        { key: 'body', label: 'Journal entry', type: 'text', defaultValue: '', required: true, maxLength: 10_000 },
        { key: 'tags', label: 'Tags (comma-separated)', type: 'text', defaultValue: '', required: false, maxLength: 200 },
        { key: 'is_draft', label: 'Save as draft', type: 'boolean', defaultValue: 'false', required: false },
      ],
      nodes: [
        {
          nodeId: 'card_jh_home',
          routeId: 'journal_home',
          type: 'card',
          title: 'Private Offline Journal Hub',
          body: 'Entries stay strictly inside org.cairn.journal-hub isolated plugin storage. Never shared externally, never clinical diagnosis, and hidden when host PIN lock is active.',
          orderIndex: 0,
          themeToken: 'primary',
          capabilityRequired: 'plugin.metadata',
        },
        {
          nodeId: 'nav_jh_new',
          routeId: 'journal_home',
          type: 'navigate_route',
          title: 'Write a New Entry',
          body: 'Choose a structured template, add your own mood label, and save as draft or final entry.',
          orderIndex: 1,
          themeToken: 'secondary',
          actionLabel: 'Compose New Entry',
          targetRouteId: 'new_entry',
          capabilityRequired: 'plugin.localComputation',
        },
        {
          nodeId: 'search_jh_quick',
          routeId: 'journal_home',
          type: 'search_bar',
          title: 'Quick Entry Search & Filters',
          body: 'Search titles, body text, tags, favorites, or drafts offline.',
          orderIndex: 2,
          themeToken: 'surface',
          recordCollection: 'entries',
          capabilityRequired: 'plugin.storage',
        },
        {
          nodeId: 'list_jh_home',
          routeId: 'journal_home',
          type: 'record_list',
          title: 'Chronological Journal Feed',
          body: 'Entries stored privately.',
          orderIndex: 3,
          themeToken: 'surfaceVariant',
          capabilityRequired: 'plugin.storage',
          recordCollection: 'entries',
          emptyStateMessage: 'No journal entries yet. Tap Compose New Entry above to start privately.',
        },
        {
          nodeId: 'form_journal_entry',
          routeId: 'new_entry',
          type: 'form',
          title: 'Compose Journal Entry',
          body: 'Templates and user-authored mood labels stay private on this device.',
          orderIndex: 4,
          themeToken: 'surface',
          actionLabel: 'Save Entry',
          capabilityRequired: 'plugin.storage',
          recordCollection: 'entries',
          fields: [
            { fieldId: 'f_jh_tpl', label: 'Template', targetVariable: 'template', valueType: 'enum', required: true, enumOptions: ['Daily Reflection', 'Gratitude', 'Check-in', 'Freeform'] },
            { fieldId: 'f_jh_title', label: 'Entry title', targetVariable: 'title', valueType: 'text', required: true, maxLength: 120, placeholder: 'e.g. Evening decompression' },
            { fieldId: 'f_jh_mood', label: 'Your mood word (optional)', targetVariable: 'mood_label', valueType: 'text', required: false, maxLength: 60, placeholder: 'In your own words (e.g. steady, tired)' },
            { fieldId: 'f_jh_body', label: 'Journal text', targetVariable: 'body', valueType: 'text', required: true, maxLength: 10_000, placeholder: 'Write freely offline...' },
            { fieldId: 'f_jh_tags', label: 'Tags', targetVariable: 'tags', valueType: 'text', required: false, maxLength: 200, placeholder: 'evening, gratitude' },
            { fieldId: 'f_jh_draft', label: 'Save as Draft', targetVariable: 'is_draft', valueType: 'boolean', required: false },
          ],
        },
        {
          nodeId: 'del_journal_entry',
          routeId: 'new_entry',
          type: 'delete_record',
          title: 'Delete Journal Entry',
          body: 'Delete selected entry after confirmation.',
          orderIndex: 5,
          themeToken: 'error',
          actionLabel: 'Delete Entry',
          capabilityRequired: 'plugin.storage',
          recordCollection: 'entries',
          requiresConfirmation: true,
          confirmationPrompt: 'Permanently remove this journal entry from plugin storage?',
        },
        {
          nodeId: 'card_jh_prompts',
          routeId: 'search_prompts',
          type: 'card',
          title: 'Guided Review Prompts',
          body: '1) What felt grounding or worth repeating today?\n2) Where did friction show up, and what is one gentle adjustment?\n3) What open loop can wait until tomorrow?',
          orderIndex: 6,
          themeToken: 'primary',
          capabilityRequired: 'plugin.metadata',
        },
        {
          nodeId: 'search_jh_prompts',
          routeId: 'search_prompts',
          type: 'search_bar',
          title: 'Search Prompts & Entries',
          body: 'Search and filter favorites, drafts, tags, or archived notes.',
          orderIndex: 7,
          themeToken: 'surface',
          recordCollection: 'entries',
          capabilityRequired: 'plugin.storage',
        },
        {
          nodeId: 'card_jh_privacy',
          routeId: 'privacy_archive',
          type: 'card',
          title: 'Privacy, Quotas & Export Guide',
          body: '• Isolated storage only (2 MB Tier-2 quota) under cairn_plugins_v1/state/.\n• Excluded from Export Context AI markdown automatically.\n• Never written to host Room DB or Vault.\n• Use Plugins Manager -> Export Plugin Data JSON to back up journal entries.',
          orderIndex: 8,
          themeToken: 'surfaceVariant',
          capabilityRequired: 'plugin.metadata',
        },
        {
          nodeId: 'search_jh_archive',
          routeId: 'privacy_archive',
          type: 'search_bar',
          title: 'Browse All & Archived Entries',
          body: 'Toggle Include Archived below to inspect or unarchive older entries.',
          orderIndex: 9,
          themeToken: 'surface',
          recordCollection: 'entries',
          capabilityRequired: 'plugin.storage',
        },
      ],
      connections: [],
    },
    updatedAtEpochMs: Date.now(),
  };
}

export const STARTER_TEMPLATES: PluginStarterTemplate[] = [
  {
    id: 'tpl_daily_calm_checkin',
    title: 'Daily Calm Check-in',
    summary: 'Offline calm / mixed / strained check-in + optional 280-char note + recent list.',
    draft: createDefaultDraft('tpl_daily_calm_checkin', 'org.cairn.daily-calm-checkin', 'Daily Calm Check-in'),
  },
  {
    id: 'tpl_quiet_notes',
    title: 'Quiet Offline Note Pad',
    summary: 'Isolated plugin-owned note capture and record list.',
    draft: {
      draftId: 'tpl_quiet_notes',
      pluginId: 'org.cairn.custom.quiet-notes',
      displayName: 'Quiet Offline Notes',
      description: 'Offline plugin-owned reflection note list.',
      version: '1.0.0',
      tier: 1,
      targetSlots: ['approved.plugin.detail'],
      requestedCapabilities: ['plugin.metadata', 'plugin.storage', 'plugin.themeTokens', 'plugin.localComputation'],
      document: {
        schemaVersion: 1,
        variables: [
          { key: 'note', label: 'Short Note', type: 'text', defaultValue: '', required: true, maxLength: 280 },
        ],
        nodes: [
          {
            nodeId: 'card_intro',
            type: 'card',
            title: 'Quiet Notes',
            body: 'Offline plugin-owned scratchpad.',
            orderIndex: 0,
            themeToken: 'primary',
            capabilityRequired: 'plugin.metadata',
          },
          {
            nodeId: 'form_note',
            type: 'form',
            title: 'Capture Note',
            body: 'Saved inside plugin storage only.',
            orderIndex: 1,
            themeToken: 'surface',
            actionLabel: 'Save Note',
            capabilityRequired: 'plugin.storage',
            recordCollection: 'notes',
            fields: [
              { fieldId: 'f_note', label: 'Short Note', targetVariable: 'note', valueType: 'text', required: true, maxLength: 280, placeholder: 'One quiet thought' },
            ],
          },
          {
            nodeId: 'list_notes',
            type: 'record_list',
            title: 'Saved Notes',
            body: 'Plugin-owned records only.',
            orderIndex: 2,
            themeToken: 'surfaceVariant',
            capabilityRequired: 'plugin.storage',
            recordCollection: 'notes',
          },
        ],
        connections: [],
      },
      updatedAtEpochMs: Date.now(),
    },
  },
  {
    id: 'tpl_psycho_cybernetics',
    title: 'Psycho-Cybernetics (Tier 2)',
    summary: 'Non-clinical multi-screen reflective workspace: Belief Audit, Theater of the Mind timer, Success Log.',
    draft: createPsychoCyberneticsDraft(),
  },
  {
    id: 'tpl_second_brain',
    title: 'Second Brain Notes (Tier 2)',
    summary: 'Daily Scratchpad, Atomic Notes with [[WikiLink]] backlinks & PARA tags, 9-step Rule Distiller, Search.',
    draft: createSecondBrainDraft(),
  },
  {
    id: 'tpl_journal_hub',
    title: 'Journal Hub (Tier 2)',
    summary: 'Multi-screen private journal with entry templates, user-authored mood labels, drafts/tags/favorites & search.',
    draft: createJournalHubDraft(),
  },
  {
    id: 'tpl_today_pulse_card',
    title: 'Today Focus Pulse Card (Tier 3)',
    summary: 'Safe Home Card slot contribution showing redacted practice completion counts and next focus window.',
    draft: {
      draftId: 'tpl_today_pulse_card',
      pluginId: 'org.cairn.custom.today-pulse',
      displayName: 'Today Focus Pulse',
      description: 'Redacted daily rhythm summary card contributed cleanly into the Home slot.',
      version: '1.0.0',
      tier: 3,
      targetSlots: ['home.card', 'approved.plugin.detail'],
      requestedCapabilities: [
        'plugin.metadata',
        'plugin.themeTokens',
        'plugin.localComputation',
        'plugin.slot.contribute',
        'plugin.projection.todaySummary',
        'plugin.projection.timeBlockSummary',
      ],
      document: {
        schemaVersion: 1,
        variables: [],
        nodes: [
          {
            nodeId: 'pulse_card',
            type: 'card',
            title: 'Rhythm Pulse: {{host.today.completedCount}}/{{host.today.totalCount}} done',
            body: 'Energy mode: {{host.today.energyMode}} · Next block: {{host.timeblock.nextWindow}} · Planned: {{host.timeblock.plannedMinutes}} min.',
            orderIndex: 0,
            themeToken: 'secondary',
            capabilityRequired: 'plugin.metadata',
          },
        ],
        connections: [],
      },
      updatedAtEpochMs: Date.now(),
    },
  },
  {
    id: 'tpl_cedar_appearance_pack',
    title: 'Cedar & Chimes Appearance Pack (Tier 4)',
    summary: 'WCAG AA verified Cedar Paper palette, editorial serif font pack, calm motion, mindfulness chimes & dial catalog.',
    draft: {
      draftId: 'tpl_cedar_appearance_pack',
      pluginId: 'org.cairn.custom.cedar-appearance',
      displayName: 'Cedar & Chimes Appearance Pack',
      description: 'Offline accessible palette, typography, bounded motion, non-alarm bells, and watch dial preview.',
      version: '1.0.0',
      tier: 4,
      targetSlots: ['settings.section', 'approved.plugin.detail'],
      requestedCapabilities: [
        'plugin.metadata',
        'plugin.themeTokens',
        'plugin.slot.contribute',
        'plugin.appearance.themePack',
        'plugin.appearance.fontPack',
        'plugin.appearance.motionPack',
        'plugin.media.audioPack',
        'plugin.media.ringtoneCatalog',
        'plugin.appearance.watchCatalog',
      ],
      document: {
        schemaVersion: 1,
        variables: [],
        nodes: [
          {
            nodeId: 'cedar_summary',
            type: 'card',
            title: 'Cedar & Stone Paper Pack',
            body: 'Includes WCAG AA light & dark palettes, Editorial Serif font preset, 120ms reduced-motion-safe motion curve, and 3 non-alarm chimes.',
            orderIndex: 0,
            themeToken: 'primary',
            capabilityRequired: 'plugin.metadata',
          },
        ],
        connections: [],
        appearancePack: {
          themePack: BUILTIN_THEME_PACKS[1],
          fontPack: BUILTIN_FONT_PACKS[1],
          motionPack: BUILTIN_MOTION_PACKS[1],
          audioPack: BUILTIN_AUDIO_PACK,
          watchCatalog: BUILTIN_WATCH_DIAL_CATALOG,
        },
      },
      updatedAtEpochMs: Date.now(),
    },
  },
];

const ALLOWED_CAP_SET = new Set<string>(ALLOWED_PLUGIN_CAPABILITIES);

const ALLOWED_SLOT_SET = new Set<string>(APPROVED_PLUGIN_SLOTS);
const TIER3_SLOT_SET = new Set<string>(TIER3_CONTRIBUTION_SLOTS);

function syncRequestedCapabilities(draft: EditorDraftDocument): EditorDraftDocument {
  const derived = new Set<string>();
  const validSlots = Array.from(
    new Set((draft.targetSlots || []).filter((s) => ALLOWED_SLOT_SET.has(s)))
  );
  const effectiveSlots = validSlots.length > 0 ? validSlots : ['approved.plugin.detail'];

  if (effectiveSlots.some((s) => TIER3_SLOT_SET.has(s))) {
    derived.add('plugin.slot.contribute');
  }

  for (const n of draft.document.nodes) {
    const joinedText = `${n.title || ''} ${n.body || ''} ${n.hostCommand?.label || ''} ${n.hostCommand?.title || ''} ${n.hostCommand?.summary || ''}`;
    if (joinedText.includes('{{host.today.')) {
      derived.add('plugin.projection.todaySummary');
    }
    if (joinedText.includes('{{host.timeblock.')) {
      derived.add('plugin.projection.timeBlockSummary');
    }
    if (n.hostCommand) {
      if (n.hostCommand.commandType === 'queue_suggestion') {
        derived.add('plugin.command.queueSuggestion');
      } else if (n.hostCommand.commandType === 'open_host_route') {
        derived.add('plugin.command.openHostRoute');
      }
    }
    if (n.capabilityRequired && ALLOWED_CAP_SET.has(n.capabilityRequired.trim())) {
      derived.add(n.capabilityRequired.trim());
    }
    if (n.themeToken && n.themeToken !== 'surface') {
      derived.add('plugin.themeTokens');
    }
    if (
      n.type === 'form' ||
      n.type === 'record_list' ||
      n.type === 'state_write' ||
      n.type === 'delete_record' ||
      n.type === 'search_bar' ||
      n.type === 'wikilink_index'
    ) {
      derived.add('plugin.storage');
    }
    if (
      n.type === 'form' ||
      n.type === 'variable_set' ||
      n.type === 'confirmation' ||
      n.type === 'navigate_route' ||
      n.type === 'timer_countdown' ||
      n.type === 'distill_note'
    ) {
      derived.add('plugin.localComputation');
    }
  }

  const pack = draft.document.appearancePack;
  if (pack?.themePack) derived.add('plugin.appearance.themePack');
  if (pack?.fontPack) derived.add('plugin.appearance.fontPack');
  if (pack?.motionPack) derived.add('plugin.appearance.motionPack');
  if (pack?.audioPack) derived.add('plugin.media.audioPack');
  if (pack?.watchCatalog && pack.watchCatalog.length > 0) {
    derived.add('plugin.appearance.watchCatalog');
  }

  const filtered = Array.from(
    new Set([
      ...(draft.requestedCapabilities || []),
      ...(draft.manifestExtraCapabilities || []),
      ...derived,
    ].filter((c) => ALLOWED_CAP_SET.has(c)))
  );
  return {
    ...draft,
    targetSlots: effectiveSlots,
    requestedCapabilities: filtered,
  };
}

export function toggleDraftTargetSlot(
  session: PluginEditorSession,
  slotId: PluginSlotId
): EditorMutationResult {
  const current = new Set(session.draft.targetSlots || ['approved.plugin.detail']);
  if (current.has(slotId)) {
    if (current.size === 1) {
      return {
        accepted: false,
        session,
        rejectionReason: 'At least one target slot must stay selected.',
        noticeMessage: null,
      };
    }
    current.delete(slotId);
  } else {
    current.add(slotId);
  }
  const nextSlots = Array.from(current);
  const hasTier3 = nextSlots.some((s) => TIER3_SLOT_SET.has(s));
  const nextDraft: EditorDraftDocument = {
    ...session.draft,
    targetSlots: nextSlots,
    tier: Math.max(session.draft.tier ?? 1, hasTier3 ? 3 : 1),
  };
  return {
    accepted: true,
    session: applyDraftChange(session, nextDraft),
    rejectionReason: null,
    noticeMessage: `Updated target slots: ${nextSlots.join(', ')}`,
  };
}

function reindexNodes(nodes: PluginNodeDef[]): PluginNodeDef[] {
  return nodes.map((n, idx) => ({ ...n, orderIndex: idx }));
}

export function compileDraftToManifestAndDoc(draft: EditorDraftDocument): {
  manifest: PluginManifest;
  document: PluginDocument;
} {
  const synced = syncRequestedCapabilities(draft);
  const cleanId = synced.pluginId.trim();
  const hasTier4 =
    Boolean(synced.document.appearancePack) ||
    synced.requestedCapabilities.some((c) =>
      (TIER4_PLUGIN_CAPABILITIES as readonly string[]).includes(c)
    ) ||
    (synced.tier ?? 1) >= 4;
  const hasTier3 =
    synced.targetSlots.some((s) => TIER3_SLOT_SET.has(s)) ||
    synced.requestedCapabilities.some((c) =>
      (TIER3_PLUGIN_CAPABILITIES as readonly string[]).includes(c)
    ) ||
    (synced.tier ?? 1) === 3;
  const effectiveTier = hasTier4
    ? 4
    : hasTier3
      ? 3
      : (synced.tier ?? 1) >= 2 || (synced.document.routes?.length ?? 0) > 1
        ? 2
        : 1;
  const storageQuota = effectiveTier >= 2 ? 2_097_152 : 65_536;

  const manifest: PluginManifest = {
    schemaVersion: 1,
    pluginApiVersion: 1,
    pluginId: cleanId,
    version: synced.version.trim() || '1.0.0',
    versionCode: 1,
    tier: effectiveTier,
    displayName: synced.displayName.trim(),
    description: synced.description.trim(),
    author: 'Cairn Visual Studio',
    license: 'MIT',
    provenance: 'local_unsigned_dev',
    signatureStatus: 'UNSIGNED_DEVELOPMENT_HUMAN_REVIEW_REQUIRED',
    iconName: 'extension',
    minHostVersionCode: 36,
    maxHostVersionCode: 999,
    targetSlots: synced.targetSlots,
    requestedCapabilities: synced.requestedCapabilities,
    networkAllowed: false,
    alarmsAllowed: false,
    notificationsAllowed: false,
    backgroundWorkAllowed: false,
    storage: {
      namespace: cleanId,
      schemaVersion: 1,
      quotaBytes: storageQuota,
      retention: 'user-controlled',
    },
    entryDocument: 'document.json',
    integrityFile: 'SHA256SUMS.json',
    localizationKeys: {},
    dataSchemaVersion: 1,
    migrations: [],
  };
  const normalizedDoc: PluginDocument = {
    ...synced.document,
    nodes: synced.document.nodes.map((n) => ({
      ...n,
      accessibilityLabel: n.accessibilityLabel?.trim() || n.title?.trim() || n.nodeId,
    })),
  };
  return { manifest, document: normalizedDoc };
}

export function compileDraftToEntries(draft: EditorDraftDocument): Record<string, Uint8Array> {
  const { manifest, document } = compileDraftToManifestAndDoc(draft);
  const manifestBytes = encodeUtf8(JSON.stringify(manifest, null, 2) + '\n');
  const docBytes = encodeUtf8(JSON.stringify(document, null, 2) + '\n');
  const sumsObj = {
    'document.json': sha256Hex(docBytes),
    'manifest.json': sha256Hex(manifestBytes),
  };
  const sumBytes = encodeUtf8(JSON.stringify(sumsObj, null, 2) + '\n');
  return {
    'manifest.json': manifestBytes,
    'document.json': docBytes,
    'SHA256SUMS.json': sumBytes,
  };
}

export function compileDraftToZipBytes(draft: EditorDraftDocument): Uint8Array {
  return writeDeterministicPluginZip(compileDraftToEntries(draft));
}

export function validateDraft(draft: EditorDraftDocument): PluginValidationIssue[] {
  return validatePluginEntries(compileDraftToEntries(draft)).issues;
}

export function startEditorSession(
  draft: EditorDraftDocument = createDefaultDraft()
): PluginEditorSession {
  const synced = syncRequestedCapabilities(draft);
  const ordered = [...synced.document.nodes].sort((a, b) => a.orderIndex - b.orderIndex);
  return {
    draft: synced,
    selectedNodeId: ordered[0]?.nodeId ?? null,
    mode: 'visual_drag_drop',
    paletteQuery: '',
    paletteCategory: 'All',
    undoStack: [],
    redoStack: [],
    issues: validateDraft(synced),
  };
}

export function applyDraftChange(
  session: PluginEditorSession,
  nextDraft: EditorDraftDocument
): PluginEditorSession {
  const synced = syncRequestedCapabilities(nextDraft);
  if (JSON.stringify(synced) === JSON.stringify(session.draft)) return session;
  const nextUndo = [...session.undoStack, session.draft].slice(-32);
  return {
    ...session,
    draft: synced,
    undoStack: nextUndo,
    redoStack: [],
    issues: validateDraft(synced),
  };
}

const ALLOWED_NODE_TYPE_SET = new Set<string>(Object.keys(PLUGIN_NODE_TYPE_LABELS));

export function computeHierarchyDepthOfNode(
  nodeMap: Map<string, PluginNodeDef>,
  nodeId: string
): number {
  let depth = 0;
  let cur: string | null | undefined = nodeId;
  const visited = new Set<string>();
  while (cur && !visited.has(cur)) {
    visited.add(cur);
    depth += 1;
    cur = nodeMap.get(cur)?.parentId ?? null;
  }
  return depth;
}

export function collectDescendantIds(
  nodes: PluginNodeDef[],
  parentId: string,
  visited: Set<string> = new Set()
): string[] {
  if (visited.has(parentId)) return [];
  visited.add(parentId);
  const out: string[] = [];
  for (const child of nodes) {
    if (child.parentId === parentId) {
      out.push(child.nodeId);
      out.push(...collectDescendantIds(nodes, child.nodeId, visited));
    }
  }
  return out;
}

export function computeSubtreeHeight(
  nodes: PluginNodeDef[],
  rootId: string,
  visited: Set<string> = new Set()
): number {
  if (visited.has(rootId)) return 1;
  visited.add(rootId);
  const children = nodes.filter((n) => n.parentId === rootId);
  if (children.length === 0) return 1;
  let maxChild = 0;
  for (const c of children) {
    const h = computeSubtreeHeight(nodes, c.nodeId, visited);
    if (h > maxChild) maxChild = h;
  }
  return 1 + maxChild;
}

export function findEndIndexOfSubtree(ordered: PluginNodeDef[], rootIndex: number): number {
  if (rootIndex < 0 || rootIndex >= ordered.length) return ordered.length;
  const rootId = ordered[rootIndex].nodeId;
  const descIds = new Set<string>([...collectDescendantIds(ordered, rootId), rootId]);
  let lastIdx = rootIndex;
  for (let i = rootIndex + 1; i < ordered.length; i++) {
    if (descIds.has(ordered[i].nodeId)) {
      lastIdx = i;
    }
  }
  return lastIdx + 1;
}

function isAncestorOf(
  nodeMap: Map<string, PluginNodeDef>,
  ancestorId: string,
  candidateChildId: string
): boolean {
  let cur: string | null | undefined = candidateChildId;
  const visited = new Set<string>();
  while (cur && !visited.has(cur)) {
    visited.add(cur);
    if (cur === ancestorId) return true;
    cur = nodeMap.get(cur)?.parentId ?? null;
  }
  return false;
}

function generateUniqueNodeId(prefix: string, existing: PluginNodeDef[]): string {
  const used = new Set(existing.map((n) => n.nodeId));
  let seq = existing.length + 1;
  let candidate = `${prefix}_${seq}`;
  while (used.has(candidate)) {
    seq += 1;
    candidate = `${prefix}_${seq}`;
  }
  return candidate;
}

export function validateDropPlacement(
  draft: EditorDraftDocument,
  movingNodeId: string | null,
  targetNodeId: string | null,
  placement: BuilderDropPlacement,
  candidateNode?: PluginNodeDef | null,
  hostProfile: HostCompatibilityProfile = createHostCompatibilityProfile()
): string | null {
  const nodes = draft.document.nodes;
  const nodeMap = new Map(nodes.map((n) => [n.nodeId, n]));
  const quotas = quotasForTier(draft.tier ?? 1, hostProfile.quotas);

  if (candidateNode) {
    if (!ALLOWED_NODE_TYPE_SET.has(candidateNode.type)) {
      return `Unsupported node type '${candidateNode.type}'.`;
    }
    if (!candidateNode.title.trim()) {
      return 'Block title is required before committing drop.';
    }
    if ((candidateNode.minTouchTargetDp ?? 48) < 48) {
      return 'Minimum touch target is 48dp.';
    }
    const cap = candidateNode.capabilityRequired;
    if (
      cap &&
      (isExplicitlyDeniedCapability(cap) ||
        !(ALLOWED_PLUGIN_CAPABILITIES as readonly string[]).includes(cap))
    ) {
      return `Denied or undeclared capability '${cap}'.`;
    }
    if (nodes.length + 1 > quotas.maxNodeCount) {
      return `Graph node limit reached (${quotas.maxNodeCount}).`;
    }
  }

  if (targetNodeId !== null) {
    const targetNode = nodeMap.get(targetNodeId);
    if (!targetNode) {
      return 'Drop target missing or orphaned.';
    }
    if (placement === 'inside' && targetNode.type !== 'container') {
      return "Only 'Section Container' blocks accept nested child blocks.";
    }
  } else if (placement === 'inside') {
    return 'Select a Section Container to nest blocks inside.';
  }

  if (movingNodeId !== null) {
    const movingNode = nodeMap.get(movingNodeId);
    if (!movingNode) {
      return `Moving block '${movingNodeId}' not found.`;
    }
    if (targetNodeId === movingNodeId) {
      return 'Cannot drop a block onto itself.';
    }
    if (targetNodeId && isAncestorOf(nodeMap, movingNodeId, targetNodeId)) {
      return 'Cycle rejected: cannot move a container inside its own descendant.';
    }
  }

  const targetNode = targetNodeId ? nodeMap.get(targetNodeId) ?? null : null;
  const prospectiveParentId =
    placement === 'inside' ? targetNodeId : targetNode?.parentId ?? null;

  const parentDepth = prospectiveParentId
    ? computeHierarchyDepthOfNode(nodeMap, prospectiveParentId)
    : 0;
  const subtreeHeight = movingNodeId ? computeSubtreeHeight(nodes, movingNodeId) : 1;
  if (parentDepth + subtreeHeight > quotas.maxGraphDepth) {
    return `Hierarchy depth limit reached (max ${quotas.maxGraphDepth}).`;
  }

  return null;
}

function buildStarterPaletteNode(
  session: PluginEditorSession,
  item: PluginPaletteItem,
  newId: string,
  parentId: string | null,
  routeId: string | undefined,
  targetRoute: string | undefined
): { newNode: PluginNodeDef; nextVariables: PluginVariableDef[] } {
  const needsStarterField = item.nodeType === 'form' || item.nodeType === 'state_write';
  const existingTextVar = session.draft.document.variables.find((v) => v.type === 'text');
  const formVarKey = existingTextVar?.key || 'note';
  const nextVariables: PluginVariableDef[] =
    needsStarterField && !session.draft.document.variables.some((v) => v.key === formVarKey)
      ? [
          ...session.draft.document.variables,
          {
            key: formVarKey,
            label: 'Note',
            type: 'text',
            defaultValue: '',
            required: false,
            enumOptions: [],
            maxLength: 280,
            minNumber: null,
            maxNumber: null,
          },
        ]
      : session.draft.document.variables;

  const newNode: PluginNodeDef = {
    nodeId: newId,
    type: item.nodeType,
    title: item.defaultTitle,
    body: item.defaultBody,
    orderIndex: session.draft.document.nodes.length,
    themeToken: 'surface',
    actionLabel: item.defaultActionLabel,
    capabilityRequired:
      item.capabilityRequired !== undefined
        ? item.capabilityRequired
        : NODE_DEFAULT_CAPABILITIES[item.nodeType] ?? null,
    recordCollection: item.defaultCollection ?? null,
    requiresConfirmation: item.nodeType === 'delete_record',
    confirmationPrompt:
      item.nodeType === 'delete_record'
        ? 'Delete selected record from plugin storage?'
        : undefined,
    parentId,
    routeId,
    targetRouteId: item.nodeType === 'navigate_route' ? targetRoute ?? null : null,
    timerMinutes: item.nodeType === 'timer_countdown' ? 5 : undefined,
    accessibilityLabel: item.defaultTitle,
    fields: needsStarterField
      ? [
          {
            fieldId: `field_${newId}`,
            label: existingTextVar?.label || 'Note',
            targetVariable: formVarKey,
            valueType: 'text',
            required: false,
            enumOptions: [],
            maxLength: existingTextVar?.maxLength ?? 280,
            placeholder: 'Write an offline note (up to 280 chars)',
            accessibilityHint: 'Optional short note up to 280 Unicode characters',
          },
        ]
      : undefined,
    minTouchTargetDp: 48,
  };
  return { newNode, nextVariables };
}

export function insertNodeFromPaletteRelative(
  session: PluginEditorSession,
  item: PluginPaletteItem,
  targetNodeId: string | null = null,
  placement: BuilderDropPlacement = 'after',
  hostProfile: HostCompatibilityProfile = createHostCompatibilityProfile(),
  activeRouteId?: string
): EditorMutationResult {
  const ordered = [...session.draft.document.nodes].sort((a, b) => a.orderIndex - b.orderIndex);
  const newId = generateUniqueNodeId(item.nodeType, ordered);
  const defaultRouteId = session.draft.document.routes?.[0]?.routeId ?? 'main';
  const defaultTargetRoute = session.draft.document.routes?.[1]?.routeId ?? defaultRouteId;
  const rawTargetNode = targetNodeId ? ordered.find((n) => n.nodeId === targetNodeId) ?? null : null;
  const rawTargetRoute = rawTargetNode ? (rawTargetNode.routeId || defaultRouteId) : null;
  const targetNode =
    activeRouteId && rawTargetRoute && rawTargetRoute !== activeRouteId ? null : rawTargetNode;
  const effectiveTargetId = targetNode?.nodeId ?? null;
  const parentId = placement === 'inside' ? effectiveTargetId : targetNode?.parentId ?? null;
  const routeId = activeRouteId || targetNode?.routeId || defaultRouteId;

  const { newNode, nextVariables } = buildStarterPaletteNode(
    session,
    item,
    newId,
    parentId,
    routeId,
    defaultTargetRoute
  );

  const rejection = validateDropPlacement(
    session.draft,
    null,
    effectiveTargetId,
    placement,
    newNode,
    hostProfile
  );
  if (rejection) {
    return {
      accepted: false,
      session,
      rejectionReason: rejection,
      noticeMessage: null,
    };
  }

  const nextNodes = [...ordered];
  let insertAt = nextNodes.length;
  if (effectiveTargetId) {
    const targetIdx = nextNodes.findIndex((n) => n.nodeId === effectiveTargetId);
    if (targetIdx >= 0) {
      if (placement === 'before') {
        insertAt = targetIdx;
      } else {
        insertAt = findEndIndexOfSubtree(nextNodes, targetIdx);
      }
    }
  }
  nextNodes.splice(insertAt, 0, newNode);

  const updated = applyDraftChange(
    { ...session, selectedNodeId: newId },
    {
      ...session.draft,
      document: {
        ...session.draft.document,
        variables: nextVariables,
        nodes: reindexNodes(nextNodes),
      },
    }
  );
  const notice = parentId
    ? `Added "${newNode.title}" inside "${targetNode?.title || parentId}".`
    : `Added "${newNode.title}".`;
  return {
    accepted: true,
    session: { ...updated, lastActionNotice: notice },
    rejectionReason: null,
    noticeMessage: notice,
  };
}

export function moveNodeRelative(
  session: PluginEditorSession,
  nodeId: string,
  targetNodeId: string,
  placement: BuilderDropPlacement,
  hostProfile: HostCompatibilityProfile = createHostCompatibilityProfile()
): EditorMutationResult {
  const rejection = validateDropPlacement(
    session.draft,
    nodeId,
    targetNodeId,
    placement,
    null,
    hostProfile
  );
  if (rejection) {
    return {
      accepted: false,
      session,
      rejectionReason: rejection,
      noticeMessage: null,
    };
  }

  const ordered = [...session.draft.document.nodes].sort((a, b) => a.orderIndex - b.orderIndex);
  const targetOrig = ordered.find((n) => n.nodeId === targetNodeId);
  if (!targetOrig) {
    return {
      accepted: false,
      session,
      rejectionReason: 'Target block missing.',
      noticeMessage: null,
    };
  }

  const subtreeIds = new Set<string>([nodeId, ...collectDescendantIds(ordered, nodeId)]);
  const subtree = ordered.filter((n) => subtreeIds.has(n.nodeId));
  const remaining = ordered.filter((n) => !subtreeIds.has(n.nodeId));
  const newParentId = placement === 'inside' ? targetNodeId : targetOrig.parentId ?? null;
  const adjustedSubtree = subtree.map((n) =>
    n.nodeId === nodeId ? { ...n, parentId: newParentId } : n
  );

  const targetIdx = remaining.findIndex((n) => n.nodeId === targetNodeId);
  const insertIdx =
    targetIdx < 0
      ? remaining.length
      : placement === 'before'
      ? targetIdx
      : findEndIndexOfSubtree(remaining, targetIdx);

  const reordered = [
    ...remaining.slice(0, insertIdx),
    ...adjustedSubtree,
    ...remaining.slice(insertIdx),
  ];

  const updated = applyDraftChange(
    { ...session, selectedNodeId: nodeId },
    {
      ...session.draft,
      document: {
        ...session.draft.document,
        nodes: reindexNodes(reordered),
      },
    }
  );
  const movedTitle = adjustedSubtree[0]?.title || nodeId;
  const notice =
    placement === 'inside'
      ? `Moved "${movedTitle}" inside "${targetOrig.title || targetNodeId}".`
      : `Moved "${movedTitle}" ${placement} "${targetOrig.title || targetNodeId}".`;
  return {
    accepted: true,
    session: { ...updated, lastActionNotice: notice },
    rejectionReason: null,
    noticeMessage: notice,
  };
}

export function canPerformOutlineOp(
  draft: EditorDraftDocument,
  nodeId: string | null | undefined,
  op: BuilderOutlineOp,
  hostProfile: HostCompatibilityProfile = createHostCompatibilityProfile()
): BuilderOperationAvailability {
  const ordered = [...draft.document.nodes].sort((a, b) => a.orderIndex - b.orderIndex);
  const node = nodeId ? ordered.find((n) => n.nodeId === nodeId) ?? null : null;
  if (!node) {
    return { op, enabled: false, disabledReason: 'Select a block first.' };
  }
  const siblings = ordered.filter((n) => (n.parentId ?? null) === (node.parentId ?? null));
  const sibIdx = siblings.findIndex((n) => n.nodeId === node.nodeId);
  const quotas = quotasForTier(draft.tier ?? 1, hostProfile.quotas);
  const nodeMap = new Map(ordered.map((n) => [n.nodeId, n]));

  switch (op) {
    case 'select':
    case 'delete':
    case 'extract_component':
      return { op, enabled: true, disabledReason: null };
    case 'add_child':
      if (node.type !== 'container') {
        return { op, enabled: false, disabledReason: 'Only containers hold children.' };
      }
      if (ordered.length + 1 > quotas.maxNodeCount) {
        return { op, enabled: false, disabledReason: `Max ${quotas.maxNodeCount} blocks reached.` };
      }
      return { op, enabled: true, disabledReason: null };
    case 'move_up':
      return sibIdx > 0
        ? { op, enabled: true, disabledReason: null }
        : { op, enabled: false, disabledReason: 'Already first in group.' };
    case 'move_down':
      return sibIdx >= 0 && sibIdx < siblings.length - 1
        ? { op, enabled: true, disabledReason: null }
        : { op, enabled: false, disabledReason: 'Already last in group.' };
    case 'indent': {
      const prevSib = sibIdx > 0 ? siblings[sibIdx - 1] : null;
      if (!prevSib || prevSib.type !== 'container') {
        return {
          op,
          enabled: false,
          disabledReason: 'Needs a Section Container right above it.',
        };
      }
      const err = validateDropPlacement(draft, node.nodeId, prevSib.nodeId, 'inside', null, hostProfile);
      return err
        ? { op, enabled: false, disabledReason: err }
        : { op, enabled: true, disabledReason: null };
    }
    case 'outdent':
      return node.parentId
        ? { op, enabled: true, disabledReason: null }
        : { op, enabled: false, disabledReason: 'Already at top level.' };
    case 'duplicate': {
      const copyCount = 1 + collectDescendantIds(ordered, node.nodeId).length;
      return ordered.length + copyCount <= quotas.maxNodeCount
        ? { op, enabled: true, disabledReason: null }
        : { op, enabled: false, disabledReason: `Max ${quotas.maxNodeCount} blocks reached.` };
    }
    case 'wrap_in_container': {
      if (ordered.length + 1 > quotas.maxNodeCount) {
        return { op, enabled: false, disabledReason: `Max ${quotas.maxNodeCount} blocks reached.` };
      }
      const parentDepth = node.parentId ? computeHierarchyDepthOfNode(nodeMap, node.parentId) : 0;
      const h = computeSubtreeHeight(ordered, node.nodeId);
      return parentDepth + 1 + h <= quotas.maxGraphDepth
        ? { op, enabled: true, disabledReason: null }
        : { op, enabled: false, disabledReason: `Max depth ${quotas.maxGraphDepth} reached.` };
    }
  }
}

export function indentNode(
  session: PluginEditorSession,
  nodeId: string,
  hostProfile: HostCompatibilityProfile = createHostCompatibilityProfile()
): EditorMutationResult {
  const ordered = [...session.draft.document.nodes].sort((a, b) => a.orderIndex - b.orderIndex);
  const node = ordered.find((n) => n.nodeId === nodeId);
  if (!node) {
    return { accepted: false, session, rejectionReason: 'Block not found.', noticeMessage: null };
  }
  const siblings = ordered.filter((n) => (n.parentId ?? null) === (node.parentId ?? null));
  const sibIdx = siblings.findIndex((n) => n.nodeId === nodeId);
  const prevSib = sibIdx > 0 ? siblings[sibIdx - 1] : null;
  if (!prevSib || prevSib.type !== 'container') {
    return {
      accepted: false,
      session,
      rejectionReason: 'Place a Section Container right above this block before nesting inside it.',
      noticeMessage: null,
    };
  }
  return moveNodeRelative(session, nodeId, prevSib.nodeId, 'inside', hostProfile);
}

export function outdentNode(
  session: PluginEditorSession,
  nodeId: string,
  hostProfile: HostCompatibilityProfile = createHostCompatibilityProfile()
): EditorMutationResult {
  const ordered = [...session.draft.document.nodes].sort((a, b) => a.orderIndex - b.orderIndex);
  const node = ordered.find((n) => n.nodeId === nodeId);
  if (!node || !node.parentId) {
    return {
      accepted: false,
      session,
      rejectionReason: 'Block is already at the top level.',
      noticeMessage: null,
    };
  }
  return moveNodeRelative(session, nodeId, node.parentId, 'after', hostProfile);
}

export function wrapInContainer(
  session: PluginEditorSession,
  nodeId: string,
  hostProfile: HostCompatibilityProfile = createHostCompatibilityProfile()
): EditorMutationResult {
  const avail = canPerformOutlineOp(session.draft, nodeId, 'wrap_in_container', hostProfile);
  if (!avail.enabled) {
    return {
      accepted: false,
      session,
      rejectionReason: avail.disabledReason || 'Cannot wrap in container.',
      noticeMessage: null,
    };
  }
  const ordered = [...session.draft.document.nodes].sort((a, b) => a.orderIndex - b.orderIndex);
  const targetIdx = ordered.findIndex((n) => n.nodeId === nodeId);
  if (targetIdx < 0) {
    return { accepted: false, session, rejectionReason: 'Block not found.', noticeMessage: null };
  }
  const target = ordered[targetIdx];
  const containerId = generateUniqueNodeId('container', ordered);
  const wrapper: PluginNodeDef = {
    nodeId: containerId,
    type: 'container',
    title: `${target.title || 'Section'} Group`,
    body: 'Grouped container section.',
    orderIndex: targetIdx,
    themeToken: 'surface',
    parentId: target.parentId ?? null,
    routeId: target.routeId,
    accessibilityLabel: `${target.title || 'Section'} Group`,
    minTouchTargetDp: 48,
  };
  const nextNodes = [...ordered];
  nextNodes[targetIdx] = { ...target, parentId: containerId };
  nextNodes.splice(targetIdx, 0, wrapper);
  const updated = applyDraftChange(
    { ...session, selectedNodeId: containerId },
    {
      ...session.draft,
      document: { ...session.draft.document, nodes: reindexNodes(nextNodes) },
    }
  );
  const notice = `Wrapped "${target.title}" in Section Container.`;
  return {
    accepted: true,
    session: { ...updated, lastActionNotice: notice },
    rejectionReason: null,
    noticeMessage: notice,
  };
}

export function extractComponent(
  session: PluginEditorSession,
  nodeId: string
): EditorMutationResult {
  const node = session.draft.document.nodes.find((n) => n.nodeId === nodeId);
  if (!node) {
    return { accepted: false, session, rejectionReason: 'Block not found.', noticeMessage: null };
  }
  const existing = session.draft.components ?? [];
  const compId = `cmp_${node.type}_${existing.length + 1}`;
  const comp: BuilderComponentDef = {
    componentId: compId,
    name: node.title || node.type,
    sourceNodeType: node.type,
    properties: {
      title: node.title,
      body: node.body,
      themeToken: node.themeToken || 'surface',
    },
    createdAtEpochMs: session.draft.updatedAtEpochMs || Date.now(),
  };
  const updated = applyDraftChange(session, {
    ...session.draft,
    components: [...existing, comp],
  });
  const notice = `Saved reusable preset "${comp.name}".`;
  return {
    accepted: true,
    session: { ...updated, lastActionNotice: notice },
    rejectionReason: null,
    noticeMessage: notice,
  };
}

export function duplicateNodeWithUniqueIds(
  session: PluginEditorSession,
  nodeId: string,
  hostProfile: HostCompatibilityProfile = createHostCompatibilityProfile()
): EditorMutationResult {
  const avail = canPerformOutlineOp(session.draft, nodeId, 'duplicate', hostProfile);
  if (!avail.enabled) {
    return {
      accepted: false,
      session,
      rejectionReason: avail.disabledReason || 'Duplicate limit reached.',
      noticeMessage: null,
    };
  }
  const ordered = [...session.draft.document.nodes].sort((a, b) => a.orderIndex - b.orderIndex);
  const rootIdx = ordered.findIndex((n) => n.nodeId === nodeId);
  if (rootIdx < 0) {
    return { accepted: false, session, rejectionReason: 'Block not found.', noticeMessage: null };
  }
  const endIdx = findEndIndexOfSubtree(ordered, rootIdx);
  const subtree = ordered.slice(rootIdx, endIdx);
  const allocated = [...ordered];
  const idMap = new Map<string, string>();

  for (const n of subtree) {
    const freshId = generateUniqueNodeId(`${n.nodeId}_copy`, allocated);
    idMap.set(n.nodeId, freshId);
    allocated.push({ ...n, nodeId: freshId });
  }

  const clonedNodes = subtree.map((n, idx) => {
    const mappedId = idMap.get(n.nodeId)!;
    const mappedParent = n.parentId && idMap.has(n.parentId) ? idMap.get(n.parentId)! : n.parentId ?? null;
    return {
      ...n,
      nodeId: mappedId,
      parentId: mappedParent,
      title: idx === 0 ? `${n.title} (Copy)` : n.title,
    };
  });

  const clonedEdges = session.draft.document.connections
    .filter((e) => idMap.has(e.fromNodeId) && idMap.has(e.toNodeId))
    .map((e, idx) => ({
      ...e,
      edgeId: `edge_copy_${e.edgeId}_${idx + 1}`,
      fromNodeId: idMap.get(e.fromNodeId)!,
      toNodeId: idMap.get(e.toNodeId)!,
    }));

  const nextNodes = [...ordered.slice(0, endIdx), ...clonedNodes, ...ordered.slice(endIdx)];
  const clonedRootId = idMap.get(nodeId) ?? nodeId;
  const updated = applyDraftChange(
    { ...session, selectedNodeId: clonedRootId },
    {
      ...session.draft,
      document: {
        ...session.draft.document,
        nodes: reindexNodes(nextNodes),
        connections: [...session.draft.document.connections, ...clonedEdges],
      },
    }
  );
  const notice = `Duplicated "${ordered[rootIdx].title || nodeId}"${clonedNodes.length > 1 ? ` (+${clonedNodes.length - 1} nested)` : ''}.`;
  return {
    accepted: true,
    session: { ...updated, lastActionNotice: notice },
    rejectionReason: null,
    noticeMessage: notice,
  };
}

export function analyzeDeleteImpact(draft: EditorDraftDocument, nodeId: string): DeleteImpactReport {
  const node = draft.document.nodes.find((n) => n.nodeId === nodeId);
  const childIds = draft.document.nodes.filter((n) => n.parentId === nodeId).map((n) => n.nodeId);
  const edgeIds = draft.document.connections
    .filter((e) => e.fromNodeId === nodeId || e.toNodeId === nodeId)
    .map((e) => e.edgeId);
  const referencingComponents = (draft.components ?? [])
    .filter((c) => c.name === node?.title)
    .map((c) => c.componentId);
  const warnings: string[] = [];
  if (childIds.length > 0) {
    warnings.push(`${childIds.length} nested child block(s) will be promoted one level safely.`);
  }
  if (edgeIds.length > 0) {
    warnings.push(`${edgeIds.length} connected workflow edge(s) will be removed.`);
  }
  if (referencingComponents.length > 0) {
    warnings.push(`${referencingComponents.length} extracted preset(s) share this source block.`);
  }
  return {
    nodeId,
    nodeTitle: node?.title || nodeId,
    childIds,
    edgeIds,
    referencingComponents,
    warnings,
    hasWarnings: warnings.length > 0,
  };
}

export function deleteNodeSafely(session: PluginEditorSession, nodeId: string): EditorMutationResult {
  const ordered = [...session.draft.document.nodes].sort((a, b) => a.orderIndex - b.orderIndex);
  const target = ordered.find((n) => n.nodeId === nodeId);
  if (!target) {
    return { accepted: false, session, rejectionReason: 'Block not found.', noticeMessage: null };
  }
  const promotedParentId = target.parentId ?? null;
  const remaining = ordered
    .filter((n) => n.nodeId !== nodeId)
    .map((n) => (n.parentId === nodeId ? { ...n, parentId: promotedParentId } : n));
  const remainingEdges = session.draft.document.connections.filter(
    (c) => c.fromNodeId !== nodeId && c.toNodeId !== nodeId
  );
  const nextSelected =
    session.selectedNodeId === nodeId ? remaining[0]?.nodeId ?? null : session.selectedNodeId;
  const updated = applyDraftChange(
    { ...session, selectedNodeId: nextSelected },
    {
      ...session.draft,
      document: {
        ...session.draft.document,
        nodes: reindexNodes(remaining),
        connections: remainingEdges,
      },
    }
  );
  const promotedCount = ordered.filter((n) => n.parentId === nodeId).length;
  const notice =
    promotedCount > 0
      ? `Removed "${target.title || nodeId}" and promoted ${promotedCount} nested child block(s).`
      : `Removed "${target.title || nodeId}".`;
  return {
    accepted: true,
    session: { ...updated, lastActionNotice: notice },
    rejectionReason: null,
    noticeMessage: notice,
  };
}

export function summarizeDraftDiff(
  previous: EditorDraftDocument,
  next: EditorDraftDocument
): string {
  const prevIds = new Set(previous.document.nodes.map((n) => n.nodeId));
  const nextIds = new Set(next.document.nodes.map((n) => n.nodeId));
  let added = 0;
  let removed = 0;
  for (const id of nextIds) {
    if (!prevIds.has(id)) added += 1;
  }
  for (const id of prevIds) {
    if (!nextIds.has(id)) removed += 1;
  }
  const prevOrder = previous.document.nodes
    .slice()
    .sort((a, b) => a.orderIndex - b.orderIndex)
    .map((n) => n.nodeId);
  const nextOrder = next.document.nodes
    .slice()
    .sort((a, b) => a.orderIndex - b.orderIndex)
    .map((n) => n.nodeId);
  const commonChanged =
    prevOrder.filter((id) => nextIds.has(id)).join('|') !==
    nextOrder.filter((id) => prevIds.has(id)).join('|');

  let editedFields = 0;
  const prevById = new Map(previous.document.nodes.map((n) => [n.nodeId, n]));
  for (const n of next.document.nodes) {
    const old = prevById.get(n.nodeId);
    if (
      old &&
      (old.title !== n.title ||
        old.body !== n.body ||
        (old.parentId ?? null) !== (n.parentId ?? null))
    ) {
      editedFields += 1;
    }
  }

  const parts: string[] = [];
  if (added > 0) parts.push(`+${added} block${added === 1 ? '' : 's'}`);
  if (removed > 0) parts.push(`-${removed} block${removed === 1 ? '' : 's'}`);
  if (commonChanged) parts.push('reordered');
  if (editedFields > 0) parts.push(`${editedFields} edited`);
  if (previous.displayName !== next.displayName || previous.description !== next.description) {
    parts.push('details updated');
  }
  return parts.length > 0 ? parts.join(', ') : 'No structural changes';
}

export function addNodeFromPalette(
  session: PluginEditorSession,
  item: PluginPaletteItem
): PluginEditorSession {
  return insertNodeFromPaletteRelative(session, item, null, 'after').session;
}

export function moveNodeToIndex(
  session: PluginEditorSession,
  nodeId: string,
  targetIndex: number
): PluginEditorSession {
  const ordered = [...session.draft.document.nodes].sort((a, b) => a.orderIndex - b.orderIndex);
  const fromIdx = ordered.findIndex((n) => n.nodeId === nodeId);
  if (fromIdx < 0) return session;
  const clamped = Math.max(0, Math.min(ordered.length - 1, targetIndex));
  const target = ordered[clamped];
  if (!target || target.nodeId === nodeId) return session;
  const placement: BuilderDropPlacement = fromIdx < clamped ? 'after' : 'before';
  const moved = moveNodeRelative(session, nodeId, target.nodeId, placement);
  return moved.accepted ? moved.session : session;
}

export function moveNodeByStep(
  session: PluginEditorSession,
  nodeId: string,
  delta: number
): PluginEditorSession {
  const ordered = [...session.draft.document.nodes].sort((a, b) => a.orderIndex - b.orderIndex);
  const node = ordered.find((n) => n.nodeId === nodeId);
  if (!node) return session;
  const siblings = ordered.filter((n) => (n.parentId ?? null) === (node.parentId ?? null));
  const sibIdx = siblings.findIndex((n) => n.nodeId === nodeId);
  if (sibIdx < 0) return session;
  const targetSib = siblings[sibIdx + delta];
  if (!targetSib) return session;
  const placement: BuilderDropPlacement = delta < 0 ? 'before' : 'after';
  const moved = moveNodeRelative(session, nodeId, targetSib.nodeId, placement);
  return moved.accepted ? moved.session : session;
}

export function duplicateNode(
  session: PluginEditorSession,
  nodeId: string
): PluginEditorSession {
  const res = duplicateNodeWithUniqueIds(session, nodeId);
  return res.accepted ? res.session : session;
}

export function deleteNode(session: PluginEditorSession, nodeId: string): PluginEditorSession {
  const res = deleteNodeSafely(session, nodeId);
  return res.accepted ? res.session : session;
}

export function updateNode(
  session: PluginEditorSession,
  updated: PluginNodeDef
): PluginEditorSession {
  const nextNodes = session.draft.document.nodes.map((n) =>
    n.nodeId === updated.nodeId ? updated : n
  );
  return applyDraftChange(session, {
    ...session.draft,
    document: { ...session.draft.document, nodes: reindexNodes(nextNodes) },
  });
}

export function addVariable(
  session: PluginEditorSession,
  variable: PluginVariableDef
): PluginEditorSession {
  const filtered = session.draft.document.variables.filter((v) => v.key !== variable.key);
  return applyDraftChange(session, {
    ...session.draft,
    document: { ...session.draft.document, variables: [...filtered, variable] },
  });
}

export function connectNodes(
  session: PluginEditorSession,
  fromNodeId: string,
  toNodeId: string,
  dataType: string
): PluginEditorSession {
  const edgeId = `edge_${fromNodeId}_to_${toNodeId}_${
    session.draft.document.connections.length + 1
  }`;
  return applyDraftChange(session, {
    ...session.draft,
    document: {
      ...session.draft.document,
      connections: [
        ...session.draft.document.connections,
        { edgeId, fromNodeId, fromPort: 'out', toNodeId, toPort: 'in', dataType },
      ],
    },
  });
}

export function disconnectEdge(
  session: PluginEditorSession,
  edgeId: string
): PluginEditorSession {
  return applyDraftChange(session, {
    ...session.draft,
    document: {
      ...session.draft.document,
      connections: session.draft.document.connections.filter((e) => e.edgeId !== edgeId),
    },
  });
}

export function addRouteToDraft(
  session: PluginEditorSession,
  routeId: string,
  title: string,
  description: string = '',
  _hostProfile: HostCompatibilityProfile = createHostCompatibilityProfile()
): EditorMutationResult {
  const cleanId = routeId.trim().toLowerCase();
  const cleanTitle = title.trim();
  if (!cleanId || !/^[a-z0-9_-]{1,32}$/.test(cleanId)) {
    return {
      accepted: false,
      session,
      rejectionReason: 'Route ID must be 1–32 lowercase alphanumeric characters, hyphens, or underscores.',
      noticeMessage: null,
    };
  }
  if (!cleanTitle) {
    return {
      accepted: false,
      session,
      rejectionReason: 'Screen title is required.',
      noticeMessage: null,
    };
  }
  const currentRoutes = session.draft.document.routes ?? [
    { routeId: 'main', title: 'Main Screen', description: 'Primary landing screen' },
  ];
  if (currentRoutes.some((r) => r.routeId === cleanId)) {
    return {
      accepted: false,
      session,
      rejectionReason: `Route ID '${cleanId}' already exists.`,
      noticeMessage: null,
    };
  }
  const maxRoutes = 16;
  if (currentRoutes.length >= maxRoutes) {
    return {
      accepted: false,
      session,
      rejectionReason: `Cannot exceed ${maxRoutes} screen routes per add-on.`,
      noticeMessage: null,
    };
  }
  const nextRoutes = [
    ...currentRoutes,
    { routeId: cleanId, title: cleanTitle, description: description.trim() },
  ];
  const nextDraft: EditorDraftDocument = {
    ...session.draft,
    tier: 2,
    document: {
      ...session.draft.document,
      routes: nextRoutes,
    },
  };
  const updatedSession = applyDraftChange(session, nextDraft);
  return {
    accepted: true,
    session: updatedSession,
    rejectionReason: null,
    noticeMessage: `Added sub-screen '${cleanTitle}' (${cleanId}).`,
  };
}

export function updateRouteInDraft(
  session: PluginEditorSession,
  routeId: string,
  updates: { title?: string; description?: string }
): EditorMutationResult {
  const currentRoutes = session.draft.document.routes ?? [
    { routeId: 'main', title: 'Main Screen', description: 'Primary landing screen' },
  ];
  const target = currentRoutes.find((r) => r.routeId === routeId);
  if (!target) {
    return {
      accepted: false,
      session,
      rejectionReason: `Screen route '${routeId}' not found.`,
      noticeMessage: null,
    };
  }
  const nextTitle = updates.title !== undefined ? updates.title.trim() : target.title;
  if (!nextTitle) {
    return {
      accepted: false,
      session,
      rejectionReason: 'Screen title cannot be blank.',
      noticeMessage: null,
    };
  }
  const nextRoutes = currentRoutes.map((r) =>
    r.routeId === routeId
      ? {
          ...r,
          title: nextTitle,
          description: updates.description !== undefined ? updates.description.trim() : r.description,
        }
      : r
  );
  const nextDraft: EditorDraftDocument = {
    ...session.draft,
    document: {
      ...session.draft.document,
      routes: nextRoutes,
    },
  };
  const updatedSession = applyDraftChange(session, nextDraft);
  return {
    accepted: true,
    session: updatedSession,
    rejectionReason: null,
    noticeMessage: `Updated screen '${nextTitle}'.`,
  };
}

export function deleteRouteFromDraft(
  session: PluginEditorSession,
  routeId: string,
  fallbackRouteId: string = 'main'
): EditorMutationResult {
  const currentRoutes = session.draft.document.routes ?? [
    { routeId: 'main', title: 'Main Screen', description: 'Primary landing screen' },
  ];
  if (currentRoutes.length <= 1) {
    return {
      accepted: false,
      session,
      rejectionReason: 'Cannot delete the only remaining screen.',
      noticeMessage: null,
    };
  }
  if (!currentRoutes.some((r) => r.routeId === routeId)) {
    return {
      accepted: false,
      session,
      rejectionReason: `Screen route '${routeId}' does not exist.`,
      noticeMessage: null,
    };
  }
  const remainingRoutes = currentRoutes.filter((r) => r.routeId !== routeId);
  const targetFallback = remainingRoutes.some((r) => r.routeId === fallbackRouteId)
    ? fallbackRouteId
    : remainingRoutes[0].routeId;

  const nextNodes = session.draft.document.nodes.map((n) => {
    let modified = false;
    let nextNode = { ...n };
    if (nextNode.routeId === routeId) {
      nextNode.routeId = targetFallback;
      modified = true;
    }
    if (nextNode.type === 'navigate_route' && nextNode.targetRouteId === routeId) {
      nextNode.targetRouteId = targetFallback;
      modified = true;
    }
    return modified ? nextNode : n;
  });

  const nextDraft: EditorDraftDocument = {
    ...session.draft,
    tier: remainingRoutes.length > 1 ? 2 : (session.draft.tier ?? 1),
    document: {
      ...session.draft.document,
      routes: remainingRoutes,
      nodes: nextNodes,
    },
  };
  const updatedSession = applyDraftChange(session, nextDraft);
  return {
    accepted: true,
    session: updatedSession,
    rejectionReason: null,
    noticeMessage: `Deleted screen '${routeId}'. Any assigned blocks were moved to '${targetFallback}'.`,
  };
}

export function setNodeRoute(
  session: PluginEditorSession,
  nodeId: string,
  routeId: string
): EditorMutationResult {
  const currentRoutes = session.draft.document.routes ?? [
    { routeId: 'main', title: 'Main Screen', description: 'Primary landing screen' },
  ];
  if (!currentRoutes.some((r) => r.routeId === routeId)) {
    return {
      accepted: false,
      session,
      rejectionReason: `Unknown route '${routeId}'.`,
      noticeMessage: null,
    };
  }
  const targetNode = session.draft.document.nodes.find((n) => n.nodeId === nodeId);
  if (!targetNode) {
    return {
      accepted: false,
      session,
      rejectionReason: `Block '${nodeId}' not found.`,
      noticeMessage: null,
    };
  }
  const nextNodes = session.draft.document.nodes.map((n) =>
    n.nodeId === nodeId ? { ...n, routeId } : n
  );
  const nextDraft: EditorDraftDocument = {
    ...session.draft,
    document: {
      ...session.draft.document,
      nodes: nextNodes,
    },
  };
  const updatedSession = applyDraftChange(session, nextDraft);
  return {
    accepted: true,
    session: updatedSession,
    rejectionReason: null,
    noticeMessage: `Moved block '${targetNode.title}' to screen '${routeId}'.`,
  };
}

export function undoEditorSession(session: PluginEditorSession): PluginEditorSession {
  if (session.undoStack.length === 0) return session;
  const prev = session.undoStack[session.undoStack.length - 1];
  const nodeExists = prev.document.nodes.some((n) => n.nodeId === session.selectedNodeId);
  return {
    ...session,
    draft: prev,
    undoStack: session.undoStack.slice(0, -1),
    redoStack: [...session.redoStack, session.draft].slice(-32),
    selectedNodeId: nodeExists ? session.selectedNodeId : prev.document.nodes[0]?.nodeId ?? null,
    issues: validateDraft(prev),
  };
}

export function redoEditorSession(session: PluginEditorSession): PluginEditorSession {
  if (session.redoStack.length === 0) return session;
  const next = session.redoStack[session.redoStack.length - 1];
  const nodeExists = next.document.nodes.some((n) => n.nodeId === session.selectedNodeId);
  return {
    ...session,
    draft: next,
    undoStack: [...session.undoStack, session.draft].slice(-32),
    redoStack: session.redoStack.slice(0, -1),
    selectedNodeId: nodeExists ? session.selectedNodeId : next.document.nodes[0]?.nodeId ?? null,
    issues: validateDraft(next),
  };
}

const SIMULATION_PRESET_LABELS: Record<PluginSimulationPresetId, string> = {
  empty_offline: 'Empty Offline Start',
  saved_record: 'Saved Record Preview',
  missing_permissions: 'Missing Permissions',
  boundary_quota: 'Boundary Quota Check',
};

export function simulatePluginDraft(
  draft: EditorDraftDocument,
  preset: PluginSimulationPresetId,
  hostProfile: HostCompatibilityProfile = createHostCompatibilityProfile()
): PluginSimulationReport {
  const { manifest, document } = compileDraftToManifestAndDoc(draft);
  const granted =
    preset === 'missing_permissions'
      ? new Set<string>()
      : new Set<string>(manifest.requestedCapabilities);

  const initialRecords: PluginInstanceState['records'] = {};
  if (preset === 'saved_record') {
    const col =
      document.nodes.find((n) => n.recordCollection)?.recordCollection || 'checkins';
    initialRecords[col] = [
      {
        id: 'rec_sim_1',
        pluginId: manifest.pluginId,
        schemaVersion: manifest.dataSchemaVersion,
        fields: { state: 'calm', note: 'Sample offline saved entry' },
        summary: 'Current state: calm • Sample offline saved entry',
        createdAt: '2026-12-06T22:30:00Z',
        updatedAt: '2026-12-06T22:30:00Z',
        idempotencyKey: 'sim_saved_1',
      },
    ];
  }

  const state: PluginInstanceState = {
    pluginId: manifest.pluginId,
    installationId: 'sim_preview',
    dataSchemaVersion: 1,
    values: {},
    records: initialRecords,
    processedCorrelationIds: [],
    updatedAtEpochMs: 1_765_000_000_000,
    activeRouteId: document.routes?.[0]?.routeId ?? 'main',
    routeStack: [],
    routeArgs: {},
  };

  const renderResult = renderPluginDocument(
    manifest,
    document,
    state,
    granted,
    hostProfile
  );

  const actionNode =
    document.nodes.find(
      (n) => (n.type === 'form' || n.type === 'state_write') && Array.isArray(n.fields) && n.fields.length > 0
    ) ||
    document.nodes.find(
      (n) => n.type === 'form' || n.type === 'state_write' || n.type === 'variable_set'
    );

  let simulatedActionStatus = 'applied';
  let simulatedActionMessage = 'Render-only add-on verified';

  if (actionNode) {
    const sampleInputs: Record<string, string> = {};
    for (const v of document.variables) {
      if (v.type === 'enum') {
        sampleInputs[v.key] = v.enumOptions?.[0] || 'calm';
      } else if (v.type === 'number' || v.type === 'duration_minutes') {
        sampleInputs[v.key] = String(v.minNumber ?? 1);
      } else if (v.type === 'boolean') {
        sampleInputs[v.key] = 'true';
      } else {
        sampleInputs[v.key] =
          preset === 'boundary_quota' ? 'a'.repeat(320) : 'Quiet five-minute pause';
      }
    }
    const exec = executePluginNodeAction(
      manifest,
      document,
      state,
      granted,
      actionNode.nodeId,
      sampleInputs,
      {
        pluginId: manifest.pluginId,
        installationId: 'sim_preview',
        schemaVersion: 1,
        capabilityName: actionNode.capabilityRequired || 'plugin.storage',
        correlationId: `sim_${preset}`,
        nowEpochMs: 1_765_000_000_000,
      },
      hostProfile
    );
    simulatedActionStatus = exec.status;
    simulatedActionMessage = exec.reason;
  }

  return {
    preset,
    presetLabel: SIMULATION_PRESET_LABELS[preset],
    renderResult,
    simulatedActionStatus,
    simulatedActionMessage,
    validationIssues: validateDraft(draft),
  };
}

export function describeNodeForAccessibility(
  node: PluginNodeDef,
  index: number,
  total: number
): string {
  const typeLabel = PLUGIN_NODE_TYPE_LABELS[node.type as PluginNodeTypeId] || node.type;
  const perm = node.capabilityRequired || 'Display only';
  return `Block ${index + 1} of ${total}: ${
    node.title?.trim() || 'Untitled'
  }, type ${typeLabel}, capability ${perm}`;
}

export type SamplePluginSlug =
  | 'daily-calm-checkin'
  | 'psycho-cybernetics'
  | 'second-brain'
  | 'journal-hub';

export function buildCanonicalSampleEntriesBySlug(
  slug: SamplePluginSlug = 'daily-calm-checkin'
): Record<string, Uint8Array> {
  const draft =
    slug === 'psycho-cybernetics'
      ? createPsychoCyberneticsDraft()
      : slug === 'second-brain'
      ? createSecondBrainDraft()
      : slug === 'journal-hub'
      ? createJournalHubDraft()
      : createDefaultDraft();

  return compileDraftToEntries(draft);
}

export function buildCanonicalDailyCalmSampleEntries(): Record<string, Uint8Array> {
  return buildCanonicalSampleEntriesBySlug('daily-calm-checkin');
}

export async function loadSamplePluginBundleBytes(
  slug: SamplePluginSlug = 'daily-calm-checkin'
): Promise<Record<string, Uint8Array>> {
  if (typeof fetch === 'function') {
    try {
      const resp = await fetch(`/assets/sample_plugins/${slug}.bloomplugin`);
      if (resp.ok) {
        const buf = new Uint8Array(await resp.arrayBuffer());
        return await readPluginZipAsync(buf);
      }
    } catch {
      // Fall back to deterministic bundled canonical package when offline/static cache absent
    }
  }
  return buildCanonicalSampleEntriesBySlug(slug);
}

export interface BuilderIssueExplanation {
  headline: string;
  fixHint: string;
  technicalDetail: string;
}

export function describeTemplateGoal(templateId: string): string {
  switch (templateId) {
    case 'tpl_daily_calm_checkin':
      return 'Pick how your day feels (calm, mixed, or strained) and save an optional short reflection locally.';
    case 'tpl_quiet_notes':
      return 'A simple offline scratchpad to capture quick private thoughts and view them in a clean list.';
    case 'tpl_psycho_cybernetics':
      return 'A structured multi-page workspace for belief notes, a distraction-free 5–15 minute focus timer, and a daily wins log.';
    case 'tpl_second_brain':
      return 'Keep connected offline notes with [[WikiLink]] cross-links, clean search, and a rule-based key-point distiller.';
    case 'tpl_journal_hub':
      return 'A calm private multi-screen journal with prompt templates, personal tags, favorites, and offline search.';
    case 'tpl_today_pulse_card':
      return 'Contribute a safe Home Card displaying redacted daily progress counts and your next focus block window.';
    case 'tpl_cedar_appearance_pack':
      return 'Apply WCAG AA verified Cedar & Stone palettes, Editorial serif fonts, bounded motion, non-alarm chimes, and watch dial previews.';
    default:
      return 'Start from a safe offline layout and tailor the blocks to fit your daily routine.';
  }
}

export function describeBlockInPlainEnglish(nodeTypeOrId: string): string {
  switch (nodeTypeOrId) {
    case 'card':
      return 'Shows a helpful title and short message or reminder.';
    case 'container':
      return 'Groups related blocks together neatly inside one card section.';
    case 'form':
      return 'Lets you type or choose an answer and save it privately on this device.';
    case 'state_write':
      return 'Saves a quick choice or value locally inside this add-on.';
    case 'record_list':
      return 'Displays entries you previously saved inside this add-on.';
    case 'delete_record':
      return 'Adds a safe button to remove a saved entry after asking you to confirm.';
    case 'variable_set':
      return 'Updates an on-screen setting or toggle with a single tap.';
    case 'confirmation':
      return 'Asks you to confirm or cancel before continuing a step.';
    case 'navigate_route':
      return 'Opens another screen inside this multi-screen add-on.';
    case 'search_bar':
      return 'Lets you search and filter your saved notes offline.';
    case 'timer_countdown':
      return 'Starts a quiet, screen-only countdown timer (between 1 and 30 minutes).';
    case 'distill_note':
      return 'Pulls out key highlights from your note using fixed offline rules (no AI).';
    case 'wikilink_index':
      return 'Connects notes using [[Topic]] links and finds related notes offline.';
    default:
      return 'Interactive offline building block for your add-on.';
  }
}

export function describePermissionInPlainEnglish(capabilityId: string): string {
  switch (capabilityId) {
    case 'plugin.metadata':
      return 'Reads the add-on title and description you write here (stays on this device).';
    case 'plugin.storage':
      return 'Saves entries only inside this add-on’s private folder — never touches your alarms or main Cairn database.';
    case 'plugin.themeTokens':
      return 'Matches Cairn’s active calm theme colors and readable contrast automatically.';
    case 'plugin.localComputation':
      return 'Runs buttons, forms, timers, and rule checks offline right inside this screen.';
    case 'plugin.slot.contribute':
      return 'Lets this add-on show an isolated card inside an opt-in screen slot like Home or Growth.';
    case 'plugin.projection.todaySummary':
      return 'Shows anonymous daily totals (habits done and energy mode) — never private notes or alarm times.';
    case 'plugin.projection.timeBlockSummary':
      return 'Shows anonymous time-block minute totals and next window — never private task notes.';
    case 'plugin.command.queueSuggestion':
      return 'Suggests a gentle practice or focus block you can review and approve with one tap.';
    case 'plugin.command.openHostRoute':
      return 'Lets an add-on button open an approved tab like Today or Time Blocking after you tap it.';
    case 'plugin.appearance.themePack':
      return 'Provides a WCAG-checked light and dark palette with automatic safe contrast rollback.';
    case 'plugin.appearance.fontPack':
      return 'Selects built-in local typography presets and readable text size scaling (no downloads).';
    case 'plugin.appearance.motionPack':
      return 'Adjusts subtle animation timing while always obeying reduced-motion accessibility.';
    case 'plugin.media.audioPack':
      return 'Plays soft mindfulness bells offline without touching your wake-up or reminder alarms.';
    case 'plugin.media.ringtoneCatalog':
      return 'Lets you preview and pick non-alarm focus chime cues with explicit confirmation.';
    case 'plugin.appearance.watchCatalog':
      return 'Shows offline watch-face and dial layout previews inside Appearance Studio.';
    default:
      return `Permission ${capabilityId} runs strictly offline inside the add-on sandbox.`;
  }
}

export function explainIssueInPlainEnglish(issue: PluginValidationIssue): BuilderIssueExplanation {
  const technicalDetail = `[${issue.code}] ${issue.message}`;
  switch (issue.code) {
    case 'MISSING_DISPLAY_NAME':
    case 'MISSING_NAME':
      return {
        headline: 'Give your add-on a name.',
        fixHint: 'Go to Step 1 and type a friendly name such as "Evening Check-in".',
        technicalDetail,
      };
    case 'INVALID_PLUGIN_ID':
      return {
        headline: 'Add-on ID needs lowercase words separated by dots.',
        fixHint: 'Open Advanced Controls and use a format like org.cairn.evening-checkin.',
        technicalDetail,
      };
    case 'INVALID_VERSION':
      return {
        headline: 'Version number should look like 1.0.0.',
        fixHint: 'Open Advanced Controls and enter three numbers separated by dots (e.g. 1.0.0).',
        technicalDetail,
      };
    case 'EMPTY_GRAPH':
      return {
        headline: 'Your add-on needs at least one block.',
        fixHint: 'Go to Step 2 and add a Summary Card or Check-In Form.',
        technicalDetail,
      };
    case 'MISSING_NODE_TITLE':
      return {
        headline: 'One of your blocks has an empty title.',
        fixHint: 'Select that block in Step 2 and type a clear short title.',
        technicalDetail,
      };
    case 'UNKNOWN_FIELD_VAR':
    case 'FIELD_TYPE_MISMATCH':
    case 'UNKNOWN_CONDITION_VAR':
      return {
        headline: 'A form or rule points to a missing saved value.',
        fixHint: 'Check the block in Step 2 or open Advanced Controls to add or match its variable.',
        technicalDetail,
      };
    case 'EMPTY_ENUM_OPTIONS':
      return {
        headline: 'A multiple-choice field needs at least one option.',
        fixHint: 'Add two or more choices (for example: calm, steady) or remove the empty choice field.',
        technicalDetail,
      };
    case 'CAPABILITY_DENIED':
    case 'UNKNOWN_CAPABILITY':
    case 'UNDECLARED_CAPABILITY':
      return {
        headline: 'This add-on requests an unsafe or disallowed permission.',
        fixHint: 'Only offline display, theme, local calculation, and private storage permissions are allowed.',
        technicalDetail,
      };
    case 'MIN_TOUCH_TARGET_TOO_SMALL':
    case 'ACCESSIBILITY_MISSING_LABEL':
    case 'MISSING_EMPTY_STATE':
      return {
        headline: 'Make sure every button and list is easy to tap and read.',
        fixHint: 'Add a short block title and helpful empty-list message in Step 2.',
        technicalDetail,
      };
    case 'QUOTA_EXCEEDED':
    case 'PACKAGE_TOO_LARGE':
    case 'TOO_MANY_FILES':
    case 'TOO_MANY_NODES':
    case 'TOO_MANY_EDGES':
    case 'INVALID_STORAGE_QUOTA':
      return {
        headline: 'This add-on exceeds the safe size or timer limit.',
        fixHint: 'Keep countdown timers between 1 and 30 minutes, or remove unused blocks.',
        technicalDetail,
      };
    case 'GRAPH_CYCLE_PROHIBITED':
    case 'GRAPH_DEPTH_EXCEEDED':
    case 'SELF_LOOP':
    case 'BROKEN_CONNECTION':
    case 'PORT_TYPE_MISMATCH':
    case 'ORPHANED_NODE':
    case 'INVALID_PARENT_CHILD':
      return {
        headline: 'Two blocks are nested or linked in an invalid loop.',
        fixHint: 'Keep blocks in a simple top-to-bottom list or clear broken links in Advanced Controls.',
        technicalDetail,
      };
    case 'NETWORK_FORBIDDEN':
    case 'ALARMS_FORBIDDEN':
    case 'NOTIFICATIONS_FORBIDDEN':
    case 'BACKGROUND_FORBIDDEN':
    case 'FORBIDDEN_CONTENT':
    case 'HOST_BOUNDARY_VIOLATION':
      return {
        headline: 'Blocked for privacy: add-ons must stay 100% offline.',
        fixHint: 'Remove any web links, scripts, or host alarm/notification requests.',
        technicalDetail,
      };
    case 'MISSING_CONFIRMATION_PROMPT':
      return {
        headline: 'Delete actions must ask before removing an entry.',
        fixHint: 'Select your Delete block in Step 2 and enter a confirmation message.',
        technicalDetail,
      };
    default:
      return {
        headline:
          issue.severity === 'error'
            ? 'Something in this design needs a quick fix.'
            : 'Helpful tip before you install.',
        fixHint: issue.message,
        technicalDetail,
      };
  }
}
