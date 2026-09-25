package com.lw.bubble.level.billing

/**
 * Product IDs. These must match EXACTLY what you create in the Play Console —
 * they are case-sensitive and cannot be renamed or reused after creation.
 *
 * ---------------------------------------------------------------------------
 * CREATE IN PLAY CONSOLE
 * ---------------------------------------------------------------------------
 * Monetise > Subscriptions > Create subscription
 *
 *   Product ID:  bubble_level_premium
 *   Name:        Bubble Level Premium
 *   Base plans (add all three to the SAME subscription):
 *     - weekly    : ID "weekly"    | Auto-renewing | 1 week
 *                   Offer: "freetrial" -> 3-day free trial, new customers only
 *     - monthly   : ID "monthly"   | Auto-renewing | 1 month
 *     - yearly    : ID "yearly"    | Auto-renewing | 1 year
 *
 * Monetise > In-app products > Create product
 *
 *   Product ID:  bubble_level_lifetime
 *   Name:        Bubble Level Premium (Lifetime)
 *   Type:        One-time purchase (non-consumable)
 *
 * ---------------------------------------------------------------------------
 * A note on the weekly plan, since you're mirroring the competitor's pricing:
 * a 3-day trial into a high weekly rate converts well, but Play has been
 * enforcing subscription-transparency rules more aggressively, and weekly
 * trial-traps are the exact pattern that draws manual review. If you ship it,
 * make sure the price, period and renewal are all visible on the paywall BEFORE
 * the purchase button (they are, in PaywallScreen) — that's what gets checked.
 * Offering monthly/yearly alongside it also reads as far less predatory.
 * ---------------------------------------------------------------------------
 */
object BillingIds {

    /** The single subscription product; base plans hang off it. */
    const val SUB_PREMIUM = "bubble_level_premium"

    /** Base plan IDs inside SUB_PREMIUM. */
    const val PLAN_WEEKLY = "weekly"
    const val PLAN_MONTHLY = "monthly"
    const val PLAN_YEARLY = "yearly"

    /** One-time non-consumable unlock. */
    const val INAPP_LIFETIME = "bubble_level_lifetime"

    val allSubs = listOf(SUB_PREMIUM)
    val allInApp = listOf(INAPP_LIFETIME)
}
