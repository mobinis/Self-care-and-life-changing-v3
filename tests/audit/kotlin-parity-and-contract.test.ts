import { describe, test } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';

const ROOT = path.resolve(import.meta.dirname, '../..');
const readText = (rel: string) => fs.readFileSync(path.join(ROOT, rel), 'utf8');

function walkFiles(dirRel: string, ext: string): string[] {
  const results: string[] = [];
  const absDir = path.join(ROOT, dirRel);
  if (!fs.existsSync(absDir)) return results;

  const visit = (currentAbs: string, currentRel: string) => {
    for (const entry of fs.readdirSync(currentAbs, { withFileTypes: true })) {
      const nextAbs = path.join(currentAbs, entry.name);
      const nextRel = path.posix.join(currentRel, entry.name);
      if (entry.isDirectory()) {
        visit(nextAbs, nextRel);
      } else if (entry.isFile() && entry.name.endsWith(ext)) {
        results.push(nextRel);
      }
    }
  };
  visit(absDir, dirRel);
  return results.sort();
}

/**
 * Lightweight, lexer-aware Kotlin structural delimiter checker.
 * Handles strings, char literals, raw multiline strings, string interpolation expressions,
 * single-line comments, and block comments.
 * Replaces multi-GB in-container Gradle daemons on constrained hardware.
 */
function checkKotlinLexicalBalance(source: string): { ok: boolean; error?: string } {
  type Frame =
    | { kind: 'paren'; line: number }
    | { kind: 'bracket'; line: number }
    | { kind: 'brace'; line: number }
    | { kind: 'interp'; line: number };

  const delimiterStack: Frame[] = [];
  const contextStack: Array<'code' | 'string' | 'raw_string'> = ['code'];

  let line = 1;
  let i = 0;
  let blockCommentDepth = 0;

  while (i < source.length) {
    const ch = source[i];
    const next = source[i + 1] ?? '';
    const currentCtx = contextStack[contextStack.length - 1];

    if (ch === '\n') {
      line += 1;
      i += 1;
      continue;
    }

    if (blockCommentDepth > 0) {
      if (ch === '/' && next === '*') {
        blockCommentDepth += 1;
        i += 2;
      } else if (ch === '*' && next === '/') {
        blockCommentDepth -= 1;
        i += 2;
      } else {
        i += 1;
      }
      continue;
    }

    if (currentCtx === 'string') {
      if (ch === '\\') {
        i += 2;
        continue;
      }
      if (ch === '$' && next === '{') {
        delimiterStack.push({ kind: 'interp', line });
        contextStack.push('code');
        i += 2;
        continue;
      }
      if (ch === '"') {
        contextStack.pop();
        i += 1;
        continue;
      }
      i += 1;
      continue;
    }

    if (currentCtx === 'raw_string') {
      if (source.startsWith('"""', i)) {
        contextStack.pop();
        i += 3;
        continue;
      }
      if (ch === '$' && next === '{') {
        delimiterStack.push({ kind: 'interp', line });
        contextStack.push('code');
        i += 2;
        continue;
      }
      i += 1;
      continue;
    }

    // Code context
    if (ch === '/' && next === '/') {
      while (i < source.length && source[i] !== '\n') i += 1;
      continue;
    }

    if (ch === '/' && next === '*') {
      blockCommentDepth = 1;
      i += 2;
      continue;
    }

    if (source.startsWith('"""', i)) {
      contextStack.push('raw_string');
      i += 3;
      continue;
    }

    if (ch === '"') {
      contextStack.push('string');
      i += 1;
      continue;
    }

    if (ch === "'") {
      i += 1;
      while (i < source.length) {
        if (source[i] === '\\') {
          i += 2;
          continue;
        }
        if (source[i] === "'") {
          i += 1;
          break;
        }
        if (source[i] === '\n') line += 1;
        i += 1;
      }
      continue;
    }

    if (ch === '(') {
      delimiterStack.push({ kind: 'paren', line });
    } else if (ch === '[') {
      delimiterStack.push({ kind: 'bracket', line });
    } else if (ch === '{') {
      delimiterStack.push({ kind: 'brace', line });
    } else if (ch === ')') {
      const top = delimiterStack.pop();
      if (!top || top.kind !== 'paren') {
        return {
          ok: false,
          error: `Unmatched ')' at line ${line}${top ? ` (open '${top.kind}' at line ${top.line})` : ''}`,
        };
      }
    } else if (ch === ']') {
      const top = delimiterStack.pop();
      if (!top || top.kind !== 'bracket') {
        return {
          ok: false,
          error: `Unmatched ']' at line ${line}${top ? ` (open '${top.kind}' at line ${top.line})` : ''}`,
        };
      }
    } else if (ch === '}') {
      const top = delimiterStack.pop();
      if (!top) {
        return { ok: false, error: `Unmatched '}' at line ${line}` };
      }
      if (top.kind === 'interp') {
        if (contextStack.length > 1 && contextStack[contextStack.length - 1] === 'code') {
          contextStack.pop();
        }
      } else if (top.kind !== 'brace') {
        return {
          ok: false,
          error: `Unmatched '}' at line ${line} (open '${top.kind}' at line ${top.line})`,
        };
      }
    }

    i += 1;
  }

  if (blockCommentDepth > 0) {
    return { ok: false, error: 'Unterminated block comment /* ... */' };
  }
  if (contextStack.length > 1) {
    return { ok: false, error: `Unclosed string literal (${contextStack[contextStack.length - 1]})` };
  }
  if (delimiterStack.length > 0) {
    const unclosed = delimiterStack[delimiterStack.length - 1];
    return { ok: false, error: `Unclosed '${unclosed.kind}' opened at line ${unclosed.line}` };
  }
  return { ok: true };
}

describe('LOW-RESOURCE NATIVE KOTLIN PARITY, SECURITY & CONTRACT AUDIT', () => {
  test('All Native Kotlin main and test files pass lexer-aware delimiter balance checks', () => {
    const ktFiles = [
      ...walkFiles('native/app/src/main/java', '.kt'),
      ...walkFiles('native/app/src/test/java', '.kt'),
    ];
    assert.ok(ktFiles.length >= 25, `Expected >=25 Kotlin files, found ${ktFiles.length}`);

    for (const rel of ktFiles) {
      const content = readText(rel);
      const res = checkKotlinLexicalBalance(content);
      assert.equal(res.ok, true, `Lexical balance error in ${rel}: ${res.error}`);
    }
  });

  test('All Section 14 Compose UI files obey Ink & Ember theme tokens and zero raw secret inputs', () => {
    const uiFiles = [
      'native/app/src/main/java/com/selfcarehero/nativeapp/ui/components/CloudAiHubDialogContent.kt',
      'native/app/src/main/java/com/selfcarehero/nativeapp/ui/components/GlobalModals.kt',
      'native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/ReflectScreen.kt',
      'native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/TodayScreen.kt',
      'native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/GrowthScreen.kt',
    ];
    for (const rel of uiFiles) {
      const txt = readText(rel);
      assert.equal(/Color\.White/.test(txt), false, `${rel} uses hardcoded Color.White`);
      assert.equal(/Color\.Black/.test(txt), false, `${rel} uses hardcoded Color.Black`);
      assert.equal(/Color\(0x/.test(txt), false, `${rel} uses hardcoded Color(0x...) literal`);
      assert.equal(/FontWeight\.Black/.test(txt), false, `${rel} uses banned FontWeight.Black`);
      assert.ok(/LocalSanctuaryStyle/.test(txt), `${rel} must consume LocalSanctuaryStyle.current`);
    }

    const aiDialog = readText(
      'native/app/src/main/java/com/selfcarehero/nativeapp/ui/components/CloudAiHubDialogContent.kt'
    );
    assert.equal(/PasswordVisualTransformation/.test(aiDialog), false, 'Client UI must not capture raw secret keys');
    assert.ok(/Account OAuth Bridge/.test(aiDialog), 'Missing Account OAuth Bridge preset in native UI');
    assert.ok(/Ollama Local/.test(aiDialog), 'Missing Ollama Local no-key preset in native UI');
    assert.ok(/getPlatformAuthGuidance/.test(aiDialog), 'Native UI must surface getPlatformAuthGuidance');
  });

  test('Full 11-platform & auth-mode contract parity across Server Gateway, Web TS, and Native Kotlin', () => {
    const serverJs = readText('server/aiGatewayHandler.js');
    const webTs = readText('src/utils/cloudAiHubEngine.ts');
    const nativeKt = readText('native/app/src/main/java/com/selfcarehero/nativeapp/domain/CloudAiHubEngine.kt');

    const expectedPlatforms = [
      'google_gemini',
      'qwen_dashscope',
      'deepseek',
      'openai',
      'anthropic',
      'openrouter',
      'xai_grok',
      'mistral',
      'groq',
      'together_ai',
      'ollama_local',
    ];

    for (const id of expectedPlatforms) {
      assert.ok(serverJs.includes(id), `Server missing platform ${id}`);
      assert.ok(nativeKt.includes(id), `Native CloudAiHubEngine.kt missing platform ${id}`);
    }

    for (const symbol of [
      'CustomCloudPlatformSpec',
      'CustomCloudModelEntry',
      'HarnessTraceSummary',
      'supportsGoogleAccountIdentity',
      'supportsLocalNoKeyEndpoints',
      'supportsSelfHostedAccountBridge',
      'supportsAddApiLater',
      'authModes',
      'noApiKeyHint',
      'getPlatformAuthGuidance',
      'rewrittenText',
      'nodesJson',
    ]) {
      assert.ok(webTs.includes(symbol), `Web CloudAiHubEngine.ts missing '${symbol}'`);
      assert.ok(nativeKt.includes(symbol), `Native CloudAiHubEngine.kt missing '${symbol}'`);
    }
  });

  test('Native ViewModel, GlobalModals, MainActivity, and JUnit tests wire custom registry and Agent Harness', () => {
    const vm = readText('native/app/src/main/java/com/selfcarehero/nativeapp/ui/SanctuaryViewModel.kt');
    const modals = readText('native/app/src/main/java/com/selfcarehero/nativeapp/ui/components/GlobalModals.kt');
    const main = readText('native/app/src/main/java/com/selfcarehero/nativeapp/MainActivity.kt');
    const ktTests = readText('native/app/src/test/java/com/selfcarehero/nativeapp/CloudAiHubEngineTest.kt');

    for (const fn of ['addCustomCloudPlatform', 'removeCustomCloudPlatform', 'addCustomCloudModel', 'removeCustomCloudModel']) {
      assert.ok(vm.includes(fn), `SanctuaryViewModel.kt missing ${fn}`);
    }
    for (const fn of ['onAddCustomPlatform', 'onRemoveCustomPlatform', 'onAddCustomModel', 'onRemoveCustomModel']) {
      assert.ok(modals.includes(fn) && main.includes(fn), `UI wiring missing ${fn}`);
    }
    assert.ok(vm.includes('applyApprovedJournalSelectionRewrite'), 'SanctuaryViewModel.kt missing applyApprovedJournalSelectionRewrite');
    assert.ok(ktTests.includes('@Test'), 'CloudAiHubEngineTest.kt has no @Test cases');
    assert.ok(ktTests.includes('qwen_dashscope') && ktTests.includes('deepseek'), 'Missing Qwen/DeepSeek tests in Kotlin suite');
  });

  test('Protected boundaries, CI off-host workflow, and clean repo hygiene hold', () => {
    assert.equal(fs.existsSync(path.join(ROOT, 'native/local.properties')), false, 'native/local.properties must not exist');
    const meta = JSON.parse(readText('metadata.json')) as { name?: string };
    assert.equal(meta.name, 'BloomQuest');

    const ciWorkflow = readText('.github/workflows/native.yml');
    assert.ok(ciWorkflow.includes('testDebugUnitTest'));
    assert.ok(ciWorkflow.includes('lintDebug'));
    assert.ok(ciWorkflow.includes('assembleDebug'));

    const alarmsDir = walkFiles('native/app/src/main/java/com/selfcarehero/nativeapp/alarms', '.kt');
    assert.equal(alarmsDir.length, 12, `Expected 12 protected alarm files, got ${alarmsDir.length}`);
  });

  test('Dead code removal, ViewModel mutex/cascades, modularized screen tokens, and CairnIcons parity hold', () => {
    assert.equal(
      fs.existsSync(path.join(ROOT, 'native/app/src/main/java/com/selfcarehero/nativeapp/ui/components/PluginDeclarativeRenderer.kt')),
      false,
      'Dead PluginDeclarativeRenderer.kt must remain deleted'
    );

    const schemaFile = readText('native/app/src/main/java/com/selfcarehero/nativeapp/plugins/PluginSchemaAndProfile.kt');
    assert.equal(schemaFile.includes('PluginZipCentralDirectoryInspector'), false, 'Dead PluginZipCentralDirectoryInspector must remain deleted');

    const iconsSrc = readText('native/app/src/main/java/com/selfcarehero/nativeapp/ui/components/CairnIcons.kt');
    assert.equal(/\bfun\s+strokePath\b/.test(iconsSrc), false, 'Dead strokePath stub must remain removed from CairnIcons.kt');
    const definedIcons = new Set([...iconsSrc.matchAll(/\b(?:val|fun)\s+([A-Za-z0-9_]+)/g)].map((m) => m[1]));
    for (const ktRel of walkFiles('native/app/src/main/java/com/selfcarehero/nativeapp/ui', '.kt')) {
      const uiSrc = readText(ktRel);
      for (const m of uiSrc.matchAll(/CairnIcons\.([A-Za-z0-9_]+)/g)) {
        assert.ok(definedIcons.has(m[1]), `${ktRel} references missing CairnIcons.${m[1]}`);
      }
    }

    const oemDialog = readText('native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/OemBatteryGuideDialog.kt');
    assert.ok(oemDialog.includes('OemBatteryGuideCatalog'), 'OemBatteryGuideDialog.kt must consume OemBatteryGuideCatalog');

    const vm = readText('native/app/src/main/java/com/selfcarehero/nativeapp/ui/SanctuaryViewModel.kt');
    assert.ok(vm.includes('stateMutationMutex'), 'SanctuaryViewModel.kt must guard state mutations with Mutex');
    assert.ok(vm.includes('EntityRelationEngine') || vm.includes('EcosystemCascadeAndUndoEngine'), 'SanctuaryViewModel.kt must delegate cascades');
    for (const deadFn of ['fun deleteNodeItem', 'fun toggleTimeBlockingAutoBuffer', 'fun applyMissedTimeBlockDecision', 'fun setActiveRoutine']) {
      assert.equal(vm.includes(deadFn), false, `Dead ViewModel method ${deadFn} must remain removed`);
    }

    for (const modRel of [
      'native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/PluginEditorDialogs.kt',
      'native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/GrowthVirtuesAndModals.kt',
    ]) {
      const modSrc = readText(modRel);
      assert.equal(/Color\.White|Color\.Black|Color\(0x|FontWeight\.Black/.test(modSrc), false, `${modRel} violates Ink & Ember token rules`);
      assert.ok(/LocalSanctuaryStyle/.test(modSrc), `${modRel} must consume LocalSanctuaryStyle.current`);
    }

    for (const uiRel of [
      ...walkFiles('native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens', '.kt'),
      ...walkFiles('native/app/src/main/java/com/selfcarehero/nativeapp/ui/components', '.kt'),
    ]) {
      const uiSrc = readText(uiRel);
      assert.equal(/LocalDate\.parse\s*\(/.test(uiSrc), false, `${uiRel} must use DateTimeUtils.parseDateISO instead of unsafe LocalDate.parse`);
    }

    const relationTests = readText('native/app/src/test/java/com/selfcarehero/nativeapp/EntityRelationIntegrityTest.kt');
    assert.ok(relationTests.includes('@Test'), 'EntityRelationIntegrityTest.kt must contain @Test cases');
    assert.ok(relationTests.includes('deleteNodeSubtreeAndCascade'), 'Missing subtree cascade test');
    assert.ok(relationTests.includes('convertExplorationToGoalIdempotent'), 'Missing idempotent exploration conversion test');
  });

  test('Room DAO, cipher guard, EcosystemCascade Models contract, atomic ViewModel ripples, and >=48dp hitboxes hold', () => {
    const daoSrc = readText('native/app/src/main/java/com/selfcarehero/nativeapp/data/SanctuaryDao.kt');
    assert.equal(
      /if\s*\(\s*ecosystemFeed\.isNotEmpty\(\)\s*\)\s*clearEcosystemFeed\(\)/.test(daoSrc),
      false,
      'SanctuaryDao.replaceAllAtomically must clearEcosystemFeed unconditionally'
    );
    assert.ok(/\bclearEcosystemFeed\(\)/.test(daoSrc), 'SanctuaryDao must call clearEcosystemFeed()');

    const repoSrc = readText('native/app/src/main/java/com/selfcarehero/nativeapp/data/SanctuaryRepository.kt');
    assert.ok(
      repoSrc.includes('startsWith("enc_v1:")'),
      'SanctuaryRepository.loadEncryptedCompanionStore must not return raw enc_v1 ciphertext on decrypt failure'
    );

    const ecoSrc = readText('native/app/src/main/java/com/selfcarehero/nativeapp/domain/EcosystemCascadeAndUndoEngine.kt');
    const xpSrc = readText('native/app/src/main/java/com/selfcarehero/nativeapp/domain/XpAndStreakEngine.kt');
    const testSynergySrc = readText('native/app/src/test/java/com/selfcarehero/nativeapp/WholeAppSynergyAndOverhaulTest.kt');
    for (const staleSym of [
      '.completedDate',
      'm.completed',
      'CompoundingDataPoint',
      '.linkedEntityId',
      '.domainId',
      '.history',
      '?.prompt',
      'minimumStepDescription',
      'standardStepDescription',
      'it.status == "completed"',
    ]) {
      assert.equal(ecoSrc.includes(staleSym), false, `EcosystemCascadeAndUndoEngine references stale field ${staleSym}`);
    }
    assert.equal(
      /minimumStepDescription|standardStepDescription/.test(testSynergySrc),
      false,
      'WholeAppSynergyAndOverhaulTest must use minimumTitle/standardTitle'
    );
    assert.ok(xpSrc.includes('fun recordHabitDelta('), 'XpAndStreakEngine must define recordHabitDelta');

    const vm = readText('native/app/src/main/java/com/selfcarehero/nativeapp/ui/SanctuaryViewModel.kt');
    assert.ok(vm.includes('private fun updateStateWithRipple('), 'SanctuaryViewModel must centralize atomic mutex ripples via updateStateWithRipple');
    assert.equal(
      /EcosystemCascadeAndUndoEngine\.\w+\(\s*state\s*=\s*appState\.value/.test(vm),
      false,
      'SanctuaryViewModel must not compute cascades on stale appState.value outside updateState mutex'
    );

    const mainSrc = readText('native/app/src/main/java/com/selfcarehero/nativeapp/MainActivity.kt');
    for (const hubKey of ['"workout"', '"reading"', '"roadmap"', '"system"', '"wellbeing"', '"impact"', '"breath"', '"recall"']) {
      assert.ok(mainSrc.includes(hubKey), `MainActivity EcosystemFeedModal routing missing ${hubKey}`);
    }

    const feedSheetSrc = readText('native/app/src/main/java/com/selfcarehero/nativeapp/ui/components/EcosystemFeedSheet.kt');
    assert.ok(feedSheetSrc.includes('"breath" to "Breath"'), 'EcosystemFeedSheet missing Breath filter chip');
    assert.equal(/heightIn\(min\s*=\s*(?:36|44)\.dp\)/.test(feedSheetSrc), false, 'EcosystemFeedSheet buttons must be >=48dp');

    const themePanelSrc = readText('native/app/src/main/java/com/selfcarehero/nativeapp/ui/components/ThemeAndSafeguardsPanels.kt');
    assert.ok(themePanelSrc.includes('import androidx.compose.foundation.layout.sizeIn'), 'ThemeAndSafeguardsPanels must import sizeIn');

    for (const uiRel of walkFiles('native/app/src/main/java/com/selfcarehero/nativeapp/ui', '.kt')) {
      const uiSrc = readText(uiRel);
      if (/\bsizeIn\s*\(/.test(uiSrc)) {
        assert.ok(uiSrc.includes('import androidx.compose.foundation.layout.sizeIn'), `${uiRel} uses sizeIn without import`);
      }
      if (/\bheightIn\s*\(/.test(uiSrc)) {
        assert.ok(uiSrc.includes('import androidx.compose.foundation.layout.heightIn'), `${uiRel} uses heightIn without import`);
      }
    }
  });
});

