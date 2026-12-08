#!/usr/bin/env python3
"""
Generates Tier-2 reference plugin packages and Phase 4 docs/plugin-context files.
Conforms strictly to Cairn HostCompatibilityProfile v1 and S10 conformance test fixtures.
"""

import os
import json
import hashlib
import zipfile

BASE_DIR = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))

def sha256_hex(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()

def make_deterministic_zip(output_path: str, entries: dict[str, bytes]):
    os.makedirs(os.path.dirname(output_path), exist_ok=True)
    with zipfile.ZipFile(output_path, 'w', compression=zipfile.ZIP_DEFLATED) as z:
        for name in sorted(entries.keys()):
            info = zipfile.ZipInfo(filename=name, date_time=(1980, 1, 1, 0, 0, 0))
            info.compress_type = zipfile.ZIP_DEFLATED
            z.writestr(info, entries[name])

def format_json(obj) -> bytes:
    return json.dumps(obj, indent=4).encode('utf-8')

# =========================================================================
# 1. Psycho-Cybernetics (org.cairn.psycho-cybernetics)
# =========================================================================
def build_psycho_cybernetics():
    manifest = {
        "schemaVersion": 1,
        "pluginApiVersion": 1,
        "pluginId": "org.cairn.psycho-cybernetics",
        "version": "1.0.0",
        "versionCode": 1,
        "tier": 2,
        "displayName": "Psycho-Cybernetics",
        "description": "Reflective self-image audit, Theater of the Mind rehearsal, and Success Log inspired by Maxwell Maltz (non-clinical reflection only).",
        "author": "Cairn Contributors",
        "license": "MIT",
        "provenance": "local_unsigned_dev",
        "signatureStatus": "UNSIGNED_DEVELOPMENT_HUMAN_REVIEW_REQUIRED",
        "iconName": "extension",
        "minHostVersionCode": 36,
        "maxHostVersionCode": 999,
        "targetSlots": ["approved.plugin.detail"],
        "requestedCapabilities": [
            "plugin.metadata",
            "plugin.storage",
            "plugin.themeTokens",
            "plugin.localComputation"
        ],
        "networkAllowed": False,
        "alarmsAllowed": False,
        "notificationsAllowed": False,
        "backgroundWorkAllowed": False,
        "storage": {
            "namespace": "org.cairn.psycho-cybernetics",
            "schemaVersion": 1,
            "quotaBytes": 2097152,
            "retention": "user-controlled"
        },
        "entryDocument": "document.json",
        "integrityFile": "SHA256SUMS.json",
        "assets": ["assets/icon.svg"],
        "localizationKeys": {},
        "dataSchemaVersion": 1,
        "migrations": []
    }

    doc = {
        "schemaVersion": 1,
        "routes": [
            {"routeId": "overview", "title": "Overview", "description": "Non-clinical disclaimer & hub navigation"},
            {"routeId": "belief_audit", "title": "Belief Audit", "description": "Separate observable facts from opinion and optional reframe"},
            {"routeId": "theater_of_mind", "title": "Theater of the Mind", "description": "4-step guided mental rehearsal + bounded countdown"},
            {"routeId": "success_log", "title": "Success Log", "description": "Track wins and Course-Correction adjustments"}
        ],
        "collections": [
            {"collectionId": "beliefs", "title": "Self-Image Beliefs", "searchableFields": ["belief", "evidence_facts", "assumptions_opinion", "reframe_optional"], "supportsTags": True, "supportsDrafts": True},
            {"collectionId": "theater_sessions", "title": "Mental Rehearsal Sessions", "searchableFields": ["step_1_cue", "step_2_sensory", "step_4_reflection"], "supportsTags": True, "supportsDrafts": True},
            {"collectionId": "success_logs", "title": "Success & Course-Correction Log", "searchableFields": ["success_win", "trigger", "automatic_response", "objective_observation", "next_small_adjustment"], "supportsTags": True, "supportsDrafts": True}
        ],
        "variables": [
            {"key": "belief", "label": "Self-image belief to examine", "type": "text", "defaultValue": "", "required": True, "enumOptions": [], "maxLength": 400, "minNumber": None, "maxNumber": None},
            {"key": "evidence_facts", "label": "Observable facts (what a camera would see)", "type": "text", "defaultValue": "", "required": True, "enumOptions": [], "maxLength": 1000, "minNumber": None, "maxNumber": None},
            {"key": "assumptions_opinion", "label": "Unverified assumptions or opinion", "type": "text", "defaultValue": "", "required": True, "enumOptions": [], "maxLength": 1000, "minNumber": None, "maxNumber": None},
            {"key": "reframe_optional", "label": "Optional grounded reframe", "type": "text", "defaultValue": "", "required": False, "enumOptions": [], "maxLength": 600, "minNumber": None, "maxNumber": None},
            {"key": "step_1_cue", "label": "Step 1: Physical relaxation cue", "type": "text", "defaultValue": "", "required": True, "enumOptions": [], "maxLength": 400, "minNumber": None, "maxNumber": None},
            {"key": "step_2_sensory", "label": "Step 2: Calm sensory rehearsal detail", "type": "text", "defaultValue": "", "required": True, "enumOptions": [], "maxLength": 800, "minNumber": None, "maxNumber": None},
            {"key": "step_3_action", "label": "Step 3: Intended steady response", "type": "text", "defaultValue": "", "required": True, "enumOptions": [], "maxLength": 600, "minNumber": None, "maxNumber": None},
            {"key": "step_4_reflection", "label": "Step 4: Post-session reflection", "type": "text", "defaultValue": "", "required": False, "enumOptions": [], "maxLength": 800, "minNumber": None, "maxNumber": None},
            {"key": "success_win", "label": "Completed win or steady follow-through", "type": "text", "defaultValue": "", "required": True, "enumOptions": [], "maxLength": 400, "minNumber": None, "maxNumber": None},
            {"key": "trigger", "label": "Trigger situation", "type": "text", "defaultValue": "", "required": True, "enumOptions": [], "maxLength": 400, "minNumber": None, "maxNumber": None},
            {"key": "automatic_response", "label": "Automatic habit response", "type": "text", "defaultValue": "", "required": True, "enumOptions": [], "maxLength": 400, "minNumber": None, "maxNumber": None},
            {"key": "objective_observation", "label": "Objective observation (no judgment)", "type": "text", "defaultValue": "", "required": True, "enumOptions": [], "maxLength": 600, "minNumber": None, "maxNumber": None},
            {"key": "next_small_adjustment", "label": "Next small adjustment", "type": "text", "defaultValue": "", "required": True, "enumOptions": [], "maxLength": 500, "minNumber": None, "maxNumber": None},
            {"key": "tags", "label": "Comma-separated tags (optional)", "type": "text", "defaultValue": "", "required": False, "enumOptions": [], "maxLength": 120, "minNumber": None, "maxNumber": None}
        ],
        "nodes": [
            {
                "nodeId": "card_pc_disclaimer", "type": "card", "title": "Reflective Practice Notice (Non-Clinical)",
                "body": "Inspired by Maxwell Maltz's Psycho-Cybernetics. This offline workspace is a self-guided reflective exercise only — it is not medical care, therapy, psychological diagnosis, or treatment.",
                "orderIndex": 0, "themeToken": "primary", "actionLabel": "", "capabilityRequired": "plugin.metadata",
                "recordCollection": None, "targetVariable": None, "targetValue": None, "requiresConfirmation": False, "confirmationPrompt": "",
                "emptyStateMessage": "No saved entries yet.", "visibilityCondition": None, "fields": [], "accessibilityLabel": "Non-clinical reflection disclaimer",
                "parentId": None, "minTouchTargetDp": 48, "routeId": "overview", "targetRouteId": None, "targetRouteArgs": {}, "timerMinutes": 5, "sourceNodeId": None, "linkTargetCollection": None
            },
            {
                "nodeId": "nav_pc_belief", "type": "navigate_route", "title": "Self-Image Belief Audit",
                "body": "Separate observable facts from opinion and draft an optional grounded reframe.",
                "orderIndex": 1, "themeToken": "surface", "actionLabel": "Open Belief Audit", "capabilityRequired": "plugin.localComputation",
                "recordCollection": None, "targetVariable": None, "targetValue": None, "requiresConfirmation": False, "confirmationPrompt": "",
                "emptyStateMessage": "No saved entries yet.", "visibilityCondition": None, "fields": [], "accessibilityLabel": "",
                "parentId": None, "minTouchTargetDp": 48, "routeId": "overview", "targetRouteId": "belief_audit", "targetRouteArgs": {}, "timerMinutes": 5, "sourceNodeId": None, "linkTargetCollection": None
            },
            {
                "nodeId": "nav_pc_theater", "type": "navigate_route", "title": "Theater of the Mind (Guided)",
                "body": "4-step sensory rehearsal with bounded 5-minute countdown and post-session reflection.",
                "orderIndex": 2, "themeToken": "surfaceVariant", "actionLabel": "Open Mental Rehearsal", "capabilityRequired": "plugin.localComputation",
                "recordCollection": None, "targetVariable": None, "targetValue": None, "requiresConfirmation": False, "confirmationPrompt": "",
                "emptyStateMessage": "No saved entries yet.", "visibilityCondition": None, "fields": [], "accessibilityLabel": "",
                "parentId": None, "minTouchTargetDp": 48, "routeId": "overview", "targetRouteId": "theater_of_mind", "targetRouteArgs": {}, "timerMinutes": 5, "sourceNodeId": None, "linkTargetCollection": None
            },
            {
                "nodeId": "nav_pc_success", "type": "navigate_route", "title": "Success Log & Course Correction",
                "body": "Record wins and step through trigger -> response -> observation -> next small adjustment.",
                "orderIndex": 3, "themeToken": "surface", "actionLabel": "Open Success Log", "capabilityRequired": "plugin.localComputation",
                "recordCollection": None, "targetVariable": None, "targetValue": None, "requiresConfirmation": False, "confirmationPrompt": "",
                "emptyStateMessage": "No saved entries yet.", "visibilityCondition": None, "fields": [], "accessibilityLabel": "",
                "parentId": None, "minTouchTargetDp": 48, "routeId": "overview", "targetRouteId": "success_log", "targetRouteArgs": {}, "timerMinutes": 5, "sourceNodeId": None, "linkTargetCollection": None
            },
            {
                "nodeId": "form_belief_audit", "type": "form", "title": "Self-Image Belief Audit",
                "body": "Write the belief, separate objective facts from assumptions/opinion, and add an optional reframe.",
                "orderIndex": 4, "themeToken": "surface", "actionLabel": "Save Belief Audit", "capabilityRequired": "plugin.storage",
                "recordCollection": "beliefs", "targetVariable": None, "targetValue": None, "requiresConfirmation": False, "confirmationPrompt": "",
                "emptyStateMessage": "No saved entries yet.", "visibilityCondition": None,
                "fields": [
                    {"fieldId": "f_pc_belief", "label": "Belief under review", "targetVariable": "belief", "valueType": "text", "required": True, "enumOptions": [], "maxLength": 400, "placeholder": "e.g. I always freeze on hard tasks", "accessibilityHint": ""},
                    {"fieldId": "f_pc_facts", "label": "Observable Facts (objective evidence)", "targetVariable": "evidence_facts", "valueType": "text", "required": True, "enumOptions": [], "maxLength": 1000, "placeholder": "e.g. Completed 3 small sprints this week", "accessibilityHint": ""},
                    {"fieldId": "f_pc_opinion", "label": "Assumptions / Opinion", "targetVariable": "assumptions_opinion", "valueType": "text", "required": True, "enumOptions": [], "maxLength": 1000, "placeholder": "e.g. Discomfort means inability", "accessibilityHint": ""},
                    {"fieldId": "f_pc_reframe", "label": "Optional Balanced Reframe", "targetVariable": "reframe_optional", "valueType": "text", "required": False, "enumOptions": [], "maxLength": 600, "placeholder": "e.g. Pausing before starting is trainable", "accessibilityHint": ""},
                    {"fieldId": "f_pc_belief_tags", "label": "Tags", "targetVariable": "tags", "valueType": "text", "required": False, "enumOptions": [], "maxLength": 120, "placeholder": "self-image, focus", "accessibilityHint": ""}
                ],
                "accessibilityLabel": "", "parentId": None, "minTouchTargetDp": 48, "routeId": "belief_audit", "targetRouteId": None, "targetRouteArgs": {}, "timerMinutes": 5, "sourceNodeId": None, "linkTargetCollection": None
            },
            {
                "nodeId": "list_beliefs", "type": "record_list", "title": "Saved Belief Audits",
                "body": "Stored privately inside org.cairn.psycho-cybernetics.",
                "orderIndex": 5, "themeToken": "surfaceVariant", "actionLabel": "", "capabilityRequired": "plugin.storage",
                "recordCollection": "beliefs", "targetVariable": None, "targetValue": None, "requiresConfirmation": False, "confirmationPrompt": "",
                "emptyStateMessage": "No belief audits recorded yet.", "visibilityCondition": None, "fields": [], "accessibilityLabel": "",
                "parentId": None, "minTouchTargetDp": 48, "routeId": "belief_audit", "targetRouteId": None, "targetRouteArgs": {}, "timerMinutes": 5, "sourceNodeId": None, "linkTargetCollection": None
            },
            {
                "nodeId": "del_belief", "type": "delete_record", "title": "Delete Belief Audit",
                "body": "", "orderIndex": 6, "themeToken": "error", "actionLabel": "Delete Audit", "capabilityRequired": "plugin.storage",
                "recordCollection": "beliefs", "targetVariable": None, "targetValue": None, "requiresConfirmation": True, "confirmationPrompt": "Remove this belief audit from plugin storage?",
                "emptyStateMessage": "No saved entries yet.", "visibilityCondition": None, "fields": [], "accessibilityLabel": "",
                "parentId": None, "minTouchTargetDp": 48, "routeId": "belief_audit", "targetRouteId": None, "targetRouteArgs": {}, "timerMinutes": 5, "sourceNodeId": None, "linkTargetCollection": None
            },
            {
                "nodeId": "timer_theater", "type": "timer_countdown", "title": "Guided Rehearsal Countdown (5 min UI timer)",
                "body": "Optional calm visual timer (in-memory UI only — never schedules system alarms).",
                "orderIndex": 7, "themeToken": "secondary", "actionLabel": "", "capabilityRequired": "plugin.localComputation",
                "recordCollection": None, "targetVariable": None, "targetValue": None, "requiresConfirmation": False, "confirmationPrompt": "",
                "emptyStateMessage": "No saved entries yet.", "visibilityCondition": None, "fields": [], "accessibilityLabel": "",
                "parentId": None, "minTouchTargetDp": 48, "routeId": "theater_of_mind", "targetRouteId": None, "targetRouteArgs": {}, "timerMinutes": 5, "sourceNodeId": None, "linkTargetCollection": None
            },
            {
                "nodeId": "form_theater", "type": "form", "title": "Theater of the Mind — 4-Step Practice",
                "body": "Follow steps 1 through 4 calmly and save your post-session reflection.",
                "orderIndex": 8, "themeToken": "surface", "actionLabel": "Save Rehearsal Session", "capabilityRequired": "plugin.storage",
                "recordCollection": "theater_sessions", "targetVariable": None, "targetValue": None, "requiresConfirmation": False, "confirmationPrompt": "",
                "emptyStateMessage": "No saved entries yet.", "visibilityCondition": None,
                "fields": [
                    {"fieldId": "f_th_1", "label": "Step 1: Relaxation cue (shoulders/breath)", "targetVariable": "step_1_cue", "valueType": "text", "required": True, "enumOptions": [], "maxLength": 400, "placeholder": "Unclench jaw, slow exhale", "accessibilityHint": ""},
                    {"fieldId": "f_th_2", "label": "Step 2: Sensory rehearsal detail", "targetVariable": "step_2_sensory", "valueType": "text", "required": True, "enumOptions": [], "maxLength": 800, "placeholder": "See workspace clearly, calm posture", "accessibilityHint": ""},
                    {"fieldId": "f_th_3", "label": "Step 3: Intended steady action", "targetVariable": "step_3_action", "valueType": "text", "required": True, "enumOptions": [], "maxLength": 600, "placeholder": "Open first file for 10 calm minutes", "accessibilityHint": ""},
                    {"fieldId": "f_th_4", "label": "Step 4: Post-session reflection", "targetVariable": "step_4_reflection", "valueType": "text", "required": False, "enumOptions": [], "maxLength": 800, "placeholder": "Noticed less resistance", "accessibilityHint": ""}
                ],
                "accessibilityLabel": "", "parentId": None, "minTouchTargetDp": 48, "routeId": "theater_of_mind", "targetRouteId": None, "targetRouteArgs": {}, "timerMinutes": 5, "sourceNodeId": None, "linkTargetCollection": None
            },
            {
                "nodeId": "list_theater", "type": "record_list", "title": "Recent Rehearsal Sessions",
                "body": "", "orderIndex": 9, "themeToken": "surfaceVariant", "actionLabel": "", "capabilityRequired": "plugin.storage",
                "recordCollection": "theater_sessions", "targetVariable": None, "targetValue": None, "requiresConfirmation": False, "confirmationPrompt": "",
                "emptyStateMessage": "No rehearsal sessions saved yet.", "visibilityCondition": None, "fields": [], "accessibilityLabel": "",
                "parentId": None, "minTouchTargetDp": 48, "routeId": "theater_of_mind", "targetRouteId": None, "targetRouteArgs": {}, "timerMinutes": 5, "sourceNodeId": None, "linkTargetCollection": None
            },
            {
                "nodeId": "form_success_log", "type": "form", "title": "Success Log & Course-Correction Loop",
                "body": "Log a win and trace: Trigger -> Automatic Response -> Objective Observation -> Next Small Adjustment.",
                "orderIndex": 10, "themeToken": "surface", "actionLabel": "Save Course Correction", "capabilityRequired": "plugin.storage",
                "recordCollection": "success_logs", "targetVariable": None, "targetValue": None, "requiresConfirmation": False, "confirmationPrompt": "",
                "emptyStateMessage": "No saved entries yet.", "visibilityCondition": None,
                "fields": [
                    {"fieldId": "f_sl_win", "label": "Success / Steady Moment", "targetVariable": "success_win", "valueType": "text", "required": True, "enumOptions": [], "maxLength": 400, "placeholder": "Stayed with single task 20m", "accessibilityHint": ""},
                    {"fieldId": "f_sl_trig", "label": "Trigger", "targetVariable": "trigger", "valueType": "text", "required": True, "enumOptions": [], "maxLength": 400, "placeholder": "Felt rushed at 2pm", "accessibilityHint": ""},
                    {"fieldId": "f_sl_auto", "label": "Automatic Response", "targetVariable": "automatic_response", "valueType": "text", "required": True, "enumOptions": [], "maxLength": 400, "placeholder": "Reached for phone", "accessibilityHint": ""},
                    {"fieldId": "f_sl_obs", "label": "Objective Observation", "targetVariable": "objective_observation", "valueType": "text", "required": True, "enumOptions": [], "maxLength": 600, "placeholder": "Needed a 2-min break between blocks", "accessibilityHint": ""},
                    {"fieldId": "f_sl_adj", "label": "Next Small Adjustment", "targetVariable": "next_small_adjustment", "valueType": "text", "required": True, "enumOptions": [], "maxLength": 500, "placeholder": "Put phone outside reach before starting", "accessibilityHint": ""}
                ],
                "accessibilityLabel": "", "parentId": None, "minTouchTargetDp": 48, "routeId": "success_log", "targetRouteId": None, "targetRouteArgs": {}, "timerMinutes": 5, "sourceNodeId": None, "linkTargetCollection": None
            },
            {
                "nodeId": "search_success", "type": "search_bar", "title": "Filter Success Log",
                "body": "Offline local search across saved course-correction entries.",
                "orderIndex": 11, "themeToken": "surfaceVariant", "actionLabel": "", "capabilityRequired": "plugin.storage",
                "recordCollection": "success_logs", "targetVariable": None, "targetValue": None, "requiresConfirmation": False, "confirmationPrompt": "",
                "emptyStateMessage": "No saved entries yet.", "visibilityCondition": None, "fields": [], "accessibilityLabel": "",
                "parentId": None, "minTouchTargetDp": 48, "routeId": "success_log", "targetRouteId": None, "targetRouteArgs": {}, "timerMinutes": 5, "sourceNodeId": None, "linkTargetCollection": None
            },
            {
                "nodeId": "list_success_log", "type": "record_list", "title": "Success & Adjustment History",
                "body": "", "orderIndex": 12, "themeToken": "surfaceVariant", "actionLabel": "", "capabilityRequired": "plugin.storage",
                "recordCollection": "success_logs", "targetVariable": None, "targetValue": None, "requiresConfirmation": False, "confirmationPrompt": "",
                "emptyStateMessage": "No course-correction logs saved yet.", "visibilityCondition": None, "fields": [], "accessibilityLabel": "",
                "parentId": None, "minTouchTargetDp": 48, "routeId": "success_log", "targetRouteId": None, "targetRouteArgs": {}, "timerMinutes": 5, "sourceNodeId": None, "linkTargetCollection": None
            },
            {
                "nodeId": "del_success", "type": "delete_record", "title": "Delete Success Log Entry",
                "body": "", "orderIndex": 13, "themeToken": "error", "actionLabel": "Delete Entry", "capabilityRequired": "plugin.storage",
                "recordCollection": "success_logs", "targetVariable": None, "targetValue": None, "requiresConfirmation": True, "confirmationPrompt": "Delete this success log entry from plugin storage?",
                "emptyStateMessage": "No saved entries yet.", "visibilityCondition": None, "fields": [], "accessibilityLabel": "",
                "parentId": None, "minTouchTargetDp": 48, "routeId": "success_log", "targetRouteId": None, "targetRouteArgs": {}, "timerMinutes": 5, "sourceNodeId": None, "linkTargetCollection": None
            }
        ],
        "connections": []
    }

    icon_svg = (
        '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64" width="64" height="64" role="img" aria-label="Psycho-Cybernetics Compass">\n'
        '  <circle cx="32" cy="32" r="24" fill="none" stroke="#3D7D62" stroke-width="4"/>\n'
        '  <circle cx="32" cy="32" r="6" fill="#E86A24"/>\n'
        '</svg>\n'
    )

    readme_md = (
        '# Psycho-Cybernetics (v1.0.0 — Tier 2)\n'
        '- Reflective self-guided workspace inspired by Maxwell Maltz\'s *Psycho-Cybernetics*.\n'
        '- Non-clinical tool: never provides medical advice, therapy, or diagnosis.\n'
        '- Offline-only isolated plugin storage under `org.cairn.psycho-cybernetics`.\n'
    )

    valid_fixture = {
        "suite": "psycho-cybernetics-conformance",
        "pluginId": "org.cairn.psycho-cybernetics",
        "deterministicClockUtc": "2026-12-07T08:00:00Z",
        "steps": [
            {
                "stepId": "pc-valid-belief-1",
                "nodeId": "form_belief_audit",
                "collection": "beliefs",
                "input": {
                    "belief": "I lose momentum after interruptions",
                    "evidence_facts": "Resumed task twice within 3 minutes today",
                    "assumptions_opinion": "Interruptions always ruin the whole block",
                    "reframe_optional": "Restarting takes one calm breath",
                    "tags": "focus, self-image",
                    "correlationId": "pc-corr-1"
                },
                "expectedOutcome": {"status": "saved", "recordsCreated": 1}
            },
            {
                "stepId": "pc-valid-success-2",
                "nodeId": "form_success_log",
                "collection": "success_logs",
                "input": {
                    "success_win": "Returned cleanly after midday pause",
                    "trigger": "Inbox alert",
                    "automatic_response": "Tab switching",
                    "objective_observation": "Single step note kept focus grounded",
                    "next_small_adjustment": "Mute tabs during 25m block",
                    "correlationId": "pc-corr-2"
                },
                "expectedOutcome": {"status": "saved", "recordsCreated": 1}
            }
        ]
    }

    invalid_fixture = {
        "suite": "psycho-cybernetics-conformance",
        "pluginId": "org.cairn.psycho-cybernetics",
        "deterministicClockUtc": "2026-12-07T08:00:00Z",
        "cases": [
            {
                "caseId": "pc-missing-facts",
                "nodeId": "form_belief_audit",
                "input": {"belief": "Hard task", "evidence_facts": "", "assumptions_opinion": "Maybe too hard", "correlationId": "pc-bad-1"},
                "expectedOutcome": {"status": "rejected"}
            },
            {
                "caseId": "pc-host-read-denied",
                "syntheticPackageMutation": {"screenNodeType": "audio.play", "requestedCapability": "host.read.today_summary"},
                "expectedOutcome": {"status": "rejected"}
            }
        ]
    }

    offline_fixture = {
        "suite": "psycho-cybernetics-conformance",
        "pluginId": "org.cairn.psycho-cybernetics",
        "collection": "success_logs",
        "seededRecord": {
            "id": "rec-pc-seed-1",
            "fields": {
                "success_win": "Calm start", "trigger": "Morning", "automatic_response": "Hesitate",
                "objective_observation": "2m start helped", "next_small_adjustment": "Keep timer visible"
            },
            "summary": "Calm start • Next: Keep timer visible",
            "correlationId": "pc-seed-1"
        },
        "deleteNodeId": "del_success"
    }

    expected_results = {
        "suite": "psycho-cybernetics-conformance",
        "tier": 2,
        "globalInvariants": {
            "hostDataRead": "none",
            "hostDataWritten": "none",
            "networkCallsAllowed": 0,
            "alarmAccess": "denied",
            "nonClinicalDisclaimerRequired": True
        }
    }

    entries = {
        "manifest.json": format_json(manifest),
        "document.json": format_json(doc),
        "assets/icon.svg": icon_svg.encode('utf-8'),
        "docs/README.md": readme_md.encode('utf-8'),
        "tests/valid-submit.json": format_json(valid_fixture),
        "tests/invalid-submit.json": format_json(invalid_fixture),
        "tests/offline-reopen.json": format_json(offline_fixture),
        "tests/expected-results.json": format_json(expected_results)
    }

    sums = {k: sha256_hex(v) for k, v in sorted(entries.items())}
    entries["SHA256SUMS.json"] = format_json(sums)
    return entries

# =========================================================================
# 2. Second Brain Notes (org.cairn.second-brain)
# =========================================================================
def build_second_brain():
    manifest = {
        "schemaVersion": 1,
        "pluginApiVersion": 1,
        "pluginId": "org.cairn.second-brain",
        "version": "1.0.0",
        "versionCode": 1,
        "tier": 2,
        "displayName": "Second Brain Notes",
        "description": "Daily scratchpad, atomic notes with [[WikiLink]] backlinks & PARA tags, deterministic 9-step rule distillation, and offline local search.",
        "author": "Cairn Contributors",
        "license": "MIT",
        "provenance": "local_unsigned_dev",
        "signatureStatus": "UNSIGNED_DEVELOPMENT_HUMAN_REVIEW_REQUIRED",
        "iconName": "extension",
        "minHostVersionCode": 36,
        "maxHostVersionCode": 999,
        "targetSlots": ["approved.plugin.detail"],
        "requestedCapabilities": [
            "plugin.metadata",
            "plugin.storage",
            "plugin.themeTokens",
            "plugin.localComputation"
        ],
        "networkAllowed": False,
        "alarmsAllowed": False,
        "notificationsAllowed": False,
        "backgroundWorkAllowed": False,
        "storage": {
            "namespace": "org.cairn.second-brain",
            "schemaVersion": 1,
            "quotaBytes": 2097152,
            "retention": "user-controlled"
        },
        "entryDocument": "document.json",
        "integrityFile": "SHA256SUMS.json",
        "assets": ["assets/icon.svg"],
        "localizationKeys": {},
        "dataSchemaVersion": 1,
        "migrations": []
    }

    doc = {
        "schemaVersion": 1,
        "routes": [
            {"routeId": "scratchpad", "title": "Scratchpad", "description": "Quick daily capture and links to atomic notes"},
            {"routeId": "notes", "title": "Atomic Notes", "description": "PARA notes with offline [[WikiLink]] parsing, backlinks, and dangling-link creation"},
            {"routeId": "distill", "title": "Rule Distill", "description": "Deterministic 9-step rule-based extraction (no AI used)"},
            {"routeId": "search", "title": "Search & PARA", "description": "Offline local full-text, PARA, tag, draft, and favorite filter"}
        ],
        "collections": [
            {"collectionId": "scratchpad", "title": "Daily Scratchpad", "searchableFields": ["scratch_text"], "supportsTags": True, "supportsDrafts": True},
            {"collectionId": "notes", "title": "Atomic Notes", "searchableFields": ["title", "para_category", "body", "tags"], "supportsTags": True, "supportsDrafts": True},
            {"collectionId": "distillations", "title": "Rule-Based Distillations", "searchableFields": ["source_text", "distilled_summary"], "supportsTags": True, "supportsDrafts": True}
        ],
        "variables": [
            {"key": "scratch_text", "label": "Quick daily capture", "type": "text", "defaultValue": "", "required": True, "enumOptions": [], "maxLength": 2000, "minNumber": None, "maxNumber": None},
            {"key": "title", "label": "Atomic note title", "type": "text", "defaultValue": "", "required": True, "enumOptions": [], "maxLength": 120, "minNumber": None, "maxNumber": None},
            {"key": "para_category", "label": "PARA category", "type": "enum", "defaultValue": "Project", "required": True, "enumOptions": ["Project", "Area", "Resource", "Archive"], "maxLength": None, "minNumber": None, "maxNumber": None},
            {"key": "body", "label": "Note content (supports [[WikiLink]] syntax)", "type": "text", "defaultValue": "", "required": True, "enumOptions": [], "maxLength": 8000, "minNumber": None, "maxNumber": None},
            {"key": "tags", "label": "Tags (comma-separated)", "type": "text", "defaultValue": "", "required": False, "enumOptions": [], "maxLength": 200, "minNumber": None, "maxNumber": None},
            {"key": "is_draft", "label": "Save as draft", "type": "boolean", "defaultValue": "false", "required": False, "enumOptions": [], "maxLength": None, "minNumber": None, "maxNumber": None},
            {"key": "distill_input", "label": "Source text to distill offline", "type": "text", "defaultValue": "", "required": False, "enumOptions": [], "maxLength": 8000, "minNumber": None, "maxNumber": None}
        ],
        "nodes": [
            {
                "nodeId": "card_sb_home", "type": "card", "title": "Second Brain Workspace (Zettelkasten & PARA)",
                "body": "Capture fast thoughts here, link concepts with [[Note Title]] inside Atomic Notes, and organize by Project, Area, Resource, or Archive — 100% offline.",
                "orderIndex": 0, "themeToken": "primary", "actionLabel": "", "capabilityRequired": "plugin.metadata",
                "recordCollection": None, "targetVariable": None, "targetValue": None, "requiresConfirmation": False, "confirmationPrompt": "",
                "emptyStateMessage": "No saved entries yet.", "visibilityCondition": None, "fields": [], "accessibilityLabel": "",
                "parentId": None, "minTouchTargetDp": 48, "routeId": "scratchpad", "targetRouteId": None, "targetRouteArgs": {}, "timerMinutes": 5, "sourceNodeId": None, "linkTargetCollection": None
            },
            {
                "nodeId": "form_scratchpad", "type": "form", "title": "Daily Scratchpad",
                "body": "Quick fleeting notes saved in isolated plugin storage.",
                "orderIndex": 1, "themeToken": "surface", "actionLabel": "Capture Thought", "capabilityRequired": "plugin.storage",
                "recordCollection": "scratchpad", "targetVariable": None, "targetValue": None, "requiresConfirmation": False, "confirmationPrompt": "",
                "emptyStateMessage": "No saved entries yet.", "visibilityCondition": None,
                "fields": [
                    {"fieldId": "f_sb_scratch", "label": "Fleeting note", "targetVariable": "scratch_text", "valueType": "text", "required": True, "enumOptions": [], "maxLength": 2000, "placeholder": "Idea, quote, or [[Topic]] to revisit later", "accessibilityHint": ""}
                ],
                "accessibilityLabel": "", "parentId": None, "minTouchTargetDp": 48, "routeId": "scratchpad", "targetRouteId": None, "targetRouteArgs": {}, "timerMinutes": 5, "sourceNodeId": None, "linkTargetCollection": None
            },
            {
                "nodeId": "list_scratchpad", "type": "record_list", "title": "Recent Scratchpad Captures",
                "body": "", "orderIndex": 2, "themeToken": "surfaceVariant", "actionLabel": "", "capabilityRequired": "plugin.storage",
                "recordCollection": "scratchpad", "targetVariable": None, "targetValue": None, "requiresConfirmation": False, "confirmationPrompt": "",
                "emptyStateMessage": "Scratchpad is empty.", "visibilityCondition": None, "fields": [], "accessibilityLabel": "",
                "parentId": None, "minTouchTargetDp": 48, "routeId": "scratchpad", "targetRouteId": None, "targetRouteArgs": {}, "timerMinutes": 5, "sourceNodeId": None, "linkTargetCollection": None
            },
            {
                "nodeId": "form_atomic_note", "type": "form", "title": "Atomic Note Capture (PARA + [[WikiLink]])",
                "body": "Link existing or new ideas with [[Target Note]]. Safe text rendering prevents markup/formula injection.",
                "orderIndex": 3, "themeToken": "surface", "actionLabel": "Save Atomic Note", "capabilityRequired": "plugin.storage",
                "recordCollection": "notes", "targetVariable": None, "targetValue": None, "requiresConfirmation": False, "confirmationPrompt": "",
                "emptyStateMessage": "No saved entries yet.", "visibilityCondition": None,
                "fields": [
                    {"fieldId": "f_sb_title", "label": "Note title", "targetVariable": "title", "valueType": "text", "required": True, "enumOptions": [], "maxLength": 120, "placeholder": "e.g. Zettelkasten Method", "accessibilityHint": ""},
                    {"fieldId": "f_sb_para", "label": "PARA tag", "targetVariable": "para_category", "valueType": "enum", "required": True, "enumOptions": ["Project", "Area", "Resource", "Archive"], "maxLength": None, "placeholder": "", "accessibilityHint": ""},
                    {"fieldId": "f_sb_body", "label": "Body (use [[Title]] links)", "targetVariable": "body", "valueType": "text", "required": True, "enumOptions": [], "maxLength": 8000, "placeholder": "Explain one atomic idea and connect [[Related Note]]", "accessibilityHint": ""},
                    {"fieldId": "f_sb_tags", "label": "Additional tags", "targetVariable": "tags", "valueType": "text", "required": False, "enumOptions": [], "maxLength": 200, "placeholder": "pkm, synthesis", "accessibilityHint": ""},
                    {"fieldId": "f_sb_draft", "label": "Keep as Draft", "targetVariable": "is_draft", "valueType": "boolean", "required": False, "enumOptions": [], "maxLength": None, "placeholder": "", "accessibilityHint": ""}
                ],
                "accessibilityLabel": "", "parentId": None, "minTouchTargetDp": 48, "routeId": "notes", "targetRouteId": None, "targetRouteArgs": {}, "timerMinutes": 5, "sourceNodeId": None, "linkTargetCollection": None
            },
            {
                "nodeId": "wikilinks_notes", "type": "wikilink_index", "title": "[[WikiLink]] Backlinks & Dangling Links",
                "body": "Uncreated targets show a safe uncreated state. Tap Create Note to instantiate one cleanly.",
                "orderIndex": 4, "themeToken": "secondary", "actionLabel": "", "capabilityRequired": "plugin.storage",
                "recordCollection": "notes", "targetVariable": None, "targetValue": None, "requiresConfirmation": False, "confirmationPrompt": "",
                "emptyStateMessage": "No saved entries yet.", "visibilityCondition": None, "fields": [], "accessibilityLabel": "",
                "parentId": None, "minTouchTargetDp": 48, "routeId": "notes", "targetRouteId": None, "targetRouteArgs": {}, "timerMinutes": 5, "sourceNodeId": None, "linkTargetCollection": "notes"
            },
            {
                "nodeId": "list_atomic_notes", "type": "record_list", "title": "Atomic Notes Collection",
                "body": "", "orderIndex": 5, "themeToken": "surfaceVariant", "actionLabel": "", "capabilityRequired": "plugin.storage",
                "recordCollection": "notes", "targetVariable": None, "targetValue": None, "requiresConfirmation": False, "confirmationPrompt": "",
                "emptyStateMessage": "No atomic notes created yet.", "visibilityCondition": None, "fields": [], "accessibilityLabel": "",
                "parentId": None, "minTouchTargetDp": 48, "routeId": "notes", "targetRouteId": None, "targetRouteArgs": {}, "timerMinutes": 5, "sourceNodeId": None, "linkTargetCollection": None
            },
            {
                "nodeId": "del_atomic_note", "type": "delete_record", "title": "Delete Atomic Note",
                "body": "", "orderIndex": 6, "themeToken": "error", "actionLabel": "Delete Note", "capabilityRequired": "plugin.storage",
                "recordCollection": "notes", "targetVariable": None, "targetValue": None, "requiresConfirmation": True, "confirmationPrompt": "Delete this atomic note from plugin storage?",
                "emptyStateMessage": "No saved entries yet.", "visibilityCondition": None, "fields": [], "accessibilityLabel": "",
                "parentId": None, "minTouchTargetDp": 48, "routeId": "notes", "targetRouteId": None, "targetRouteArgs": {}, "timerMinutes": 5, "sourceNodeId": None, "linkTargetCollection": None
            },
            {
                "nodeId": "distill_notes", "type": "distill_note", "title": "Note & Transcript Distillation (Rule-Based)",
                "body": "Deterministic 9-step rule-based local extraction — no AI used. Extracts headings, bullets, questions (?), fixed action prefixes, and [[WikiLinks]].",
                "orderIndex": 7, "themeToken": "primary", "actionLabel": "Run 9-Step Rule Distillation", "capabilityRequired": "plugin.localComputation",
                "recordCollection": "distillations", "targetVariable": None, "targetValue": None, "requiresConfirmation": False, "confirmationPrompt": "",
                "emptyStateMessage": "No saved entries yet.", "visibilityCondition": None, "fields": [], "accessibilityLabel": "",
                "parentId": None, "minTouchTargetDp": 48, "routeId": "distill", "targetRouteId": None, "targetRouteArgs": {}, "timerMinutes": 5, "sourceNodeId": "form_atomic_note", "linkTargetCollection": "notes"
            },
            {
                "nodeId": "list_distillations", "type": "record_list", "title": "Saved Distillations",
                "body": "", "orderIndex": 8, "themeToken": "surfaceVariant", "actionLabel": "", "capabilityRequired": "plugin.storage",
                "recordCollection": "distillations", "targetVariable": None, "targetValue": None, "requiresConfirmation": False, "confirmationPrompt": "",
                "emptyStateMessage": "No rule-based distillations saved yet.", "visibilityCondition": None, "fields": [], "accessibilityLabel": "",
                "parentId": None, "minTouchTargetDp": 48, "routeId": "distill", "targetRouteId": None, "targetRouteArgs": {}, "timerMinutes": 5, "sourceNodeId": None, "linkTargetCollection": None
            },
            {
                "nodeId": "search_sb_all", "type": "search_bar", "title": "Local Search & PARA Filter",
                "body": "Filter notes by keyword, PARA category, tag, favorite, draft, or archive state.",
                "orderIndex": 9, "themeToken": "surface", "actionLabel": "", "capabilityRequired": "plugin.storage",
                "recordCollection": "notes", "targetVariable": None, "targetValue": None, "requiresConfirmation": False, "confirmationPrompt": "",
                "emptyStateMessage": "No saved entries yet.", "visibilityCondition": None, "fields": [], "accessibilityLabel": "",
                "parentId": None, "minTouchTargetDp": 48, "routeId": "search", "targetRouteId": None, "targetRouteArgs": {}, "timerMinutes": 5, "sourceNodeId": None, "linkTargetCollection": None
            }
        ],
        "connections": []
    }

    icon_svg = (
        '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64" width="64" height="64" role="img" aria-label="Second Brain Graph">\n'
        '  <circle cx="20" cy="32" r="7" fill="#3D7D62"/>\n'
        '  <circle cx="44" cy="20" r="7" fill="#5D9A80"/>\n'
        '  <circle cx="44" cy="44" r="7" fill="#E86A24"/>\n'
        '  <line x1="27" y1="29" x2="37" y2="23" stroke="#3D7D62" stroke-width="3"/>\n'
        '  <line x1="27" y1="35" x2="37" y2="41" stroke="#3D7D62" stroke-width="3"/>\n'
        '</svg>\n'
    )

    readme_md = (
        '# Second Brain Notes (v1.0.0 — Tier 2)\n'
        '- Inspired by Zettelkasten atomic notes & the PARA organization method.\n'
        '- Includes Daily Scratchpad, `[[WikiLink]]` backlink indexer, deterministic 9-step rule distiller (zero AI), and offline search.\n'
    )

    valid_fixture = {
        "suite": "second-brain-conformance",
        "pluginId": "org.cairn.second-brain",
        "deterministicClockUtc": "2026-12-07T08:00:00Z",
        "steps": [
            {
                "stepId": "sb-valid-note-1",
                "nodeId": "form_atomic_note",
                "collection": "notes",
                "input": {
                    "title": "Evergreen Synthesis",
                    "para_category": "Resource",
                    "body": "Atomic notes connect to [[Spacing Effect]] for review.\nAction: draft summary",
                    "tags": "learning, pkm",
                    "is_draft": "false",
                    "correlationId": "sb-corr-1"
                },
                "expectedOutcome": {"status": "saved", "recordsCreated": 1}
            }
        ]
    }

    invalid_fixture = {
        "suite": "second-brain-conformance",
        "pluginId": "org.cairn.second-brain",
        "deterministicClockUtc": "2026-12-07T08:00:00Z",
        "cases": [
            {
                "caseId": "sb-invalid-para-enum",
                "nodeId": "form_atomic_note",
                "input": {"title": "Bad Note", "para_category": "UnknownBucket", "body": "Test", "correlationId": "sb-bad-1"},
                "expectedOutcome": {"status": "rejected"}
            },
            {
                "caseId": "sb-script-blocked",
                "syntheticPackageMutation": {"screenNodeType": "webview", "requestedCapability": "host.network.fetch"},
                "expectedOutcome": {"status": "rejected"}
            }
        ]
    }

    offline_fixture = {
        "suite": "second-brain-conformance",
        "pluginId": "org.cairn.second-brain",
        "collection": "notes",
        "seededRecord": {
            "id": "rec-sb-seed-1",
            "fields": {
                "title": "Spacing Effect", "para_category": "Resource",
                "body": "Links cleanly back to [[Evergreen Synthesis]]", "tags": "memory"
            },
            "summary": "Spacing Effect • Resource",
            "correlationId": "sb-seed-1"
        },
        "deleteNodeId": "del_atomic_note"
    }

    expected_results = {
        "suite": "second-brain-conformance",
        "tier": 2,
        "globalInvariants": {
            "hostDataRead": "none",
            "hostDataWritten": "none",
            "networkCallsAllowed": 0,
            "alarmAccess": "denied",
            "ruleBasedDistillerNoAi": True
        }
    }

    entries = {
        "manifest.json": format_json(manifest),
        "document.json": format_json(doc),
        "assets/icon.svg": icon_svg.encode('utf-8'),
        "docs/README.md": readme_md.encode('utf-8'),
        "tests/valid-submit.json": format_json(valid_fixture),
        "tests/invalid-submit.json": format_json(invalid_fixture),
        "tests/offline-reopen.json": format_json(offline_fixture),
        "tests/expected-results.json": format_json(expected_results)
    }

    sums = {k: sha256_hex(v) for k, v in sorted(entries.items())}
    entries["SHA256SUMS.json"] = format_json(sums)
    return entries

# =========================================================================
# 3. Journal Hub (org.cairn.journal-hub)
# =========================================================================
def build_journal_hub():
    manifest = {
        "schemaVersion": 1,
        "pluginApiVersion": 1,
        "pluginId": "org.cairn.journal-hub",
        "version": "1.0.0",
        "versionCode": 1,
        "tier": 2,
        "displayName": "Journal Hub",
        "description": "Private multi-screen offline journal with entry templates, user-authored mood labels, drafts/tags/favorites, local search, and review prompts.",
        "author": "Cairn Contributors",
        "license": "MIT",
        "provenance": "local_unsigned_dev",
        "signatureStatus": "UNSIGNED_DEVELOPMENT_HUMAN_REVIEW_REQUIRED",
        "iconName": "extension",
        "minHostVersionCode": 36,
        "maxHostVersionCode": 999,
        "targetSlots": ["approved.plugin.detail"],
        "requestedCapabilities": [
            "plugin.metadata",
            "plugin.storage",
            "plugin.themeTokens",
            "plugin.localComputation"
        ],
        "networkAllowed": False,
        "alarmsAllowed": False,
        "notificationsAllowed": False,
        "backgroundWorkAllowed": False,
        "storage": {
            "namespace": "org.cairn.journal-hub",
            "schemaVersion": 1,
            "quotaBytes": 2097152,
            "retention": "user-controlled"
        },
        "entryDocument": "document.json",
        "integrityFile": "SHA256SUMS.json",
        "assets": ["assets/icon.svg"],
        "localizationKeys": {},
        "dataSchemaVersion": 1,
        "migrations": []
    }

    doc = {
        "schemaVersion": 1,
        "routes": [
            {"routeId": "journal_home", "title": "Journal Home", "description": "Chronological entry feed, quick search, and sub-route links"},
            {"routeId": "new_entry", "title": "New Entry", "description": "Structured templates, user-authored mood label, tags, and draft/publish"},
            {"routeId": "search_prompts", "title": "Search & Prompts", "description": "Local filter + evening/weekly review prompts"},
            {"routeId": "privacy_archive", "title": "Privacy & Archive", "description": "Isolated quota disclosure, archive browse, and plugin-only export notes"}
        ],
        "collections": [
            {"collectionId": "entries", "title": "Journal Entries", "searchableFields": ["title", "mood_label", "template", "body", "tags"], "supportsTags": True, "supportsDrafts": True}
        ],
        "variables": [
            {"key": "template", "label": "Entry template", "type": "enum", "defaultValue": "Daily Reflection", "required": True, "enumOptions": ["Daily Reflection", "Gratitude", "Check-in", "Freeform"], "maxLength": None, "minNumber": None, "maxNumber": None},
            {"key": "title", "label": "Entry title", "type": "text", "defaultValue": "", "required": True, "enumOptions": [], "maxLength": 120, "minNumber": None, "maxNumber": None},
            {"key": "mood_label", "label": "Mood label (user-authored, optional)", "type": "text", "defaultValue": "", "required": False, "enumOptions": [], "maxLength": 60, "minNumber": None, "maxNumber": None},
            {"key": "body", "label": "Journal entry", "type": "text", "defaultValue": "", "required": True, "enumOptions": [], "maxLength": 10000, "minNumber": None, "maxNumber": None},
            {"key": "tags", "label": "Tags (comma-separated)", "type": "text", "defaultValue": "", "required": False, "enumOptions": [], "maxLength": 200, "minNumber": None, "maxNumber": None},
            {"key": "is_draft", "label": "Save as draft", "type": "boolean", "defaultValue": "false", "required": False, "enumOptions": [], "maxLength": None, "minNumber": None, "maxNumber": None}
        ],
        "nodes": [
            {
                "nodeId": "card_jh_home", "type": "card", "title": "Private Offline Journal Hub",
                "body": "Entries stay strictly inside org.cairn.journal-hub isolated plugin storage. Never shared externally, never clinical diagnosis, and hidden when host PIN lock is active.",
                "orderIndex": 0, "themeToken": "primary", "actionLabel": "", "capabilityRequired": "plugin.metadata",
                "recordCollection": None, "targetVariable": None, "targetValue": None, "requiresConfirmation": False, "confirmationPrompt": "",
                "emptyStateMessage": "No saved entries yet.", "visibilityCondition": None, "fields": [], "accessibilityLabel": "",
                "parentId": None, "minTouchTargetDp": 48, "routeId": "journal_home", "targetRouteId": None, "targetRouteArgs": {}, "timerMinutes": 5, "sourceNodeId": None, "linkTargetCollection": None
            },
            {
                "nodeId": "nav_jh_new", "type": "navigate_route", "title": "Write a New Entry",
                "body": "Choose a structured template, add your own mood label, and save as draft or final entry.",
                "orderIndex": 1, "themeToken": "secondary", "actionLabel": "Compose New Entry", "capabilityRequired": "plugin.localComputation",
                "recordCollection": None, "targetVariable": None, "targetValue": None, "requiresConfirmation": False, "confirmationPrompt": "",
                "emptyStateMessage": "No saved entries yet.", "visibilityCondition": None, "fields": [], "accessibilityLabel": "",
                "parentId": None, "minTouchTargetDp": 48, "routeId": "journal_home", "targetRouteId": "new_entry", "targetRouteArgs": {}, "timerMinutes": 5, "sourceNodeId": None, "linkTargetCollection": None
            },
            {
                "nodeId": "search_jh_quick", "type": "search_bar", "title": "Quick Entry Search & Filters",
                "body": "Search titles, body text, tags, favorites, or drafts offline.",
                "orderIndex": 2, "themeToken": "surface", "actionLabel": "", "capabilityRequired": "plugin.storage",
                "recordCollection": "entries", "targetVariable": None, "targetValue": None, "requiresConfirmation": False, "confirmationPrompt": "",
                "emptyStateMessage": "No saved entries yet.", "visibilityCondition": None, "fields": [], "accessibilityLabel": "",
                "parentId": None, "minTouchTargetDp": 48, "routeId": "journal_home", "targetRouteId": None, "targetRouteArgs": {}, "timerMinutes": 5, "sourceNodeId": None, "linkTargetCollection": None
            },
            {
                "nodeId": "list_jh_home", "type": "record_list", "title": "Recent Journal Entries",
                "body": "", "orderIndex": 3, "themeToken": "surfaceVariant", "actionLabel": "", "capabilityRequired": "plugin.storage",
                "recordCollection": "entries", "targetVariable": None, "targetValue": None, "requiresConfirmation": False, "confirmationPrompt": "",
                "emptyStateMessage": "No journal entries written yet.", "visibilityCondition": None, "fields": [], "accessibilityLabel": "",
                "parentId": None, "minTouchTargetDp": 48, "routeId": "journal_home", "targetRouteId": None, "targetRouteArgs": {}, "timerMinutes": 5, "sourceNodeId": None, "linkTargetCollection": None
            },
            {
                "nodeId": "form_journal_entry", "type": "form", "title": "Compose Journal Entry",
                "body": "Private local capture. User authored mood labels give you complete personal framing.",
                "orderIndex": 4, "themeToken": "surface", "actionLabel": "Save Entry", "capabilityRequired": "plugin.storage",
                "recordCollection": "entries", "targetVariable": None, "targetValue": None, "requiresConfirmation": False, "confirmationPrompt": "",
                "emptyStateMessage": "No saved entries yet.", "visibilityCondition": None,
                "fields": [
                    {"fieldId": "f_jh_tmpl", "label": "Template", "targetVariable": "template", "valueType": "enum", "required": True, "enumOptions": ["Daily Reflection", "Gratitude", "Check-in", "Freeform"], "maxLength": None, "placeholder": "", "accessibilityHint": ""},
                    {"fieldId": "f_jh_title", "label": "Title", "targetVariable": "title", "valueType": "text", "required": True, "enumOptions": [], "maxLength": 120, "placeholder": "Morning Reflection", "accessibilityHint": ""},
                    {"fieldId": "f_jh_mood", "label": "Your Mood Label (optional)", "targetVariable": "mood_label", "valueType": "text", "required": False, "enumOptions": [], "maxLength": 60, "placeholder": "grounded, curious, stretched", "accessibilityHint": ""},
                    {"fieldId": "f_jh_body", "label": "Entry Body", "targetVariable": "body", "valueType": "text", "required": True, "enumOptions": [], "maxLength": 10000, "placeholder": "Write openly...", "accessibilityHint": ""},
                    {"fieldId": "f_jh_tags", "label": "Tags", "targetVariable": "tags", "valueType": "text", "required": False, "enumOptions": [], "maxLength": 200, "placeholder": "evening, walk, routine", "accessibilityHint": ""},
                    {"fieldId": "f_jh_draft", "label": "Save as Draft", "targetVariable": "is_draft", "valueType": "boolean", "required": False, "enumOptions": [], "maxLength": None, "placeholder": "", "accessibilityHint": ""}
                ],
                "accessibilityLabel": "", "parentId": None, "minTouchTargetDp": 48, "routeId": "new_entry", "targetRouteId": None, "targetRouteArgs": {}, "timerMinutes": 5, "sourceNodeId": None, "linkTargetCollection": None
            },
            {
                "nodeId": "del_journal_entry", "type": "delete_record", "title": "Delete Journal Entry",
                "body": "", "orderIndex": 5, "themeToken": "error", "actionLabel": "Delete Entry", "capabilityRequired": "plugin.storage",
                "recordCollection": "entries", "targetVariable": None, "targetValue": None, "requiresConfirmation": True, "confirmationPrompt": "Permanently remove this journal entry from plugin storage?",
                "emptyStateMessage": "No saved entries yet.", "visibilityCondition": None, "fields": [], "accessibilityLabel": "",
                "parentId": None, "minTouchTargetDp": 48, "routeId": "new_entry", "targetRouteId": None, "targetRouteArgs": {}, "timerMinutes": 5, "sourceNodeId": None, "linkTargetCollection": None
            },
            {
                "nodeId": "card_jh_prompts", "type": "card", "title": "Gentle Reflection Prompts",
                "body": "1) What felt grounding or worth repeating today?\n2) Where did friction show up, and what is one gentle adjustment?\n3) What open loop can wait until tomorrow?",
                "orderIndex": 6, "themeToken": "primary", "actionLabel": "", "capabilityRequired": "plugin.metadata",
                "recordCollection": None, "targetVariable": None, "targetValue": None, "requiresConfirmation": False, "confirmationPrompt": "",
                "emptyStateMessage": "No saved entries yet.", "visibilityCondition": None, "fields": [], "accessibilityLabel": "",
                "parentId": None, "minTouchTargetDp": 48, "routeId": "search_prompts", "targetRouteId": None, "targetRouteArgs": {}, "timerMinutes": 5, "sourceNodeId": None, "linkTargetCollection": None
            },
            {
                "nodeId": "search_jh_prompts", "type": "search_bar", "title": "Search Prompts & Entries",
                "body": "Search and filter favorites, drafts, tags, or archived notes.",
                "orderIndex": 7, "themeToken": "surface", "actionLabel": "", "capabilityRequired": "plugin.storage",
                "recordCollection": "entries", "targetVariable": None, "targetValue": None, "requiresConfirmation": False, "confirmationPrompt": "",
                "emptyStateMessage": "No saved entries yet.", "visibilityCondition": None, "fields": [], "accessibilityLabel": "",
                "parentId": None, "minTouchTargetDp": 48, "routeId": "search_prompts", "targetRouteId": None, "targetRouteArgs": {}, "timerMinutes": 5, "sourceNodeId": None, "linkTargetCollection": None
            },
            {
                "nodeId": "card_jh_privacy", "type": "card", "title": "Privacy, Quotas & Export Guide",
                "body": "• Isolated storage only (2 MB Tier-2 quota) under cairn_plugins_v1/state/.\n• Excluded from Export Context AI markdown automatically.\n• Never written to host Room DB or Vault.\n• Use Plugins Manager -> Export Plugin Data JSON to back up journal entries.",
                "orderIndex": 8, "themeToken": "surfaceVariant", "actionLabel": "", "capabilityRequired": "plugin.metadata",
                "recordCollection": None, "targetVariable": None, "targetValue": None, "requiresConfirmation": False, "confirmationPrompt": "",
                "emptyStateMessage": "No saved entries yet.", "visibilityCondition": None, "fields": [], "accessibilityLabel": "",
                "parentId": None, "minTouchTargetDp": 48, "routeId": "privacy_archive", "targetRouteId": None, "targetRouteArgs": {}, "timerMinutes": 5, "sourceNodeId": None, "linkTargetCollection": None
            },
            {
                "nodeId": "search_jh_archive", "type": "search_bar", "title": "Browse All & Archived Entries",
                "body": "Toggle Include Archived below to inspect or unarchive older entries.",
                "orderIndex": 9, "themeToken": "surface", "actionLabel": "", "capabilityRequired": "plugin.storage",
                "recordCollection": "entries", "targetVariable": None, "targetValue": None, "requiresConfirmation": False, "confirmationPrompt": "",
                "emptyStateMessage": "No saved entries yet.", "visibilityCondition": None, "fields": [], "accessibilityLabel": "",
                "parentId": None, "minTouchTargetDp": 48, "routeId": "privacy_archive", "targetRouteId": None, "targetRouteArgs": {}, "timerMinutes": 5, "sourceNodeId": None, "linkTargetCollection": None
            }
        ],
        "connections": []
    }

    icon_svg = (
        '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64" width="64" height="64" role="img" aria-label="Journal Hub Book">\n'
        '  <rect x="14" y="10" width="36" height="44" rx="6" fill="#3D7D62"/>\n'
        '  <rect x="20" y="18" width="24" height="5" rx="2" fill="#FFFFFF"/>\n'
        '  <rect x="20" y="28" width="24" height="4" rx="2" fill="#D2ECE0"/>\n'
        '  <rect x="20" y="36" width="16" height="4" rx="2" fill="#E86A24"/>\n'
        '</svg>\n'
    )

    readme_md = (
        '# Journal Hub (v1.0.0 — Tier 2)\n'
        '- Private multi-screen local journal plugin (`Journal Home`, `New Entry`, `Search & Prompts`, `Privacy & Archive`).\n'
        '- Supports templates, user-authored mood labels, drafts, tags, favorites, archiving, and offline local search.\n'
    )

    valid_fixture = {
        "suite": "journal-hub-conformance",
        "pluginId": "org.cairn.journal-hub",
        "deterministicClockUtc": "2026-12-07T08:00:00Z",
        "steps": [
            {
                "stepId": "jh-valid-entry-1",
                "nodeId": "form_journal_entry",
                "collection": "entries",
                "input": {
                    "template": "Daily Reflection",
                    "title": "Quiet Evening Walk",
                    "mood_label": "grounded",
                    "body": "Slow walk cleared residual fatigue from deep work.",
                    "tags": "evening, outdoors",
                    "is_draft": "false",
                    "correlationId": "jh-corr-1"
                },
                "expectedOutcome": {"status": "saved", "recordsCreated": 1}
            }
        ]
    }

    invalid_fixture = {
        "suite": "journal-hub-conformance",
        "pluginId": "org.cairn.journal-hub",
        "deterministicClockUtc": "2026-12-07T08:00:00Z",
        "cases": [
            {
                "caseId": "jh-missing-title",
                "nodeId": "form_journal_entry",
                "input": {"template": "Gratitude", "title": "", "body": "Grateful for quiet morning", "correlationId": "jh-bad-1"},
                "expectedOutcome": {"status": "rejected"}
            },
            {
                "caseId": "jh-denied-room-cap",
                "syntheticPackageMutation": {"screenNodeType": "card", "requestedCapability": "host.room.raw_query"},
                "expectedOutcome": {"status": "rejected"}
            }
        ]
    }

    offline_fixture = {
        "suite": "journal-hub-conformance",
        "pluginId": "org.cairn.journal-hub",
        "collection": "entries",
        "seededRecord": {
            "id": "rec-jh-seed-1",
            "fields": {
                "template": "Gratitude", "title": "Morning Tea", "mood_label": "calm",
                "body": "Ten minutes before screens.", "tags": "morning"
            },
            "summary": "Morning Tea • calm",
            "correlationId": "jh-seed-1"
        },
        "deleteNodeId": "del_journal_entry"
    }

    expected_results = {
        "suite": "journal-hub-conformance",
        "tier": 2,
        "globalInvariants": {
            "hostDataRead": "none",
            "hostDataWritten": "none",
            "networkCallsAllowed": 0,
            "alarmAccess": "denied",
            "isolatedFromExportContext": True
        }
    }

    entries = {
        "manifest.json": format_json(manifest),
        "document.json": format_json(doc),
        "assets/icon.svg": icon_svg.encode('utf-8'),
        "docs/README.md": readme_md.encode('utf-8'),
        "tests/valid-submit.json": format_json(valid_fixture),
        "tests/invalid-submit.json": format_json(invalid_fixture),
        "tests/offline-reopen.json": format_json(offline_fixture),
        "tests/expected-results.json": format_json(expected_results)
    }

    sums = {k: sha256_hex(v) for k, v in sorted(entries.items())}
    entries["SHA256SUMS.json"] = format_json(sums)
    return entries

# =========================================================================
# 4. Context Pack Documentation Update (Phase 4)
# =========================================================================
def update_context_pack_docs():
    context_dir = os.path.join(BASE_DIR, "docs", "plugin-context")
    os.makedirs(context_dir, exist_ok=True)

    profile = {
        "productId": "io.github.mobinis.cairn",
        "namespace": "com.selfcarehero.nativeapp",
        "hostVersionName": "3.5.0",
        "hostVersionCode": 36,
        "sourceRevision": "UNKNOWN",
        "pluginApiVersion": 1,
        "pluginApiSemverRange": ">=1.0.0 <2.0.0",
        "packageFormatVersion": 1,
        "supportedPackageSchemaVersions": [1],
        "acceptedManifestFields": [
            "schemaVersion", "pluginApiVersion", "pluginId", "version", "versionCode", "tier",
            "displayName", "description", "author", "license", "provenance",
            "signatureStatus", "iconName", "minHostVersionCode", "maxHostVersionCode",
            "targetSlots", "requestedCapabilities", "networkAllowed", "alarmsAllowed",
            "notificationsAllowed", "backgroundWorkAllowed", "storage",
            "entryDocument", "integrityFile", "assets", "localizationKeys",
            "dataSchemaVersion", "migrations"
        ],
        "supportedNodeTypes": [
            "card", "form", "record_list", "state_write", "delete_record", "variable_set",
            "confirmation", "container", "navigate_route", "search_bar", "timer_countdown",
            "distill_note", "wikilink_index"
        ],
        "supportedValueTypes": [
            "text", "enum", "boolean", "number", "duration_minutes", "utc_timestamp", "record_list"
        ],
        "availableSlots": ["approved.plugin.detail"],
        "availableCapabilities": [
            "plugin.metadata", "plugin.storage", "plugin.themeTokens", "plugin.localComputation"
        ],
        "deniedCapabilities": [
            "host.read.*", "host.write.*", "host.navigate.*", "host.read.today_summary",
            "host.write.practice_checkin", "host.navigate.approved_slot", "host.alarm.*",
            "host.reminder.*", "host.notification.*", "host.background.*", "host.network.*",
            "host.filesystem.*", "host.contacts.*", "host.location.*", "host.microphone.*",
            "host.camera.*", "host.media.*", "host.direct_boot.*", "host.intent.*",
            "host.room.*", "host.datastore.*", "host.security.*", "host.identity.*",
            "host.manifest.*", "host.webview.*", "host.reflection.*"
        ],
        "localAiAssistStatus": "UNAVAILABLE_NEEDS_DECISION",
        "supportedTiers": [1, 2],
        "plannedOrDeferredTiers": [3, 4],
        "hostNativeOnlyTiers": [5],
        "allowedThemeTokens": ["surface", "surfaceVariant", "primary", "secondary", "error"],
        "lifecycleStates": ["discovered", "validated", "staged", "installed", "enabled", "disabled", "quarantined", "removed", "uninstalled"],
        "executionCancellable": True,
        "migrationAndRollbackRules": "Forward-safe plugin storage migrations only; rollback restores previous validated snapshot in disabled state pending user review; incompatible downgrades are blocked rather than destroying data.",
        "backupAndImportBehavior": "Plugin-owned records are isolated from host encrypted backups and Room v4 by default; plugin-only JSON export/import validates schema, ID, and quotas separately.",
        "accessibilityRequirements": [
            "Minimum 48dp touch targets on interactive controls",
            "Explicit contentDescription/stateDescription and liveRegion alerts",
            "Material 3 semantic color tokens only (no hardcoded dark/light hex bypass)",
            "Full outline/list alternative for drag-and-drop actions",
            "Respect host reduced-motion settings"
        ],
        "offlineBehavior": "OFFLINE_ONLY_NO_NETWORK",
        "quotas": {
            "maxPackageBytes": 262144,
            "maxFileCount": 32,
            "maxNodeCount": 100,
            "maxEdgeCount": 128,
            "maxVariableCount": 24,
            "maxGraphDepth": 10,
            "maxLoopIterations": 64,
            "maxExecutionMs": 200,
            "maxInstanceStateBytes": 65536,
            "maxRecordsPerCollection": 500,
            "maxPayloadStringChars": 2000,
            "maxNoteUnicodeChars": 280,
            "maxAssetBytes": 65536,
            "maxZipCompressionRatio": 25,
            "maxTier2PackageBytes": 1048576,
            "maxTier2FileCount": 64,
            "maxTier2NodeCount": 250,
            "maxTier2EdgeCount": 320,
            "maxTier2VariableCount": 64,
            "maxTier2LoopIterations": 256,
            "maxTier2InstanceStateBytes": 2097152,
            "maxTier2RecordsPerCollection": 5000,
            "maxTier2PayloadStringChars": 12000
        },
        "protectedBoundaries": [
            "AlarmManager and alarm scheduling (alarms/*)",
            "Direct Boot storage (DeviceProtectedAlarmStore, DirectBootAlarmCodec)",
            "Boot/time receivers (BootReceiver, AlarmReceiver)",
            "Ringing/full-screen alarm services (HardAlarmActivity, AlarmRingingService)",
            "Protected notification channels (AlarmChannelManager)",
            "Watchdogs and diagnostics (AlarmWatchdogWorker, DeviceSelfTestRunner)",
            "PIN/security & keystore cipher (PinSecurity, PinAttemptLimiter, AndroidKeystoreJournalCipher)",
            "Application ID (io.github.mobinis.cairn), namespace (com.selfcarehero.nativeapp), signing & AndroidManifest.xml",
            "Host Room AppDatabase v4 (data/*), DataStore & JSON Vault STORAGE_VERSION=25",
            "Host migrations (1->2->3->4) and host backup/import (BackupEngine, BackupSafManager)"
        ],
        "unsupportedFeatures": [
            "Tier 3 host-surface projections & contributions (HOME_CARD, QUICK_ACTION, GROWTH_HUB, SYSTEMS_SPECIALIST_HUB, INSIGHTS_TOOL, TIME_BLOCK_COMPANION)",
            "Tier 4 host-mediated theme/font/animation/audio packs & editors",
            "Tier 4/5 OS ringtone assignment & wearable watch/dial sync"
        ],
        "profileContractVersion": 1,
        "verificationState": "PHASE_4_TIER2_BIG_HUBS_ON_DISK_BUILD_UNVERIFIED_IN_CONTAINER"
    }

    context_manifest = {
        "productId": profile["productId"],
        "namespace": profile["namespace"],
        "hostVersionName": profile["hostVersionName"],
        "hostVersionCode": profile["hostVersionCode"],
        "sourceRevision": profile["sourceRevision"],
        "pluginApiVersion": profile["pluginApiVersion"],
        "pluginApiSemverRange": profile["pluginApiSemverRange"],
        "packageFormatVersion": profile["packageFormatVersion"],
        "verificationState": profile["verificationState"],
        "sourceOfTruth": "native/app/src/main/java/com/selfcarehero/nativeapp/plugins/PluginSchemaAndProfile.kt",
        "generatedFiles": [
            "CONTEXT_MANIFEST.json", "HOST_COMPATIBILITY_PROFILE.json", "PLUGIN_API_SCHEMA.json",
            "GRAPH_NODE_CATALOG.json", "CAPABILITY_CATALOG.json", "UI_SLOT_CATALOG.json",
            "THEME_TOKEN_CATALOG.json", "ACCESSIBILITY_RULES.md", "STORAGE_CONTRACT.md",
            "PACKAGE_FORMAT.md", "VALIDATION_RULES.md", "TEST_FIXTURE_FORMAT.md",
            "PROTECTED_BOUNDARIES.md", "KNOWN_LIMITATIONS.md", "CHANGELOG.md"
        ]
    }

    api_schema = {
        "packageFormatVersion": profile["packageFormatVersion"],
        "pluginApiVersion": profile["pluginApiVersion"],
        "manifestFields": profile["acceptedManifestFields"],
        "supportedValueTypes": profile["supportedValueTypes"],
        "quotas": profile["quotas"]
    }

    node_catalog = {
        "nodes": [
            {"id": "card", "label": "Summary Card", "defaultCapability": "plugin.metadata"},
            {"id": "form", "label": "Input Form", "defaultCapability": "plugin.storage"},
            {"id": "record_list", "label": "Recent Records List", "defaultCapability": "plugin.storage"},
            {"id": "state_write", "label": "Write Plugin Record", "defaultCapability": "plugin.storage"},
            {"id": "delete_record", "label": "Delete Plugin Record (Confirmed)", "defaultCapability": "plugin.storage"},
            {"id": "variable_set", "label": "Set Local Variable", "defaultCapability": "plugin.localComputation"},
            {"id": "confirmation", "label": "Confirm Step", "defaultCapability": "plugin.localComputation"},
            {"id": "container", "label": "Section Container", "defaultCapability": ""},
            {"id": "navigate_route", "label": "Sub-Screen Route Link", "defaultCapability": "plugin.localComputation"},
            {"id": "search_bar", "label": "Local Search & Filter", "defaultCapability": "plugin.storage"},
            {"id": "timer_countdown", "label": "Bounded UI Countdown", "defaultCapability": "plugin.localComputation"},
            {"id": "distill_note", "label": "Rule-Based Distiller", "defaultCapability": "plugin.localComputation"},
            {"id": "wikilink_index", "label": "[[WikiLink]] Backlinks", "defaultCapability": "plugin.storage"}
        ]
    }

    cap_catalog = {
        "allowOnly": [
            {"id": "plugin.metadata", "title": "Read Own Package Metadata", "description": "Read this plugin's own declared name, version, description, and schema info.", "tier": 0},
            {"id": "plugin.storage", "title": "Isolated Plugin Storage", "description": "Create, list, and confirm-delete private records strictly inside this plugin's own storage namespace.", "tier": 0},
            {"id": "plugin.themeTokens", "title": "Host Semantic Theme Tokens", "description": "Use Cairn Material 3 semantic surface, primary, secondary, and error theme tokens and accessible defaults.", "tier": 0},
            {"id": "plugin.localComputation", "title": "Bounded Local Computation", "description": "Run deterministic form validation, enum checks, idempotency deduplication, and local variable updates offline.", "tier": 0}
        ],
        "explicitlyDenied": profile["deniedCapabilities"]
    }

    slot_catalog = {
        "slots": [
            {
                "id": "approved.plugin.detail",
                "label": "Plugin Detail Slot",
                "description": "Host-owned full detail container inside PluginDetailScreen; host owns Scaffold, top bar, back navigation, lock gate, and error boundaries."
            }
        ]
    }

    theme_catalog = {
        "tokens": [
            {"id": "surface", "binding": "MaterialTheme.colorScheme.surface card container with onSurface text"},
            {"id": "surfaceVariant", "binding": "MaterialTheme.colorScheme.surfaceVariant card container with onSurfaceVariant secondary text"},
            {"id": "primary", "binding": "MaterialTheme.colorScheme.primaryContainer emphasis card with primary ink"},
            {"id": "secondary", "binding": "MaterialTheme.colorScheme.secondaryContainer ember accent card"},
            {"id": "error", "binding": "MaterialTheme.colorScheme.errorContainer validation/error surface with error ink"}
        ]
    }

    accessibility_md = (
        "# Accessibility Rules (Cairn Native Host)\n\n"
        "- Minimum 48dp touch targets on interactive controls\n"
        "- Explicit contentDescription/stateDescription and liveRegion alerts\n"
        "- Material 3 semantic color tokens only (no hardcoded dark/light hex bypass)\n"
        "- Full outline/list alternative for drag-and-drop actions\n"
        "- Respect host reduced-motion settings\n"
        "- Required visual states: loading, empty, validation error, offline, storage quota reached, disabled, and quarantined.\n"
        "- Non-diagnostic copy rule: reflective/self-care tools never present clinical diagnosis, medical claims, or false telemetry.\n"
    )

    validation_md = (
        "# Validation Rules (Authoritative Native Validator)\n\n"
        "- **Plugin ID Syntax**: Canonical `^[a-z][a-z0-9]*(\\.[a-z0-9]+(-[a-z0-9]+)*)+$` with NFC Unicode normalization and control/whitespace/format char rejection.\n"
        "- **JSON Strictness**: `ignoreUnknownKeys = false`, `isLenient = false`, strict UTF-8 decoding, duplicate JSON keys rejected (`DUPLICATE_JSON_KEY`) across all `.json` package files.\n"
        "- **Archive & Folder Safety (`PluginArchiveValidator`)**: Rejects `..`, leading `/`, `\\`, NUL, `:`, hidden dotfiles (`.`), non-NFC Unicode paths, symlinks (`SYMLINK_PROHIBITED`), special files (`SPECIAL_FILE_PROHIBITED` via ZIP central directory `S_IFIFO`/`S_IFCHR`/`S_IFBLK`/`S_IFSOCK` and `LinkOption.NOFOLLOW_LINKS`), duplicate/case-colliding paths, zip bombs (compression ratio > 25), Tier-1 > 262144 B / 32 files, Tier-2 > 1048576 B / 64 files, assets > 65536 bytes, forbidden extensions (apk, aab, dex, jar, so, elf, dll, exe, sh, bat, cmd, ps1, js, mjs, cjs, ts, tsx, jsx, html, htm, xhtml, class, wasm, py, rb, pl, php, kt, java), ELF/DEX/PK headers, network URLs, and unsafe SVG tags/handlers.\n"
        "- **Manifest & Capability Broker**: Only plugin.metadata, plugin.storage, plugin.themeTokens, plugin.localComputation are permitted. `tier` must be in [1, 2]. `networkAllowed`, `alarmsAllowed`, `notificationsAllowed`, `backgroundWorkAllowed`, `hostDataRead`, `hostDataWrite`, `hostSelectors`, and `hostCommands` must all be disabled/empty.\n"
        "- **Graph Bounds**: Tier-1 max 100 nodes, 128 edges, 24 variables; Tier-2 max 250 nodes, 320 edges, 64 variables. DAG depth <= 10, zero cycles (`GRAPH_CYCLE_PROHIBITED`), zero self-loops (`SELF_LOOP`), `allowRecursion = false`, min touch target >= 48dp, bounded countdown timer (1..30 min), strict port & field type matching.\n"
        "- **Checksums**: Supports both Native v1 `SHA256SUMS.json` and S2 `checksums.sha256`; every package entry except the integrity file must match its 64-char SHA-256 hex digest.\n"
    )

    storage_md = (
        "# Storage Contract\n\n"
        "- Root directory: `context.filesDir/cairn_plugins_v1/` (`packages/`, `state/`, `snapshots/`, `retained/`, `drafts/`, `registry.json`).\n"
        "- Per-plugin state file: `state/<pluginId>__<installationId>.json`.\n"
        "- Tier-1 quota ceiling: 65536 bytes, max 500 records per collection.\n"
        "- Tier-2 quota ceiling: 2097152 bytes, max 5000 records per collection (`[D-004]` payload char cap 12000).\n"
        "- Uninstall & orphan policy: `PRESERVE_DATA` keeps state JSON in orphaned state with `Export JSON`, validated `Re-link Plugin` (exact ID, compatible schemaVersion, forward migration, zero broadened capabilities, explicit confirmation), and confirmed `Delete Plugin Data`. `DELETE_DATA` wipes state and rollback snapshots cleanly.\n"
        "- Export/import security: Strict JSON schema parsing (`ignoreUnknownKeys = false`), duplicate-key rejection, sanitized control/formula handling, quota validation, and staged user-confirmed transactional restore.\n"
        "- Host boundaries: Plugins NEVER touch `AppDatabase` (host Room DB), `StateVaultEntity` (`STORAGE_VERSION=25`), DataStore, or Direct Boot CE/DE storage.\n"
    )

    package_format_md = (
        "# Package Format v1 (Dual Normalized Support)\n\n"
        "- Archive extension: `.bloomplugin` (standard deterministic ZIP) or unpacked folder containing identical paths; both normalize to `PluginPackageBundle`.\n"
        "- Supported layouts:\n"
        "  1. **S2 Declarative Package Layout**: `manifest.json` (`formatVersion: 1`), `graph/{screens,workflows,selectors,commands}.json`, `SIGNATURE_STATUS.txt`, `checksums.sha256`, plus optional/validated `assets/*.svg`, `migrations/README.md`, `docs/*.md`, `tests/*.json`.\n"
        "  2. **Native v1 Builder Layout**: `manifest.json` (`schemaVersion: 1`, `tier: 1|2`), `document.json`, `SHA256SUMS.json`, plus optional/validated `assets/*.svg` and `docs/*.md`.\n"
    )

    test_fixture_md = (
        "# Test Fixture Format (v1 Contract)\n\n"
        "- Status: `PluginTestRunner` implemented for offline deterministic S2 & Tier-2 fixture execution (`tests/valid-submit.json`, `tests/invalid-submit.json`, `tests/offline-reopen.json`, `tests/expected-results.json`); JVM/Gradle execution remains `NOT_RUN` in container without JDK 17 + SDK 36.\n"
        "- Required fixture files for target package conformance: `tests/valid-submit.json`, `tests/invalid-submit.json`, `tests/offline-reopen.json`, `tests/expected-results.json`.\n"
        "- Simulation presets currently runnable in `PluginVisualEditorEngine.simulate(...)`: `EMPTY_OFFLINE`, `SAVED_RECORD`, `MISSING_PERMISSIONS`, `BOUNDARY_QUOTA`.\n"
        "- Determinism rule: tests supply explicit epoch timestamps and correlation IDs; ambient wall-clock randomness is forbidden.\n"
    )

    protected_md = (
        "# Protected Host Boundaries\n\n"
        + "\n".join(f"- {b}" for b in profile["protectedBoundaries"]) + "\n"
    )

    limitations_md = (
        "# Known Limitations (Phase 4 Tier-2 Big Hubs On Disk)\n\n"
        + "\n".join(f"- {u}" for u in profile["unsupportedFeatures"]) + "\n"
        "- `plugin.localAiAssist` status: UNAVAILABLE_NEEDS_DECISION.\n"
        "- Rule-based note distillation uses 9 deterministic local steps (ZERO AI/LLM calls) and displays an explicit banner stating no AI is used.\n"
        "- Third-party package cryptographic signature verification is not yet enabled; packages and AI drafts carry explicit local/unsigned warnings pending signing infrastructure.\n"
    )

    changelog_md = (
        "# Plugin Platform Changelog\n\n"
        "## v1.7.0-phase4-tier2-big-hubs (Phase 4a-4d — Host v3.5.0 / versionCode 36)\n"
        "- Added Tier-2 Multi-Screen Local-Domain runtime (`PluginTier2DomainEngine`): isolated `routeId`/`routeStack` navigation inside `approved.plugin.detail`, Tier-2 isolated storage quotas (2 MiB state / 5,000 records per collection), offline filtered search (`SEARCH_BAR`), deterministic `[[WikiLink]]` backlink indexing & dangling note creation (`WIKILINK_INDEX`), bounded 1-30 min in-memory countdown (`TIMER_COUNTDOWN`), and 9-step deterministic non-AI `DISTILL_NOTE`.\n"
        "- Added 3 bundled Tier-2 reference hubs (`org.cairn.psycho-cybernetics`, `org.cairn.second-brain`, `org.cairn.journal-hub`), Tier-2 Visual Builder templates & palette blocks, while keeping `plugin.localAiAssist = UNAVAILABLE_NEEDS_DECISION` and Phases 5-6 deferred.\n\n"
        "## v1.6.0-phase3c-visual-builder-v1 (Phase 3c — Host v3.5.0 / versionCode 36)\n"
        "- Upgraded Visual Builder v1 (`PluginVisualBuilderContracts` + `PluginVisualEditorScreen`) with Section Container nesting (`container`), pre-commit drag/drop & connection validation, live compatibility checklist, schema-driven property forms, `.bloomdraft.json` bidirectional load/export, SavedStateHandle/disk process-death recovery, and 10-gate pre-export verification.\n\n"
        "## v1.5.0-phase3b-import-ai-draft (Phase 3b — Host v3.5.0 / versionCode 36)\n"
        "- Added S9.6 `Import AI Draft` (`PluginDraftImporter` + `ImportAiDraftDialog`) accepting `.bloomdraft.json` files or pasted JSON, enforcing text-files-only & S2/v1 validation, flagging older export `contextVersion` stamps, computing SHA-256 checksums only after validation, marking packages local/unsigned, displaying pre-stage capability & data summaries, and providing `Copy errors` on rejection.\n\n"
        "## v1.4.0-phase3a-export-context (Phase 3a — Host v3.5.0 / versionCode 36)\n"
        "- Added offline S9 `Export Context` generator (`PluginExportContextGenerator`) producing `cairn-ai-context_v<appVersion>_<YYYY-MM-DD>.md` with live registry specs, availability table, validation catalog, working Tier-1 example, S9.5 AI workflow, and redaction self-check.\n"
        "- Added `Export Context` button & preview/CreateDocument flow in `PluginsManagerScreen` and `PluginVisualEditorScreen`.\n\n"
        "## v1.3.0-phase2-engine (Phase 2c-2f — Host v3.5.0 / versionCode 36)\n"
        "- Added S4 orphaned-data scanner, orphan JSON export, validated capability/schema Re-link gate, confirmed orphan deletion, and staged strict import preview (`PluginDataTransferManager`).\n"
        "- Added S12 `PluginSlotRenderer` shared screen state machine (`UNINITIALIZED`, `LOADING`, `READY`, `EMPTY`, `VALIDATION_ERROR`, `STORAGE_QUOTA_REACHED`, `DISABLED`, `QUARANTINED`, `REMOVED`), S3 text/formula sanitization, and cooperative interpreter cancellation.\n"
        "- Added S5 `PluginLifecycleManager` enforcing lifecycle transitions (including `DISCOVERED`/`REMOVED`), transactional activation with pre-enable install smoke test, forward-safe migration / downgrade `BLOCKED` retention, full package+storage rollback snapshots, and repeated-failure quarantine.\n"
        "- Added S10 `PluginTestRunner` executing `tests/*.json` conformance fixtures against the native interpreter and isolated store.\n\n"
        "## v1.2.0-s2-validator (Phase 2b — Host v3.5.0 / versionCode 36)\n"
        "- Added explicit `PluginArchiveValidator` and `PluginPackageImporter` with ZIP central-directory & filesystem special-file (`FIFO`/`CHR`/`BLK`/`SOCK`) rejection, compression-ratio bomb checks, NFC Unicode ID/path validation, and per-asset byte limits.\n"
        "- Added strict S2 package layout validation & normalization (`graph/{screens,workflows,selectors,commands}.json`, `checksums.sha256`, `SIGNATURE_STATUS.txt`, >=48dp touch checks, `allowRecursion = false`) alongside Native v1 packages.\n\n"
        "## v1.1.0-contract (Phase 2a — Host v3.5.0 / versionCode 36)\n"
        "- Aligned `HostCompatibilityProfile` with S1 contract fields, Tier 1 active vs Tiers 2-4 deferred boundaries, and `unsupportedFeatures` list.\n"
        "- Tightened canonical `pluginId` regex per S2 (`^[a-z][a-z0-9]*(\\.[a-z0-9]+(-[a-z0-9]+)*)+$`) and updated default `maxNodeCount` to 100 / `maxEdgeCount` to 128.\n"
        "- Expanded S1 published context artifacts to 15 files (added `ACCESSIBILITY_RULES.md` and `TEST_FIXTURE_FORMAT.md`).\n\n"
        "## v1.0.0 (Host v3.5.0 / versionCode 36)\n"
        "- Enforced strict 4-capability allowlist and deny-by-default `PluginCapabilityBroker`.\n"
        "- Added ZIP central-directory & filesystem symlink rejection, JSON duplicate-key scanner, and DAG depth limit enforcement.\n"
        "- Added structured plugin-owned `PluginRecordItem` storage with deterministic idempotency and confirmed isolated deletion.\n"
        "- Consolidated native plugin rendering into single host-owned slot `approved.plugin.detail`.\n"
    )

    files = {
        "CONTEXT_MANIFEST.json": format_json(context_manifest),
        "HOST_COMPATIBILITY_PROFILE.json": format_json(profile),
        "PLUGIN_API_SCHEMA.json": format_json(api_schema),
        "GRAPH_NODE_CATALOG.json": format_json(node_catalog),
        "CAPABILITY_CATALOG.json": format_json(cap_catalog),
        "UI_SLOT_CATALOG.json": format_json(slot_catalog),
        "THEME_TOKEN_CATALOG.json": format_json(theme_catalog),
        "ACCESSIBILITY_RULES.md": accessibility_md.encode('utf-8'),
        "STORAGE_CONTRACT.md": storage_md.encode('utf-8'),
        "PACKAGE_FORMAT.md": package_format_md.encode('utf-8'),
        "VALIDATION_RULES.md": validation_md.encode('utf-8'),
        "TEST_FIXTURE_FORMAT.md": test_fixture_md.encode('utf-8'),
        "PROTECTED_BOUNDARIES.md": protected_md.encode('utf-8'),
        "KNOWN_LIMITATIONS.md": limitations_md.encode('utf-8'),
        "CHANGELOG.md": changelog_md.encode('utf-8')
    }

    for name, content in files.items():
        with open(os.path.join(context_dir, name), "wb") as f:
            f.write(content)
    print(f"Updated 15 context pack files in {context_dir}")

def export_unpacked_sample(plugin_folder: str, entries: dict[str, bytes]):
    os.makedirs(plugin_folder, exist_ok=True)
    for name, content in entries.items():
        target_path = os.path.join(plugin_folder, name)
        os.makedirs(os.path.dirname(target_path), exist_ok=True)
        with open(target_path, "wb") as f:
            f.write(content)

def main():
    print("Building Tier-2 reference packages...")
    pc_entries = build_psycho_cybernetics()
    sb_entries = build_second_brain()
    jh_entries = build_journal_hub()

    destinations = [
        os.path.join(BASE_DIR, "native", "app", "src", "main", "assets", "sample_plugins"),
        os.path.join(BASE_DIR, "public", "assets", "sample_plugins"),
        os.path.join(BASE_DIR, "samples", "plugins")
    ]

    for d in destinations:
        os.makedirs(d, exist_ok=True)
        make_deterministic_zip(os.path.join(d, "psycho-cybernetics.bloomplugin"), pc_entries)
        make_deterministic_zip(os.path.join(d, "second-brain.bloomplugin"), sb_entries)
        make_deterministic_zip(os.path.join(d, "journal-hub.bloomplugin"), jh_entries)
        print(f"Generated .bloomplugin ZIP files in {d}")

    # Export unpacked folders
    samples_dir = os.path.join(BASE_DIR, "samples", "plugins")
    export_unpacked_sample(os.path.join(samples_dir, "psycho-cybernetics"), pc_entries)
    export_unpacked_sample(os.path.join(samples_dir, "second-brain"), sb_entries)
    export_unpacked_sample(os.path.join(samples_dir, "journal-hub"), jh_entries)
    print("Exported unpacked reference folders to samples/plugins/")

    # Update docs/plugin-context
    update_context_pack_docs()
    print("Phase 4 packages and context assets generated successfully!")

if __name__ == "__main__":
    main()
