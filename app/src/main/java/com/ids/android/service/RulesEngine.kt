package com.ids.android.service

import com.ids.android.data.AppDatabase
import com.ids.android.data.entities.CustomRuleEntity
import com.ids.android.data.entities.RuleCondition
import com.ids.android.data.entities.CompositeRule
import com.ids.shared.models.NetworkPacket
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString

class RulesEngine(private val database: AppDatabase) {
    
    private val json = Json { ignoreUnknownKeys = true }
    
    /**
     * Evaluate all enabled rules against a packet
     */
    suspend fun evaluatePacket(packet: NetworkPacket): List<RuleMatch> {
        val enabledRules = database.customRuleDao().getEnabledRules().first()
        val matches = mutableListOf<RuleMatch>()
        
        for (rule in enabledRules) {
            if (evaluateRule(rule, packet)) {
                matches.add(
                    RuleMatch(
                        ruleId = rule.id,
                        ruleName = rule.name,
                        action = rule.action,
                        severity = rule.severity,
                        alertMessage = rule.alertMessage
                    )
                )
                
                // Increment match count
                database.customRuleDao().incrementMatchCount(rule.id)
            }
        }
        
        return matches
    }
    
    /**
     * Evaluate a single rule against a packet
     */
    private fun evaluateRule(rule: CustomRuleEntity, packet: NetworkPacket): Boolean {
        return when (rule.ruleType) {
            "IP" -> evaluateIpRule(rule, packet)
            "PORT" -> evaluatePortRule(rule, packet)
            "PROTOCOL" -> evaluateProtocolRule(rule, packet)
            "PATTERN" -> evaluatePatternRule(rule, packet)
            "COMPOSITE" -> evaluateCompositeRule(rule, packet)
            else -> false
        }
    }
    
    /**
     * Evaluate IP-based rule
     */
    private fun evaluateIpRule(rule: CustomRuleEntity, packet: NetworkPacket): Boolean {
        try {
            val condition = json.decodeFromString<RuleCondition>(rule.condition)
            val ipValue = when (condition.field) {
                "source_ip" -> packet.sourceIp
                "dest_ip", "destination_ip" -> packet.destinationIp
                else -> return false
            }
            
            return evaluateCondition(condition, ipValue)
        } catch (e: Exception) {
            return false
        }
    }
    
    /**
     * Evaluate port-based rule
     */
    private fun evaluatePortRule(rule: CustomRuleEntity, packet: NetworkPacket): Boolean {
        try {
            val condition = json.decodeFromString<RuleCondition>(rule.condition)
            val portValue = when (condition.field) {
                "source_port" -> packet.sourcePort.toString()
                "dest_port", "destination_port" -> packet.destinationPort.toString()
                else -> return false
            }
            
            return evaluateCondition(condition, portValue)
        } catch (e: Exception) {
            return false
        }
    }
    
    /**
     * Evaluate protocol-based rule
     */
    private fun evaluateProtocolRule(rule: CustomRuleEntity, packet: NetworkPacket): Boolean {
        try {
            val condition = json.decodeFromString<RuleCondition>(rule.condition)
            return evaluateCondition(condition, packet.protocol)
        } catch (e: Exception) {
            return false
        }
    }
    
    /**
     * Evaluate pattern-based rule (regex)
     */
    private fun evaluatePatternRule(rule: CustomRuleEntity, packet: NetworkPacket): Boolean {
        try {
            val condition = json.decodeFromString<RuleCondition>(rule.condition)
            val fieldValue = getFieldValue(condition.field, packet)
            return evaluateCondition(condition, fieldValue)
        } catch (e: Exception) {
            return false
        }
    }
    
    /**
     * Evaluate composite rule (multiple conditions with AND/OR)
     */
    private fun evaluateCompositeRule(rule: CustomRuleEntity, packet: NetworkPacket): Boolean {
        try {
            val compositeRule = json.decodeFromString<CompositeRule>(rule.condition)
            
            return when (compositeRule.operator) {
                "AND" -> compositeRule.conditions.all { condition ->
                    val fieldValue = getFieldValue(condition.field, packet)
                    evaluateCondition(condition, fieldValue)
                }
                "OR" -> compositeRule.conditions.any { condition ->
                    val fieldValue = getFieldValue(condition.field, packet)
                    evaluateCondition(condition, fieldValue)
                }
                else -> false
            }
        } catch (e: Exception) {
            return false
        }
    }
    
    /**
     * Evaluate a single condition
     */
    private fun evaluateCondition(condition: RuleCondition, actualValue: String): Boolean {
        val value = if (condition.caseSensitive) actualValue else actualValue.lowercase()
        val expected = if (condition.caseSensitive) condition.value else condition.value.lowercase()
        
        return when (condition.operator) {
            "equals" -> value == expected
            "not_equals" -> value != expected
            "contains" -> value.contains(expected)
            "not_contains" -> !value.contains(expected)
            "starts_with" -> value.startsWith(expected)
            "ends_with" -> value.endsWith(expected)
            "regex" -> {
                try {
                    Regex(condition.value).matches(actualValue)
                } catch (e: Exception) {
                    false
                }
            }
            "greater_than" -> {
                try {
                    value.toDouble() > expected.toDouble()
                } catch (e: Exception) {
                    false
                }
            }
            "less_than" -> {
                try {
                    value.toDouble() < expected.toDouble()
                } catch (e: Exception) {
                    false
                }
            }
            "in_range" -> {
                try {
                    val parts = expected.split("-")
                    if (parts.size == 2) {
                        val num = value.toDouble()
                        val min = parts[0].toDouble()
                        val max = parts[1].toDouble()
                        num in min..max
                    } else false
                } catch (e: Exception) {
                    false
                }
            }
            "in_list" -> {
                val list = expected.split(",").map { it.trim() }
                list.contains(value)
            }
            else -> false
        }
    }
    
    /**
     * Get field value from packet
     */
    private fun getFieldValue(field: String, packet: NetworkPacket): String {
        return when (field) {
            "source_ip" -> packet.sourceIp
            "dest_ip", "destination_ip" -> packet.destinationIp
            "source_port" -> packet.sourcePort.toString()
            "dest_port", "destination_port" -> packet.destinationPort.toString()
            "protocol" -> packet.protocol
            "packet_size" -> packet.packetSize.toString()
            "tcp_flags" -> packet.flagValues
            "bytes_sent" -> packet.bytesSent.toString()
            "bytes_received" -> packet.bytesReceived.toString()
            "packet_count" -> packet.packetCount.toString()
            else -> ""
        }
    }
    
    /**
     * Create a predefined rule
     */
    suspend fun createPredefinedRule(
        name: String,
        description: String,
        ruleType: String,
        condition: String,
        action: String,
        severity: String,
        alertMessage: String
    ): CustomRuleEntity {
        val rule = CustomRuleEntity(
            id = java.util.UUID.randomUUID().toString(),
            name = name,
            description = description,
            enabled = true,
            ruleType = ruleType,
            condition = condition,
            action = action,
            severity = severity,
            alertMessage = alertMessage,
            createdAt = System.currentTimeMillis(),
            lastModified = System.currentTimeMillis()
        )
        
        database.customRuleDao().insertRule(rule)
        return rule
    }
}

/**
 * Result of rule evaluation
 */
data class RuleMatch(
    val ruleId: String,
    val ruleName: String,
    val action: String,
    val severity: String,
    val alertMessage: String
)
