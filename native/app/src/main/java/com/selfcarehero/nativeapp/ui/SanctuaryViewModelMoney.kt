package com.selfcarehero.nativeapp.ui

import com.selfcarehero.nativeapp.data.VaultLoadState
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.MoneyAccount
import com.selfcarehero.nativeapp.domain.MoneyAccountKind
import com.selfcarehero.nativeapp.domain.MoneyBudgetCap
import com.selfcarehero.nativeapp.domain.MoneyClientDelivery
import com.selfcarehero.nativeapp.domain.MoneyCommitment
import com.selfcarehero.nativeapp.domain.MoneyContentItem
import com.selfcarehero.nativeapp.domain.MoneyContentStage
import com.selfcarehero.nativeapp.domain.MoneyCurrencyHelper
import com.selfcarehero.nativeapp.domain.MoneyDeliveryStatus
import com.selfcarehero.nativeapp.domain.MoneyFinanceScope
import com.selfcarehero.nativeapp.domain.MoneyForecastInputs
import com.selfcarehero.nativeapp.domain.MoneyFxReferenceRate
import com.selfcarehero.nativeapp.domain.MoneyLead
import com.selfcarehero.nativeapp.domain.MoneyLeadStage
import com.selfcarehero.nativeapp.domain.MoneyMilestone
import com.selfcarehero.nativeapp.domain.MoneyOffer
import com.selfcarehero.nativeapp.domain.MoneyOpportunityEvidence
import com.selfcarehero.nativeapp.domain.MoneyOpportunityScorecard
import com.selfcarehero.nativeapp.domain.MoneyPillarCurriculumCatalog
import com.selfcarehero.nativeapp.domain.MoneyPillarEngine
import com.selfcarehero.nativeapp.domain.MoneyPillarState
import com.selfcarehero.nativeapp.domain.MoneyPortfolioItem
import com.selfcarehero.nativeapp.domain.MoneySelfAssessment
import com.selfcarehero.nativeapp.domain.MoneyTransaction
import com.selfcarehero.nativeapp.domain.MoneyTxDirection
import com.selfcarehero.nativeapp.domain.MoneyTxStatus
import com.selfcarehero.nativeapp.domain.MoneyUnitEconomicsInputs
import com.selfcarehero.nativeapp.domain.MoneyVenture
import com.selfcarehero.nativeapp.domain.MoneyVentureModelKind
import com.selfcarehero.nativeapp.domain.MoneyVentureStatus
import com.selfcarehero.nativeapp.domain.MoneyWipTransitionResult

private fun SanctuaryViewModel.isMoneyVaultLocked(): Boolean {
    if (vaultLoadState.value is VaultLoadState.LockedOrCorrupt) {
        showToast("Vault is locked or unreadable — unlock or restore a backup before making changes.")
        return true
    }
    return false
}

private inline fun SanctuaryViewModel.mutateMoney(
    crossinline transform: (MoneyPillarState, Long) -> MoneyPillarState
) {
    if (isMoneyVaultLocked()) return
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val base = MoneyPillarEngine.sanitizeState(s.moneyPillar)
        s.copy(moneyPillar = transform(base, nowMs).copy(lastUpdatedMs = nowMs))
    }
}

fun SanctuaryViewModel.openMoneyPillar(tab: String? = null) {
    val validTab = tab?.takeIf { it in MoneyPillarEngine.validTabs }
    if (validTab != null || appState.value.moneyPillar == null) {
        updateState(rescheduleAlarms = false) { s ->
            val base = MoneyPillarEngine.sanitizeState(s.moneyPillar)
            s.copy(moneyPillar = base.copy(activeTab = validTab ?: base.activeTab))
        }
    }
    _moneyPillarOpen.value = true
    savedStateHandle["moneyPillarOpen"] = true
}

fun SanctuaryViewModel.closeMoneyPillar() {
    _moneyPillarOpen.value = false
    savedStateHandle["moneyPillarOpen"] = false
}

fun SanctuaryViewModel.selectMoneyTab(tab: String) {
    if (tab !in MoneyPillarEngine.validTabs) return
    updateState(rescheduleAlarms = false) { s ->
        val base = MoneyPillarEngine.sanitizeState(s.moneyPillar)
        s.copy(moneyPillar = base.copy(activeTab = tab))
    }
}

fun SanctuaryViewModel.toggleMoneyPrivacyMask() {
    mutateMoney { m, _ -> m.copy(privacyMasked = !m.privacyMasked) }
}

fun SanctuaryViewModel.setMoneyPrimaryCurrency(code: String) {
    val norm = MoneyCurrencyHelper.normalizeCode(code)
    mutateMoney { m, _ -> m.copy(primaryCurrencyCode = norm) }
    showToast("Primary currency set to $norm")
}

fun SanctuaryViewModel.setMoneyMaxActiveVentures(maxActive: Int) {
    mutateMoney { m, _ -> m.copy(maxActiveVentures = maxActive.coerceIn(1, 5)) }
}

fun SanctuaryViewModel.selectMoneyProgramme(programmeId: String) {
    if (MoneyPillarCurriculumCatalog.programmeById(programmeId) == null) return
    mutateMoney { m, _ -> m.copy(activePathwayId = programmeId) }
}

fun SanctuaryViewModel.selectMoneyTrackAndLesson(trackId: String, lessonId: String? = null) {
    val track = MoneyPillarCurriculumCatalog.trackById(trackId) ?: return
    val resolvedLesson = lessonId?.takeIf { MoneyPillarCurriculumCatalog.lessonById(it) != null }
        ?: MoneyPillarCurriculumCatalog.lessonsForTrack(track.id).firstOrNull()?.id
        ?: return
    mutateMoney { m, _ ->
        val prev = m.lessonProgress[resolvedLesson]
        val nextProgress = m.lessonProgress.toMutableMap().apply {
            this[resolvedLesson] = (prev ?: com.selfcarehero.nativeapp.domain.MoneyLessonProgress(lessonId = resolvedLesson))
                .copy(explored = true)
        }
        m.copy(selectedTrackId = track.id, selectedLessonId = resolvedLesson, lessonProgress = nextProgress)
    }
}

fun SanctuaryViewModel.selectMoneyVenture(ventureId: String) {
    mutateMoney { m, _ ->
        if (m.ventures.none { it.id == ventureId }) m else m.copy(selectedVentureId = ventureId)
    }
}

fun SanctuaryViewModel.archiveMoneyAccount(accountId: String) {
    mutateMoney { m, now ->
        m.copy(accounts = m.accounts.map { if (it.id == accountId) it.copy(archived = true, updatedAtMs = now) else it })
    }
    showToast("Account archived")
}

fun SanctuaryViewModel.addMoneyAccount(
    name: String,
    scope: MoneyFinanceScope,
    kind: MoneyAccountKind,
    currencyCode: String,
    openingBalanceMinor: Long,
    notes: String = ""
) {
    val cleanName = name.trim()
    if (cleanName.isEmpty()) {
        showToast("Enter an account name")
        return
    }
    val curr = MoneyCurrencyHelper.normalizeCode(currencyCode)
    mutateMoney { m, now ->
        val acct = MoneyAccount(
            id = DateTimeUtils.nextUniqueId("macct", now),
            name = cleanName,
            scope = scope,
            kind = kind,
            currencyCode = curr,
            openingBalanceMinor = openingBalanceMinor,
            notes = notes.trim(),
            createdAtMs = now,
            updatedAtMs = now
        )
        m.copy(accounts = listOf(acct) + m.accounts)
    }
    showToast("Account saved ($curr)")
}

fun SanctuaryViewModel.addMoneyTransaction(
    dateStr: String,
    scope: MoneyFinanceScope,
    direction: MoneyTxDirection,
    status: MoneyTxStatus,
    amountMinor: Long,
    currencyCode: String,
    category: String,
    accountId: String?,
    toAccountId: String? = null,
    ventureId: String? = null,
    counterparty: String = "",
    note: String = "",
    isEssential: Boolean = false
) {
    if (amountMinor <= 0L) {
        showToast("Enter a positive amount")
        return
    }
    val curr = MoneyCurrencyHelper.normalizeCode(currencyCode)
    mutateMoney { m, now ->
        val tx = MoneyTransaction(
            id = DateTimeUtils.nextUniqueId("mtx", now),
            dateStr = dateStr.ifBlank { DateTimeUtils.todayStr() },
            scope = scope,
            direction = direction,
            status = status,
            amountMinor = amountMinor,
            currencyCode = curr,
            category = category.trim().ifBlank { direction.label },
            accountId = accountId,
            toAccountId = toAccountId,
            ventureId = ventureId,
            counterparty = counterparty.trim(),
            note = note.trim(),
            isEssential = isEssential,
            createdAtMs = now,
            updatedAtMs = now
        )
        m.copy(transactions = listOf(tx) + m.transactions)
    }
    showToast("${direction.label} logged (${status.label})")
}

fun SanctuaryViewModel.updateMoneyTransaction(
    txId: String,
    dateStr: String,
    scope: MoneyFinanceScope,
    direction: MoneyTxDirection,
    status: MoneyTxStatus,
    amountMinor: Long,
    currencyCode: String,
    category: String,
    accountId: String?,
    toAccountId: String? = null,
    note: String = "",
    isEssential: Boolean = false
) {
    if (amountMinor <= 0L) {
        showToast("Enter a positive amount")
        return
    }
    val curr = MoneyCurrencyHelper.normalizeCode(currencyCode)
    mutateMoney { m, now ->
        m.copy(
            transactions = m.transactions.map { tx ->
                if (tx.id == txId) {
                    tx.copy(
                        dateStr = dateStr.ifBlank { tx.dateStr },
                        scope = scope,
                        direction = direction,
                        status = status,
                        amountMinor = amountMinor,
                        currencyCode = curr,
                        category = category.trim().ifBlank { direction.label },
                        accountId = accountId,
                        toAccountId = toAccountId,
                        note = note.trim(),
                        isEssential = isEssential,
                        updatedAtMs = now
                    )
                } else tx
            }
        )
    }
    showToast("Transaction updated")
}

fun SanctuaryViewModel.updateMoneyTransactionStatus(txId: String, nextStatus: MoneyTxStatus) {
    mutateMoney { m, now ->
        m.copy(
            transactions = m.transactions.map { tx ->
                if (tx.id == txId) tx.copy(status = nextStatus, updatedAtMs = now) else tx
            }
        )
    }
}

fun SanctuaryViewModel.deleteMoneyTransaction(txId: String) {
    mutateMoney { m, _ ->
        m.copy(transactions = m.transactions.filterNot { it.id == txId })
    }
    showToast("Ledger entry removed")
}

fun SanctuaryViewModel.addMoneyCommitment(
    title: String,
    scope: MoneyFinanceScope,
    amountMinor: Long,
    currencyCode: String,
    cadenceDays: Int,
    nextDueDateStr: String,
    category: String,
    isEssential: Boolean
) {
    val cleanTitle = title.trim()
    if (cleanTitle.isEmpty() || amountMinor <= 0L) {
        showToast("Enter title and positive amount")
        return
    }
    mutateMoney { m, now ->
        val item = MoneyCommitment(
            id = DateTimeUtils.nextUniqueId("mcm", now),
            title = cleanTitle,
            scope = scope,
            amountMinor = amountMinor,
            currencyCode = MoneyCurrencyHelper.normalizeCode(currencyCode),
            cadenceDays = cadenceDays.coerceIn(1, 365),
            nextDueDateStr = nextDueDateStr.ifBlank { DateTimeUtils.todayStr() },
            category = category.trim().ifBlank { "Bills" },
            isEssential = isEssential,
            createdAtMs = now
        )
        m.copy(commitments = listOf(item) + m.commitments)
    }
    showToast("Recurring commitment saved")
}

fun SanctuaryViewModel.logMoneyCommitmentNow(commitmentId: String, accountId: String? = null) {
    val today = DateTimeUtils.todayStr()
    mutateMoney { m, now ->
        MoneyPillarEngine.logCommitmentAsTransaction(m, commitmentId, accountId, today, now)
    }
    showToast("Logged recurring commitment & advanced next due date")
}

fun SanctuaryViewModel.deactivateMoneyCommitment(commitmentId: String) {
    mutateMoney { m, _ ->
        m.copy(commitments = m.commitments.map { if (it.id == commitmentId) it.copy(active = false) else it })
    }
    showToast("Commitment paused")
}

fun SanctuaryViewModel.addMoneyBudgetCap(
    scope: MoneyFinanceScope,
    category: String,
    currencyCode: String,
    monthlyCapMinor: Long
) {
    val cleanCat = category.trim()
    if (cleanCat.isEmpty() || monthlyCapMinor <= 0L) {
        showToast("Enter category and positive monthly cap")
        return
    }
    mutateMoney { m, now ->
        val curr = MoneyCurrencyHelper.normalizeCode(currencyCode)
        val filtered = m.budgetCaps.filterNot {
            it.scope == scope && it.currencyCode.equals(curr, true) && it.category.equals(cleanCat, true)
        }
        val cap = MoneyBudgetCap(
            id = DateTimeUtils.nextUniqueId("mbd", now),
            scope = scope,
            category = cleanCat,
            currencyCode = curr,
            monthlyCapMinor = monthlyCapMinor
        )
        m.copy(budgetCaps = listOf(cap) + filtered)
    }
    showToast("Budget cap updated")
}

fun SanctuaryViewModel.deleteMoneyBudgetCap(capId: String) {
    mutateMoney { m, _ ->
        m.copy(budgetCaps = m.budgetCaps.filterNot { it.id == capId })
    }
    showToast("Budget cap removed")
}

fun SanctuaryViewModel.saveMoneyFxReferenceRate(
    fromCurrency: String,
    toCurrency: String,
    rate: Double,
    asOfDate: String,
    note: String = ""
) {
    if (!rate.isFinite() || rate <= 0.0) {
        showToast("Enter a valid positive FX rate")
        return
    }
    val from = MoneyCurrencyHelper.normalizeCode(fromCurrency)
    val to = MoneyCurrencyHelper.normalizeCode(toCurrency)
    if (from == to) {
        showToast("Choose two different currencies")
        return
    }
    mutateMoney { m, now ->
        val entry = MoneyFxReferenceRate(
            id = DateTimeUtils.nextUniqueId("mfx", now),
            fromCurrency = from,
            toCurrency = to,
            rate = rate,
            asOfDate = asOfDate.ifBlank { DateTimeUtils.todayStr() },
            note = note.trim()
        )
        m.copy(optInFxRates = listOf(entry) + m.optInFxRates)
    }
    showToast("Saved display-only FX rate ($from → $to)")
}

fun SanctuaryViewModel.createMoneyVenture(
    name: String,
    modelKind: MoneyVentureModelKind,
    currencyCode: String,
    problemStatement: String = "",
    targetAudience: String = "",
    weeklyHoursBudget: Int = 5
) {
    val cleanName = name.trim()
    if (cleanName.isEmpty()) {
        showToast("Enter a venture name")
        return
    }
    mutateMoney { m, now ->
        val v = MoneyVenture(
            id = DateTimeUtils.nextUniqueId("mven", now),
            name = cleanName,
            modelKind = modelKind,
            status = MoneyVentureStatus.EVALUATING,
            currencyCode = MoneyCurrencyHelper.normalizeCode(currencyCode),
            problemStatement = problemStatement.trim(),
            targetAudience = targetAudience.trim(),
            weeklyHoursBudget = weeklyHoursBudget.coerceIn(1, 80),
            createdAtMs = now,
            updatedAtMs = now
        )
        m.copy(ventures = listOf(v) + m.ventures, selectedVentureId = v.id, activeTab = "ventures")
    }
    showToast("Added to Ventures as Evaluating")
}

fun SanctuaryViewModel.trySetMoneyVentureStatus(
    ventureId: String,
    targetStatus: MoneyVentureStatus,
    overrideReason: String? = null,
    onWipBlocked: (MoneyWipTransitionResult.BlockedByWipLimit) -> Unit = {}
) {
    if (isMoneyVaultLocked()) return
    val current = MoneyPillarEngine.sanitizeState(appState.value.moneyPillar)
    when (val res = MoneyPillarEngine.attemptSetVentureStatus(current, ventureId, targetStatus, overrideReason)) {
        is MoneyWipTransitionResult.BlockedByWipLimit -> onWipBlocked(res)
        is MoneyWipTransitionResult.Allowed -> {
            updateState(rescheduleAlarms = false) { s -> s.copy(moneyPillar = res.updatedState) }
            showToast("Venture status: ${targetStatus.label}")
        }
    }
}

fun SanctuaryViewModel.updateMoneyVentureScorecard(ventureId: String, scorecard: MoneyOpportunityScorecard) {
    val today = DateTimeUtils.todayStr()
    mutateMoney { m, now ->
        m.copy(
            ventures = m.ventures.map { v ->
                if (v.id == ventureId) v.copy(scorecard = scorecard.copy(evaluatedDateStr = today), updatedAtMs = now) else v
            }
        )
    }
    showToast("Self-rated scorecard saved")
}

fun SanctuaryViewModel.addMoneyOpportunityEvidence(evidence: MoneyOpportunityEvidence): List<String> {
    val today = DateTimeUtils.todayStr()
    val sanitized = MoneyPillarEngine.sanitizeOpportunityEvidence(evidence)
    val issues = MoneyPillarEngine.validateOpportunityEvidenceRecord(sanitized, today)
    mutateMoney { m, now -> MoneyPillarEngine.addOpportunityEvidence(m, sanitized, now) }
    if (issues.isEmpty()) {
        showToast("Evidence recorded")
    } else {
        showToast("Saved with issues — excluded from stage advancement")
    }
    return issues
}

fun SanctuaryViewModel.updateMoneyOpportunityEvidence(evidence: MoneyOpportunityEvidence): List<String> {
    val today = DateTimeUtils.todayStr()
    val sanitized = MoneyPillarEngine.sanitizeOpportunityEvidence(evidence)
    val issues = MoneyPillarEngine.validateOpportunityEvidenceRecord(sanitized, today)
    mutateMoney { m, now -> MoneyPillarEngine.updateOpportunityEvidence(m, sanitized, now) }
    if (issues.isEmpty()) {
        showToast("Evidence updated")
    } else {
        showToast("Updated with issues — excluded from stage advancement")
    }
    return issues
}

fun SanctuaryViewModel.deleteMoneyOpportunityEvidence(evidenceId: String) {
    mutateMoney { m, now -> MoneyPillarEngine.deleteOpportunityEvidence(m, evidenceId, now) }
    showToast("Evidence record removed")
}

fun SanctuaryViewModel.updateMoneyVentureOperations(
    ventureId: String,
    weeklyHoursBudget: Int,
    systemsAndSopNote: String,
    delegationNote: String,
    distributionChannel: String = ""
) {
    mutateMoney { m, now ->
        m.copy(
            ventures = m.ventures.map { v ->
                if (v.id == ventureId) {
                    v.copy(
                        weeklyHoursBudget = weeklyHoursBudget.coerceIn(1, 80),
                        systemsAndSopNote = systemsAndSopNote.trim(),
                        delegationNote = delegationNote.trim(),
                        distributionChannel = distributionChannel.trim().ifBlank { v.distributionChannel },
                        updatedAtMs = now
                    )
                } else v
            }
        )
    }
    showToast("Venture operations & hours saved")
}

fun SanctuaryViewModel.deleteMoneyVenturePreservingLedger(ventureId: String) {
    mutateMoney { m, now -> MoneyPillarEngine.deleteVenturePreservingLedger(m, ventureId, now) }
    showToast("Venture removed (ledger history preserved)")
}

fun SanctuaryViewModel.addMoneyOffer(
    ventureId: String,
    title: String,
    deliverables: String,
    turnaroundDays: Int,
    revisionLimit: Int,
    priceMinor: Long,
    currencyCode: String
) {
    val cleanTitle = title.trim()
    if (cleanTitle.isEmpty()) {
        showToast("Enter an offer title")
        return
    }
    mutateMoney { m, now ->
        val offer = MoneyOffer(
            id = DateTimeUtils.nextUniqueId("moff", now),
            ventureId = ventureId,
            title = cleanTitle,
            deliverables = deliverables.trim(),
            turnaroundDays = turnaroundDays.coerceIn(1, 365),
            revisionLimit = revisionLimit.coerceIn(0, 20),
            priceMinor = priceMinor.coerceAtLeast(0L),
            currencyCode = MoneyCurrencyHelper.normalizeCode(currencyCode),
            createdAtMs = now
        )
        m.copy(offers = listOf(offer) + m.offers)
    }
    showToast("Offer saved")
}

fun SanctuaryViewModel.addMoneyLead(
    ventureId: String,
    name: String,
    channel: String,
    nextFollowUpDateStr: String,
    estimatedValueMinor: Long,
    currencyCode: String,
    note: String = ""
) {
    val cleanName = name.trim()
    if (cleanName.isEmpty()) {
        showToast("Enter lead name")
        return
    }
    mutateMoney { m, now ->
        val lead = MoneyLead(
            id = DateTimeUtils.nextUniqueId("mld", now),
            ventureId = ventureId,
            name = cleanName,
            channel = channel.trim().ifBlank { "DM" },
            stage = MoneyLeadStage.DISCOVERED,
            estimatedValueMinor = estimatedValueMinor.coerceAtLeast(0L),
            currencyCode = MoneyCurrencyHelper.normalizeCode(currencyCode),
            nextFollowUpDateStr = nextFollowUpDateStr.trim(),
            lastContactDateStr = DateTimeUtils.todayStr(),
            note = note.trim(),
            createdAtMs = now,
            updatedAtMs = now
        )
        m.copy(leads = listOf(lead) + m.leads)
    }
    showToast("Lead added")
}

fun SanctuaryViewModel.advanceMoneyLeadStage(leadId: String, nextStage: MoneyLeadStage) {
    val today = DateTimeUtils.todayStr()
    mutateMoney { m, now ->
        m.copy(
            leads = m.leads.map { l ->
                if (l.id == leadId) l.copy(stage = nextStage, lastContactDateStr = today, updatedAtMs = now) else l
            }
        )
    }
}

fun SanctuaryViewModel.convertMoneyWonLeadToDelivery(leadId: String, projectTitle: String? = null) {
    val today = DateTimeUtils.todayStr()
    mutateMoney { m, now ->
        MoneyPillarEngine.convertWonLeadToDelivery(m, leadId, projectTitle, today, now).first
    }
    showToast("Lead marked Won & converted to Client Delivery")
}

fun SanctuaryViewModel.addMoneyClientDelivery(
    ventureId: String,
    clientName: String,
    projectTitle: String,
    agreedFeeMinor: Long,
    currencyCode: String,
    deadlineDateStr: String
) {
    if (clientName.trim().isEmpty() || projectTitle.trim().isEmpty()) {
        showToast("Enter client name and project title")
        return
    }
    mutateMoney { m, now ->
        val d = MoneyClientDelivery(
            id = DateTimeUtils.nextUniqueId("mdel", now),
            ventureId = ventureId,
            clientName = clientName.trim(),
            projectTitle = projectTitle.trim(),
            status = MoneyDeliveryStatus.SCOPED,
            agreedFeeMinor = agreedFeeMinor.coerceAtLeast(0L),
            currencyCode = MoneyCurrencyHelper.normalizeCode(currencyCode),
            deadlineDateStr = deadlineDateStr.trim(),
            createdAtMs = now,
            updatedAtMs = now
        )
        m.copy(deliveries = listOf(d) + m.deliveries)
    }
    showToast("Client delivery added")
}

fun SanctuaryViewModel.updateMoneyDeliveryStatus(deliveryId: String, status: MoneyDeliveryStatus) {
    val today = DateTimeUtils.todayStr()
    mutateMoney { m, now ->
        m.copy(
            deliveries = m.deliveries.map { d ->
                if (d.id == deliveryId) {
                    d.copy(
                        status = status,
                        completedDateStr = if (status == MoneyDeliveryStatus.COMPLETED) today else d.completedDateStr,
                        updatedAtMs = now
                    )
                } else d
            }
        )
    }
}

fun SanctuaryViewModel.logMoneyDeliveryToLedger(deliveryId: String, status: MoneyTxStatus = MoneyTxStatus.RECEIVED) {
    val delivery = appState.value.moneyPillar?.deliveries?.firstOrNull { it.id == deliveryId }
    if (delivery == null || delivery.agreedFeeMinor <= 0L) {
        showToast("Set a positive agreed fee on the delivery first")
        return
    }
    val today = DateTimeUtils.todayStr()
    mutateMoney { m, now ->
        MoneyPillarEngine.logDeliveryFeeToLedger(m, deliveryId, status, null, today, now).first
    }
    showToast("Logged ${delivery.clientName} fee to Ledger (${status.label})")
}

fun SanctuaryViewModel.deleteMoneyDeliveryPreservingLedger(deliveryId: String) {
    mutateMoney { m, now -> MoneyPillarEngine.deleteDeliveryPreservingLedger(m, deliveryId, now) }
    showToast("Delivery removed (ledger entries preserved)")
}

fun SanctuaryViewModel.addMoneyPortfolioItem(
    ventureId: String?,
    title: String,
    kind: String,
    formatOrStack: String,
    urlOrRef: String = "",
    outcomeNote: String = ""
) {
    val cleanTitle = title.trim()
    if (cleanTitle.isEmpty()) {
        showToast("Enter portfolio item title")
        return
    }
    mutateMoney { m, now ->
        val item = MoneyPortfolioItem(
            id = DateTimeUtils.nextUniqueId("mpf", now),
            ventureId = ventureId,
            title = cleanTitle,
            kind = kind,
            formatOrStack = formatOrStack.trim(),
            urlOrRef = urlOrRef.trim(),
            outcomeNote = outcomeNote.trim(),
            createdDateStr = DateTimeUtils.todayStr()
        )
        m.copy(portfolioItems = listOf(item) + m.portfolioItems)
    }
    showToast("Portfolio sample added")
}

fun SanctuaryViewModel.addMoneyContentItem(
    ventureId: String?,
    title: String,
    platform: String,
    hookOrAngle: String,
    ctaGoal: String = "",
    metricNote: String = ""
) {
    val cleanTitle = title.trim()
    if (cleanTitle.isEmpty()) {
        showToast("Enter content title")
        return
    }
    mutateMoney { m, now ->
        val item = MoneyContentItem(
            id = DateTimeUtils.nextUniqueId("mcnt", now),
            ventureId = ventureId,
            title = cleanTitle,
            platform = platform.trim().ifBlank { "Shorts" },
            stage = MoneyContentStage.IDEA,
            hookOrAngle = hookOrAngle.trim(),
            ctaGoal = ctaGoal.trim(),
            metricNote = metricNote.trim(),
            createdAtMs = now,
            updatedAtMs = now
        )
        m.copy(contentItems = listOf(item) + m.contentItems)
    }
    showToast("Content item added")
}

fun SanctuaryViewModel.updateMoneyContentStage(contentId: String, stage: MoneyContentStage) {
    mutateMoney { m, now ->
        m.copy(
            contentItems = m.contentItems.map { c ->
                if (c.id == contentId) c.copy(stage = stage, updatedAtMs = now) else c
            }
        )
    }
}

fun SanctuaryViewModel.addMoneyMilestone(
    title: String,
    category: String,
    targetAmountMinor: Long?,
    currencyCode: String,
    targetDateStr: String,
    createRoadmapGoal: Boolean = true
) {
    val cleanTitle = title.trim()
    if (cleanTitle.isEmpty()) {
        showToast("Enter milestone title")
        return
    }
    if (isMoneyVaultLocked()) return
    val now = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val base = MoneyPillarEngine.sanitizeState(s.moneyPillar)
        val (afterGoal, linkedGoal) = if (createRoadmapGoal) {
            MoneyPillarEngine.createLinkedRoadmapGoal(s, cleanTitle, "Money Pillar milestone ($category)", targetDateStr, now)
        } else {
            s to null
        }
        val ms = MoneyMilestone(
            id = DateTimeUtils.nextUniqueId("mms", now),
            title = cleanTitle,
            category = category,
            targetAmountMinor = targetAmountMinor,
            currencyCode = MoneyCurrencyHelper.normalizeCode(currencyCode),
            targetDateStr = targetDateStr.trim(),
            linkedRoadmapGoalId = linkedGoal?.id,
            createdAtMs = now
        )
        afterGoal.copy(moneyPillar = base.copy(milestones = listOf(ms) + base.milestones, lastUpdatedMs = now))
    }
    showToast(if (createRoadmapGoal) "Milestone saved & linked to Roadmap" else "Milestone saved")
}

fun SanctuaryViewModel.toggleMoneyMilestoneAchieved(milestoneId: String) {
    val today = DateTimeUtils.todayStr()
    mutateMoney { m, _ ->
        m.copy(
            milestones = m.milestones.map { ms ->
                if (ms.id == milestoneId) {
                    val next = !ms.achieved
                    ms.copy(achieved = next, achievedDateStr = if (next) today else "")
                } else ms
            }
        )
    }
}

fun SanctuaryViewModel.submitMoneyExercise(
    lessonId: String,
    selectedOptionIndex: Int? = null,
    numericRaw: String = "",
    reflectionText: String = "",
    onFeedback: (Boolean, String) -> Unit = { _, _ -> }
) {
    if (isMoneyVaultLocked()) return
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    val current = MoneyPillarEngine.sanitizeState(appState.value.moneyPillar)
    val outcome = MoneyPillarEngine.evaluateExercise(
        state = current,
        lessonId = lessonId,
        selectedOptionIndex = selectedOptionIndex,
        numericRaw = numericRaw,
        reflectionText = reflectionText,
        todayStr = today,
        nowMs = now
    ) ?: return
    updateState(rescheduleAlarms = false) { s -> s.copy(moneyPillar = outcome.updatedState) }
    onFeedback(outcome.attempt.passed, outcome.attempt.feedback)
    if (outcome.attempt.passed) {
        showToast(if (outcome.competencyAdvanced) "Passed — competency stage advanced" else "Passed")
    }
}

fun SanctuaryViewModel.saveMoneyLessonToRecall(lessonId: String) {
    if (isMoneyVaultLocked()) return
    val lesson = MoneyPillarCurriculumCatalog.lessonById(lessonId) ?: return
    val already = appState.value.learnedItems.orEmpty()
        .any { it.title.equals(lesson.title, ignoreCase = true) && it.domain == "money" }
    if (already) {
        showToast("Already in Active Recall")
        return
    }
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        MoneyPillarEngine.saveMoneyConceptToRecall(s, lessonId, today, now).first
    }
    showToast("Saved to Active Recall queue")
}

fun SanctuaryViewModel.toggleMoneyProgrammeMilestone(programmeId: String, milestoneId: String, note: String? = null) {
    val today = DateTimeUtils.todayStr()
    mutateMoney { m, now ->
        MoneyPillarEngine.toggleProgrammeMilestone(m, programmeId, milestoneId, note, today, now)
    }
}

fun SanctuaryViewModel.saveMoneyProgrammeRetro(
    programmeId: String,
    clientsWon: Int,
    revenueMinor: Long,
    currencyCode: String,
    lessonsLearned: String,
    nextDecision: String
) {
    val today = DateTimeUtils.todayStr()
    mutateMoney { m, now ->
        MoneyPillarEngine.saveProgrammeRetro(
            state = m,
            programmeId = programmeId,
            clientsWon = clientsWon,
            revenueMinor = revenueMinor,
            currencyCode = currencyCode,
            lessonsLearned = lessonsLearned,
            nextDecision = nextDecision,
            todayStr = today,
            nowMs = now
        )
    }
    showToast("Honest retro saved")
}

fun SanctuaryViewModel.scheduleMoneyFocusBlock(title: String, minutes: Int, linkedEntityId: String? = null) {
    if (isMoneyVaultLocked()) return
    val today = DateTimeUtils.todayStr()
    updateState(rescheduleAlarms = false) { s ->
        MoneyPillarEngine.scheduleMoneyTimeBlock(s, title, minutes, linkedEntityId, today).first
    }
    showToast("Scheduled ${minutes}m Time Block for today")
}

fun SanctuaryViewModel.saveMoneySelfAssessment(assessment: MoneySelfAssessment) {
    val today = DateTimeUtils.todayStr()
    mutateMoney { m, _ -> m.copy(selfAssessment = assessment.copy(updatedDateStr = today)) }
    showToast("Financial self-assessment saved")
}

fun SanctuaryViewModel.toggleMoneyBiasCheck(biasId: String) {
    mutateMoney { m, _ ->
        val cur = m.selfAssessment.checkedBiases
        val next = if (biasId in cur) cur.filterNot { it == biasId } else cur + biasId
        m.copy(selfAssessment = m.selfAssessment.copy(checkedBiases = next, updatedDateStr = DateTimeUtils.todayStr()))
    }
}

fun SanctuaryViewModel.updateMoneyUnitEconomicsInputs(inputs: MoneyUnitEconomicsInputs) {
    mutateMoney { m, _ -> m.copy(unitEconomicsInputs = inputs) }
}

fun SanctuaryViewModel.updateMoneyForecastInputs(inputs: MoneyForecastInputs) {
    mutateMoney { m, _ -> m.copy(forecastInputs = inputs) }
}
