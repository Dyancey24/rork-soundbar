package com.rork.soundbar.ui.screens

import android.content.Intent
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Liquor
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rork.soundbar.data.LegalLinks
import com.rork.soundbar.data.MembershipState
import com.rork.soundbar.data.Plan
import com.rork.soundbar.ui.components.RaisedButton
import com.rork.soundbar.ui.theme.DisplaySerif
import com.rork.soundbar.ui.theme.LocalConcept

/** Where Access is bought, restored and managed. */
@Composable
fun MembershipScreen(
    membership: MembershipState,
    signedIn: Boolean,
    atLimit: Boolean,
    onPurchase: (android.app.Activity, Plan) -> Unit,
    onRestore: () -> Unit,
    onSignIn: () -> Unit,
    onClose: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val concept = LocalConcept.current
    val context = LocalContext.current
    val activity = LocalActivity.current
    var selected by rememberSaveable { mutableStateOf(Plan.YEARLY) }
    fun open(url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)))
        } catch (_: android.content.ActivityNotFoundException) {
            android.widget.Toast.makeText(context, url, android.widget.Toast.LENGTH_LONG).show()
        }
    }
    fun price(plan: Plan): String = membership.plans[plan]?.product?.price?.formatted ?: when (plan) {
        Plan.MONTHLY -> "$4.99"
        Plan.YEARLY -> "$49.99"
        Plan.LIFETIME -> "$119.99"
    }

    Box(modifier = modifier.fillMaxSize()) {
        BarGlow()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = contentPadding.calculateTopPadding() + 8.dp,
                    bottom = contentPadding.calculateBottomPadding() + 20.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(onClick = onClose, modifier = Modifier.align(Alignment.Start)) {
                Icon(Icons.Filled.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurface)
            }
            Text(
                text = concept.membershipTitle,
                fontFamily = DisplaySerif,
                fontSize = 34.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = concept.membershipTagline,
                fontFamily = DisplaySerif,
                fontStyle = FontStyle.Italic,
                fontSize = 17.sp,
                color = MaterialTheme.colorScheme.primary
            )
            if (atLimit && !membership.isAccess) {
                Text(
                    text = concept.shelfLimitReason,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                PerkRow(Icons.Outlined.Liquor, concept.perkMixes)
                PerkRow(Icons.Outlined.Person, concept.perkProfile)
                PerkRow(Icons.Outlined.Edit, concept.perkRename)
            }

            if (membership.isAccess) {
                Text(
                    text = if (membership.isLifetime) concept.lifetimeActiveTitle else concept.accessActiveTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(concept.accessActiveBody, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val manage = membership.managementUrl
                if (!membership.isLifetime && manage != null) {
                    TextButton(onClick = { open(manage.toString()) }) { Text(concept.manageLabel) }
                }
            } else {
                PlanCard("Monthly", "${price(Plan.MONTHLY)} / month", null, selected == Plan.MONTHLY) {
                    selected = Plan.MONTHLY
                }
                PlanCard("Yearly", "${price(Plan.YEARLY)} / year", "Save 16%", selected == Plan.YEARLY) {
                    selected = Plan.YEARLY
                }
                PlanCard("Lifetime+", "${price(Plan.LIFETIME)} once", "★ Includes Lifetime+ badge", selected == Plan.LIFETIME) {
                    selected = Plan.LIFETIME
                }
                if (signedIn) {
                    RaisedButton(
                        onClick = { activity?.let { onPurchase(it, selected) } },
                        enabled = !membership.isBusy && membership.plans.containsKey(selected),
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                    ) {
                        Text(
                            text = when (selected) {
                                Plan.MONTHLY -> "Subscribe for ${price(selected)} / month"
                                Plan.YEARLY -> "Subscribe for ${price(selected)} / year"
                                Plan.LIFETIME -> "Buy Lifetime+ for ${price(selected)}"
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Text(
                        text = concept.buyNeedsAccount,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    RaisedButton(onClick = onSignIn, modifier = Modifier.fillMaxWidth()) {
                        Text(concept.createAccountLabel, fontWeight = FontWeight.SemiBold)
                    }
                }
                Text(
                    text = when (selected) {
                        Plan.MONTHLY -> "Renews monthly until cancelled in Google Play"
                        Plan.YEARLY -> "Renews yearly until cancelled in Google Play"
                        Plan.LIFETIME -> "One payment, no renewal"
                    },
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(concept.communityFreeLine, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
            }

            membership.notice?.let {
                Text(
                    text = concept.membershipNotice(it),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Row {
                TextButton(onClick = if (signedIn) onRestore else onSignIn) { Text("Restore", fontSize = 12.sp) }
                TextButton(onClick = { open(LegalLinks.TERMS_URL) }) { Text("Terms", fontSize = 12.sp) }
                TextButton(onClick = { open(LegalLinks.PRIVACY_URL) }) { Text("Privacy", fontSize = 12.sp) }
            }
        }
    }
}

@Composable
private fun PerkRow(icon: ImageVector, label: String) {
    Row(modifier = Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        Text(label, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(start = 14.dp))
    }
}

@Composable
private fun PlanCard(title: String, price: String, tag: String?, selected: Boolean, onSelect: () -> Unit) {
    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = selected, onClick = onSelect)
            Column(modifier = Modifier.padding(start = 6.dp)) {
                Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Text(price, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (tag != null) {
                    Text(tag, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
