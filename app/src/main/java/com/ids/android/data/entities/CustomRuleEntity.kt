package com.ids.android.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "custom_rules")
data class CustomRuleEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val enabled: Boolean,
    val ruleType: String, // "IP", "PORT", "PROTOCOL", "PATTERN", "COMPOSITE"
    val condition: String, // JSON string of conditions
    val action: String, // "ALERT", "BLOCK", "LOG"
    val severity: String, // "Low", "Medium", "High", "Critical"
    val alertMessage: String,
    val createdAt: Long,
    val lastModified: Long,
    val matchCount: Int = 0
)

// Rule condition models (stored as JSON)
data class RuleCondition(
    val field: String, // "source_ip", "dest_ip", "source_port", "dest_port", "protocol", "packet_size"
    val operator: String, // "equals", "contains", "regex", "greater_than", "less_than", "in_range"
    val value: String,
    val caseSensitive: Boolean = false
)

data class CompositeRule(
    val operator: String, // "AND", "OR"
    val conditions: List<RuleCondition>
)
