package com.airdropfarmer.app.data.local

import kotlinx.serialization.Serializable

@Serializable
enum class CampaignStatus(val label: String) {
    DISCOVERED("Discovered"),
    ACTIVE("Active"),
    SNAPSHOT_SOON("Snapshot Soon"),
    CLAIMABLE("Claimable"),
    PAUSED("Paused"),
    ENDED("Ended")
}

@Serializable
enum class RiskStatus(val label: String) {
    LOW("Low Risk"),
    MEDIUM("Medium Risk"),
    HIGH("High Risk"),
    UNVERIFIED("Unverified")
}

@Serializable
enum class TaskMethod(val label: String) {
    AUTOMATIC("Automatic"),
    ASSISTED("Assisted"),
    MANUAL("Manual")
}

@Serializable
enum class TaskStatus(val label: String) {
    PENDING("Pending"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed"),
    SKIPPED("Skipped")
}

@Serializable
enum class ScheduleFrequency(val label: String, val intervalHours: Long) {
    DAILY("Daily", 24L),
    WEEKLY("Weekly", 168L),
    CUSTOM("Custom", 48L)
}

@Serializable
enum class EligibilityStatus(val label: String) {
    ELIGIBLE("Eligible"),
    NOT_ELIGIBLE("Not Eligible"),
    PENDING("Pending"),
    UNKNOWN("Unknown")
}

@Serializable
enum class ClaimStatus(val label: String) {
    UNCLAIMED("Unclaimed"),
    CLAIMED("Claimed"),
    VESTING("Vesting"),
    MISSED("Missed")
}

@Serializable
enum class ExpenseCategory(val label: String) {
    GAS("Gas Fee"),
    BRIDGE("Bridge Fee"),
    SWAP("Swap Fee"),
    OTHER("Other")
}

@Serializable
enum class WalletType(val label: String) {
    WATCH_ONLY("Watch-Only"),
    EXTERNAL_LINKED("External Ref"),
    INTERNAL_PLANNED("Internal (Phase 2)")
}

@Serializable
enum class CurrencyOption(val code: String, val symbol: String, val rateFromUsd: Double) {
    USD("USD", "$", 1.0),
    EUR("EUR", "€", 0.92),
    IDR("IDR", "Rp", 16200.0)
}
