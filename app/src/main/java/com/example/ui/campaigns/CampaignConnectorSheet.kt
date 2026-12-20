package com.example.ui.campaigns

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AccentKey
import com.example.data.model.AsyncOpState
import com.example.data.model.Campaign
import com.example.data.model.CampaignCategory
import com.example.data.model.ExtractedCampaignDraft
import com.example.data.model.StarterCampaignTemplates
import com.example.ui.components.AstralSurfaceCard
import com.example.ui.components.OrbitalLoader
import com.example.ui.components.accentColorFor
import com.example.ui.components.templateDrawableFor
import com.example.ui.theme.CoronaAmber
import com.example.ui.theme.DeepOrbitSurface
import com.example.ui.theme.EclipseGoldContainer
import com.example.ui.theme.FlareError
import com.example.ui.theme.FlareErrorContainer
import com.example.ui.theme.OnCoronaAmber
import com.example.ui.theme.OrbitalBorder
import com.example.ui.theme.PulsarCyan

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampaignConnectorSheet(
    initialCampaign: Campaign?,
    extractState: AsyncOpState<ExtractedCampaignDraft>,
    saving: Boolean,
    onDismiss: () -> Unit,
    onExtract: (String, String) -> Unit,
    onClearExtract: () -> Unit,
    onSave: (Campaign) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var mode by remember { mutableStateOf(if (initialCampaign != null) 1 else 0) } // 0=Import, 1=Manual, 2=Templates

    var pasteUrl by remember { mutableStateOf(initialCampaign?.donationUrl.orEmpty()) }
    var pasteText by remember { mutableStateOf("") }

    var title by remember { mutableStateOf(initialCampaign?.title.orEmpty()) }
    var organizer by remember { mutableStateOf(initialCampaign?.organizer.orEmpty()) }
    var category by remember { mutableStateOf(initialCampaign?.categoryEnum ?: CampaignCategory.COMMUNITY) }
    var story by remember { mutableStateOf(initialCampaign?.story.orEmpty()) }
    var goalText by remember { mutableStateOf(initialCampaign?.goalAmount?.takeIf { it > 0 }?.toInt()?.toString().orEmpty()) }
    var raisedText by remember { mutableStateOf(initialCampaign?.raisedAmount?.takeIf { it > 0 }?.toInt()?.toString().orEmpty()) }
    var deadline by remember { mutableStateOf(initialCampaign?.deadline.orEmpty()) }
    var donationUrl by remember { mutableStateOf(initialCampaign?.donationUrl.orEmpty()) }
    var talkingPointsText by remember { mutableStateOf(initialCampaign?.talkingPoints?.joinToString("\n").orEmpty()) }
    var milestonesText by remember { mutableStateOf(initialCampaign?.milestones?.joinToString("\n").orEmpty()) }
    var accentKey by remember { mutableStateOf(initialCampaign?.accentEnum ?: AccentKey.CORONA) }
    var coverKey by remember { mutableStateOf(initialCampaign?.coverDrawableKey.orEmpty()) }

    LaunchedEffect(extractState) {
        if (extractState is AsyncOpState.Success) {
            val d = extractState.data
            if (d.title.isNotBlank()) title = d.title
            if (d.organizer.isNotBlank()) organizer = d.organizer
            category = d.category
            if (d.story.isNotBlank()) story = d.story
            if (d.goalAmount > 0) goalText = d.goalAmount.toInt().toString()
            if (d.raisedAmount > 0) raisedText = d.raisedAmount.toInt().toString()
            if (d.deadline.isNotBlank()) deadline = d.deadline
            if (d.donationUrl.isNotBlank()) donationUrl = d.donationUrl
            if (d.talkingPoints.isNotEmpty()) talkingPointsText = d.talkingPoints.joinToString("\n")
            if (d.milestones.isNotEmpty()) milestonesText = d.milestones.joinToString("\n")
            mode = 1
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DeepOrbitSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = if (initialCampaign != null) "Edit Campaign" else "Connect Campaign",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val tabs = listOf("AI Import", "Manual", "Templates")
                tabs.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = mode == idx,
                        onClick = { mode = idx },
                        shape = SegmentedButtonDefaults.itemShape(idx, tabs.size),
                    ) {
                        Text(label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            when (mode) {
                0 -> {
                    Text(
                        text = "Paste a fundraiser URL and/or campaign description. Gemini extracts the title, goal, story, talking points, and milestones automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = pasteUrl,
                        onValueChange = { pasteUrl = it },
                        label = { Text("Campaign URL (optional)") },
                        leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null, tint = PulsarCyan) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("import_url_input"),
                    )
                    OutlinedTextField(
                        value = pasteText,
                        onValueChange = { pasteText = it },
                        label = { Text("Paste campaign story, pitch, or email") },
                        minLines = 5,
                        modifier = Modifier.fillMaxWidth().testTag("import_text_input"),
                    )
                    when (extractState) {
                        is AsyncOpState.Loading -> OrbitalLoader(extractState.label, modifier = Modifier.fillMaxWidth())
                        is AsyncOpState.Error -> Surface(
                            color = FlareErrorContainer,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, FlareError.copy(alpha = 0.45f)),
                        ) {
                            Text(extractState.message, color = FlareError, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                        }
                        else -> Unit
                    }
                    Button(
                        onClick = { onExtract(pasteText, pasteUrl) },
                        enabled = (pasteText.isNotBlank() || pasteUrl.isNotBlank()) && extractState !is AsyncOpState.Loading,
                        colors = ButtonDefaults.buttonColors(containerColor = CoronaAmber, contentColor = OnCoronaAmber),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("extract_campaign_button"),
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Extract with Gemini")
                    }
                    Text(
                        text = "Tip: Some fundraising sites block automated page fetches—if a link alone is limited, paste the page copy above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                1 -> {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(120) },
                        label = { Text("Campaign Title *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("campaign_title_input"),
                    )
                    OutlinedTextField(
                        value = organizer,
                        onValueChange = { organizer = it.take(100) },
                        label = { Text("Organizer / Nonprofit") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CampaignCategory.entries) { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EclipseGoldContainer,
                                    selectedLabelColor = CoronaAmber,
                                ),
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = goalText,
                            onValueChange = { goalText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Goal ($)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("campaign_goal_input"),
                        )
                        OutlinedTextField(
                            value = raisedText,
                            onValueChange = { raisedText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Raised ($)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("campaign_raised_input"),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = deadline,
                            onValueChange = { deadline = it.take(40) },
                            label = { Text("Deadline") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = donationUrl,
                            onValueChange = { donationUrl = it.take(500) },
                            label = { Text("Donation URL") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    OutlinedTextField(
                        value = story,
                        onValueChange = { story = it.take(4000) },
                        label = { Text("Campaign Story & Why It Matters") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = talkingPointsText,
                        onValueChange = { talkingPointsText = it },
                        label = { Text("Key Talking Points (one per line)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = milestonesText,
                        onValueChange = { milestonesText = it },
                        label = { Text("Milestones (one per line)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("Eclipse Accent", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AccentKey.entries) { ak ->
                            val tint = accentColorFor(ak)
                            FilterChip(
                                selected = accentKey == ak,
                                onClick = { accentKey = ak },
                                label = { Text(ak.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = tint.copy(alpha = 0.2f),
                                    selectedLabelColor = tint,
                                ),
                            )
                        }
                    }
                    Button(
                        onClick = {
                            onClearExtract()
                            onSave(
                                Campaign(
                                    id = initialCampaign?.id.orEmpty(),
                                    title = title.trim(),
                                    organizer = organizer.trim(),
                                    category = category.name,
                                    story = story.trim(),
                                    goalAmount = goalText.toDoubleOrNull() ?: 0.0,
                                    raisedAmount = raisedText.toDoubleOrNull() ?: 0.0,
                                    deadline = deadline.trim(),
                                    donationUrl = donationUrl.trim(),
                                    talkingPoints = talkingPointsText.lines().map { it.trim() }.filter { it.isNotEmpty() }.take(12),
                                    milestones = milestonesText.lines().map { it.trim() }.filter { it.isNotEmpty() }.take(12),
                                    accentKey = accentKey.name,
                                    coverDrawableKey = coverKey.ifBlank {
                                        when (category) {
                                            CampaignCategory.CLIMATE -> "img_template_solar"
                                            CampaignCategory.MEDICAL -> "img_template_medical"
                                            CampaignCategory.EDUCATION -> "img_template_stem"
                                            else -> "img_eclipse_hero"
                                        }
                                    },
                                    starterTemplate = initialCampaign?.starterTemplate ?: false,
                                ),
                            )
                        },
                        enabled = title.isNotBlank() && !saving,
                        colors = ButtonDefaults.buttonColors(containerColor = CoronaAmber, contentColor = OnCoronaAmber),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_campaign_button"),
                    ) {
                        Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (initialCampaign != null) "Save Changes" else "Connect Campaign")
                    }
                }

                2 -> {
                    Text(
                        text = "Clone a ready-to-launch fundraising campaign template into your workspace.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        StarterCampaignTemplates.forEach { tpl ->
                            AstralSurfaceCard(
                                onClick = {
                                    onSave(tpl.copy(id = ""))
                                },
                                borderColor = OrbitalBorder,
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Image(
                                        painter = painterResource(templateDrawableFor(tpl.coverDrawableKey)),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)),
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(tpl.categoryEnum.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = accentColorFor(tpl.accentEnum))
                                        Text(tpl.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                                        Text(tpl.story, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
