package com.mohatamim.smsbridge

import com.mohatamim.smsbridge.data.database.FilterRuleEntity
import com.mohatamim.smsbridge.data.model.FilterAction
import com.mohatamim.smsbridge.data.model.FilterCombinator
import com.mohatamim.smsbridge.data.model.FilterCondition
import com.mohatamim.smsbridge.data.model.FilterRuleType
import com.mohatamim.smsbridge.filtering.FilterEngine
import com.mohatamim.smsbridge.filtering.FilterRuleCodec
import com.mohatamim.smsbridge.filtering.RegexValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FilterEngineTest {

    private val engine = FilterEngine()

    private fun rule(
        id: Long,
        name: String,
        priority: Int,
        action: FilterAction,
        combinator: FilterCombinator,
        conditions: List<FilterCondition>,
        enabled: Boolean = true
    ): FilterRuleEntity = FilterRuleEntity(
        id = id,
        name = name,
        enabled = enabled,
        priority = priority,
        combinator = combinator.name,
        action = action.name,
        conditionsJson = FilterRuleCodec.encodeConditions(conditions)
    )

    @Test
    fun `no active rules allows all messages`() {
        val decision = engine.evaluate(emptyList(), "+8801712345678", "Hello world")
        assertTrue(decision.allowed)
    }

    @Test
    fun `blocklist rule blocks matching sender and allows others`() {
        val rules = listOf(
            rule(
                id = 1,
                name = "Spam Blocklist",
                priority = 10,
                action = FilterAction.BLOCK,
                combinator = FilterCombinator.OR,
                conditions = listOf(FilterCondition(FilterRuleType.BLOCKLIST, "SPAM, +1000000"))
            )
        )
        assertFalse(engine.evaluate(rules, "SPAM-ALERT", "Win a prize").allowed)
        assertTrue(engine.evaluate(rules, "+8801711111111", "OTP 4567").allowed)
    }

    @Test
    fun `allowlist mode blocks unmatched senders`() {
        val rules = listOf(
            rule(
                id = 1,
                name = "Banks Only",
                priority = 10,
                action = FilterAction.ALLOW,
                combinator = FilterCombinator.OR,
                conditions = listOf(FilterCondition(FilterRuleType.ALLOWLIST, "BANK, +8809612"))
            )
        )
        assertTrue(engine.evaluate(rules, "MYBANK", "Balance alert").allowed)
        assertFalse(engine.evaluate(rules, "FRIEND", "See you at 6").allowed)
    }

    @Test
    fun `AND combinator requires all conditions to match`() {
        val rules = listOf(
            rule(
                id = 1,
                name = "Bank OTP",
                priority = 10,
                action = FilterAction.ALLOW,
                combinator = FilterCombinator.AND,
                conditions = listOf(
                    FilterCondition(FilterRuleType.SENDER_STARTS_WITH, "+880"),
                    FilterCondition(FilterRuleType.REGEX, "\\b\\d{6}\\b"),
                    FilterCondition(FilterRuleType.MESSAGE_EXCLUDES, "promo")
                )
            )
        )
        assertTrue(engine.evaluate(rules, "+8801712345678", "Your code is 123456").allowed)
        assertFalse(engine.evaluate(rules, "+8801712345678", "Promo code is 123456").allowed)
        assertFalse(engine.evaluate(rules, "+14155550100", "Your code is 123456").allowed)
    }

    @Test
    fun `priority order decides first matching rule`() {
        val rules = listOf(
            rule(
                id = 1,
                name = "Allow OTP",
                priority = 20,
                action = FilterAction.ALLOW,
                combinator = FilterCombinator.OR,
                conditions = listOf(FilterCondition(FilterRuleType.MESSAGE_CONTAINS, "OTP"))
            ),
            rule(
                id = 2,
                name = "Block Bad Sender",
                priority = 5,
                action = FilterAction.BLOCK,
                combinator = FilterCombinator.OR,
                conditions = listOf(FilterCondition(FilterRuleType.SENDER_EQUALS, "FAKE"))
            )
        )
        val decision = engine.evaluate(rules, "FAKE", "Your OTP is 9999")
        assertFalse(decision.allowed)
        assertEquals("Block Bad Sender", decision.matchedRuleName)
    }

    @Test
    fun `sender contains and ends with work case insensitively`() {
        val rules = listOf(
            rule(
                id = 1,
                name = "Service Suffix",
                priority = 1,
                action = FilterAction.ALLOW,
                combinator = FilterCombinator.AND,
                conditions = listOf(
                    FilterCondition(FilterRuleType.SENDER_CONTAINS, "verify", caseSensitive = false),
                    FilterCondition(FilterRuleType.SENDER_ENDS_WITH, "hub", caseSensitive = false)
                )
            )
        )
        assertTrue(engine.evaluate(rules, "VerifyHub", "Code 111").allowed)
        assertFalse(engine.evaluate(rules, "VerifyApp", "Code 111").allowed)
    }

    @Test
    fun `regex validator rejects invalid syntax and nested quantifiers`() {
        assertTrue(RegexValidator.validate("^OTP:\\s*\\d{4,8}$").isValid)
        assertFalse(RegexValidator.validate("[unclosed").isValid)
        assertFalse(RegexValidator.validate("(a+)+$").isValid)
        assertFalse(RegexValidator.validate("(.*)*").isValid)
        assertFalse(RegexValidator.validate("").isValid)
    }

    @Test
    fun `disabled rules are ignored`() {
        val rules = listOf(
            rule(
                id = 1,
                name = "Disabled Block",
                priority = 1,
                action = FilterAction.BLOCK,
                combinator = FilterCombinator.OR,
                conditions = listOf(FilterCondition(FilterRuleType.MESSAGE_CONTAINS, "test")),
                enabled = false
            )
        )
        assertTrue(engine.evaluate(rules, "+15551234", "this is a test").allowed)
    }
}
