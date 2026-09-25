package com.lw.bubble.level.ui.menu

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lw.bubble.level.R
import com.lw.bubble.level.billing.BillingIds
import com.lw.bubble.level.billing.BillingManager
import com.lw.bubble.level.billing.Offer
import com.lw.bubble.level.ui.common.findActivity
import com.lw.bubble.level.ui.theme.LevelTheme

private data class PaywallRow(val labelRes: Int, val premium: Boolean, val basic: Boolean)

@Composable
fun PaywallScreen(
    billing: BillingManager,
    onClose: () -> Unit,
) {
    val c = LevelTheme.colors
    val context = LocalContext.current
    val offers by billing.offers.collectAsStateWithLifecycle()
    val error by billing.purchaseError.collectAsStateWithLifecycle()

    // Re-query on every open. connect() alone won't do it once already connected,
    // so a base plan activated in Play Console mid-session would otherwise never appear.
    LaunchedEffect(Unit) { billing.refreshOffers() }

    LaunchedEffect(error) {
        error?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            billing.clearError()
        }
    }

    val rows = listOf(
        PaywallRow(R.string.feat_bubble_level, premium = true, basic = true),
        PaywallRow(R.string.feat_ruler_mode, premium = true, basic = true),
        PaywallRow(R.string.feat_keep_screen_on, premium = true, basic = false),
        PaywallRow(R.string.feat_laser_level, premium = true, basic = false),
        PaywallRow(R.string.feat_remove_ads, premium = true, basic = false),
    )

    // Prefer the weekly plan (the competitor's headline offer); fall back to
    // whatever Play actually returns so the button is never dead.
    val subOffers = offers.filter { it.productId == BillingIds.SUB_PREMIUM }
    val lifetime = offers.firstOrNull { it.productId == BillingIds.INAPP_LIFETIME }

    var selected by remember { mutableStateOf<Offer?>(null) }
    LaunchedEffect(offers) {
        if (selected == null) {
            selected = subOffers.firstOrNull { it.basePlanId == BillingIds.PLAN_WEEKLY }
                ?: subOffers.firstOrNull()
                ?: lifetime
        }
    }

    Column(
        Modifier.fillMaxSize().background(c.background).safeDrawingPadding().padding(20.dp),
    ) {
        Box(
            Modifier
                .align(Alignment.End)
                .size(40.dp)
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.close), tint = c.textMuted)
        }
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.paywall_title), color = c.textPrimary, fontSize = 32.sp,
            fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Text(stringResource(R.string.paywall_subtitle), color = c.textMuted, fontSize = 18.sp,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp), textAlign = TextAlign.Center)

        Spacer(Modifier.height(24.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Text(stringResource(R.string.col_premium), color = c.textMuted, fontSize = 14.sp,
                fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(24.dp))
            Text(stringResource(R.string.col_basic), color = c.textMuted, fontSize = 14.sp,
                fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(8.dp))
        }
        Spacer(Modifier.height(8.dp))

        rows.forEach { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(row.labelRes), color = c.textPrimary, fontSize = 18.sp,
                    modifier = Modifier.weight(1f))
                Marker(row.premium)
                Spacer(Modifier.width(40.dp))
                Marker(row.basic)
                Spacer(Modifier.width(8.dp))
            }
        }

        Spacer(Modifier.height(20.dp))

        // Plan chips (weekly / monthly / yearly / lifetime), whichever Play returns.
        // Show EVERY plan Play returns. Previously this was take(3), which silently
        // dropped a plan once weekly + monthly + yearly + lifetime all existed.
        // A horizontal scroll means the row never has to truncate.
        val allChoices = subOffers.sortedBy { planOrder(it.basePlanId) } + listOfNotNull(lifetime)
        if (allChoices.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                allChoices.forEach { offer ->
                    PlanChip(
                        offer = offer,
                        selected = selected === offer,
                        modifier = Modifier.width(108.dp),
                        onClick = { selected = offer },
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f))

        val chosen = selected
        val priceLine = when {
            chosen == null -> stringResource(R.string.loading_plans)
            chosen.hasFreeTrial -> "${chosen.formattedPrice}/${periodLabel(chosen.billingPeriod)} " +
                "· ${trialLabel(chosen.trialPeriod)}"
            chosen.billingPeriod != null ->
                "${chosen.formattedPrice}/${periodLabel(chosen.billingPeriod)}"
            else -> chosen.formattedPrice
        }

        Text(priceLine, color = c.textMuted, fontSize = 15.sp,
            modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Spacer(Modifier.height(10.dp))

        val ctaEnabled = chosen != null
        Box(
            Modifier.fillMaxWidth()
                .background(if (ctaEnabled) c.accent else c.surfaceHi, RoundedCornerShape(16.dp))
                .clickable(enabled = ctaEnabled) {
                    val activity = context.findActivity() ?: return@clickable
                    chosen?.let { billing.launchPurchase(activity, it) }
                }
                .padding(vertical = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (chosen?.hasFreeTrial == true) stringResource(R.string.start_free_trial)
                else stringResource(R.string.subscribe),
                color = if (ctaEnabled) Color.Black else c.textMuted,
                fontSize = 20.sp, fontWeight = FontWeight.Bold,
            )
        }

        Spacer(Modifier.height(10.dp))
        Text(
            when {
                chosen == null -> ""
                chosen.offerToken == null -> stringResource(R.string.paywall_legal_lifetime)
                chosen.hasFreeTrial -> stringResource(R.string.paywall_legal)
                else -> stringResource(R.string.paywall_legal_sub)
            },
            color = c.textMuted, fontSize = 11.sp, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.restore_purchases),
            color = c.accent, fontSize = 13.sp, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().clickable { billing.refreshOffers() },
        )
    }
}

@Composable
private fun PlanChip(offer: Offer, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = LevelTheme.colors
    val label = when (offer.basePlanId) {
        BillingIds.PLAN_WEEKLY -> stringResource(R.string.plan_weekly)
        BillingIds.PLAN_MONTHLY -> stringResource(R.string.plan_monthly)
        BillingIds.PLAN_YEARLY -> stringResource(R.string.plan_yearly)
        else -> stringResource(R.string.lifetime)
    }
    Column(
        modifier
            .background(c.surface, RoundedCornerShape(14.dp))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) c.accent else c.outline,
                shape = RoundedCornerShape(14.dp),
            )
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, color = if (selected) c.accent else c.textPrimary,
            fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Text(offer.formattedPrice, color = c.textMuted, fontSize = 12.sp)
    }
}

/** ISO-8601 period ("P1W") -> a short human label. */
private fun periodLabel(iso: String?): String = when (iso) {
    "P1W" -> "week"
    "P1M" -> "month"
    "P1Y" -> "year"
    "P3M" -> "3 months"
    "P6M" -> "6 months"
    else -> iso.orEmpty().removePrefix("P").lowercase()
}

private fun trialLabel(iso: String?): String {
    val days = when (iso) {
        "P3D" -> 3; "P7D", "P1W" -> 7; "P14D", "P2W" -> 14; "P1M" -> 30
        else -> null
    }
    return if (days != null) "$days-day free trial" else "free trial"
}

@Composable
private fun Marker(enabled: Boolean) {
    val c = LevelTheme.colors
    if (enabled) {
        Icon(Icons.Filled.Check, contentDescription = null, tint = c.accent)
    } else {
        Icon(Icons.Filled.Remove, contentDescription = null, tint = c.accent)
    }
}

/** Play returns base plans in arbitrary order; pin them to something sensible. */
private fun planOrder(basePlanId: String?): Int = when (basePlanId) {
    BillingIds.PLAN_WEEKLY -> 0
    BillingIds.PLAN_MONTHLY -> 1
    BillingIds.PLAN_YEARLY -> 2
    else -> 3
}
