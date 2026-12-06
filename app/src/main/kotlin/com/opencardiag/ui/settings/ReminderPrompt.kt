package com.opencardiag.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.opencardiag.R
import com.opencardiag.ui.theme.Spacing

/** Offered in Services while reminders are off, so the feature is found where it matters. */
@Composable
fun ReminderPrompt(
    onTurnOn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            ),
    ) {
        Row(modifier = Modifier.padding(Spacing.lg), verticalAlignment = Alignment.Top) {
            Icon(painterResource(R.drawable.ic_schedule), contentDescription = null)
            Column(
                modifier = Modifier.weight(1f).padding(start = Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Text(stringResource(R.string.reminders_prompt_title), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.reminders_prompt_body), style = MaterialTheme.typography.bodyMedium)
                Button(onClick = onTurnOn, modifier = Modifier.padding(top = Spacing.xs)) {
                    Text(stringResource(R.string.reminders_turn_on))
                }
            }
        }
    }
}
