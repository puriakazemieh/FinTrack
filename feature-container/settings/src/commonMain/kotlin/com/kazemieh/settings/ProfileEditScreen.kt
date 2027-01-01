package com.kazemieh.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.LocalAppTheme
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.previewColors
import com.kazemieh.designsystem.component.SnackbarController
import com.kazemieh.designsystem.component.jalali.JalaliDatePickerBottomSheet
import com.kazemieh.designsystem.component.localizedDigits
import com.kazemieh.designsystem.component.surface.PhotoDrop
import com.kazemieh.designsystem.component.surface.RecordGroup
import com.kazemieh.designsystem.component.surface.RecordInput
import com.kazemieh.designsystem.component.surface.RecordRow
import com.kazemieh.designsystem.component.surface.WidgetProgress
import com.kazemieh.designsystem.component.surface.recordDetailsHeader
import com.kazemieh.designsystem.component.surface.rememberRecordDetails
import com.kazemieh.jalali.JalaliCalendar
import fintrack.core.designsystem.generated.resources.*
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ProfileEditScreen(
    onBack: () -> Unit,
    viewModel: ProfileEditViewModel = koinViewModel()
) = CompositionLocalProvider(LocalFintrackColors provides LocalAppTheme.current.previewColors()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LocalFintrackColors.current
    val inset = LocalSpacing.current.pageInset
    val navigationBarHeight = with(LocalDensity.current) { WindowInsets.navigationBars.getBottom(this).toDp() }
    val saveBottomSpacing = (24.dp - navigationBarHeight).coerceAtLeast(0.dp)
    val details = rememberRecordDetails()
    val showDatePicker = remember { mutableStateOf(false) }
    val onIntent = viewModel::onIntent

    LaunchedEffect(viewModel) {
        viewModel.effect.collectLatest { effect ->
            when (effect) {
                ProfileEditEffect.ProfileSaved -> onBack()
                is ProfileEditEffect.ShowError -> SnackbarController.showMessage(effect.message)
            }
        }
    }

    if (showDatePicker.value) {
        val initialBirthday = remember(state.birthday) {
            val parts = state.birthday.split('/').mapNotNull(String::toIntOrNull)
            val savedDate = if (parts.size == 3) {
                runCatching { JalaliCalendar(parts[0], parts[1], parts[2]) }.getOrNull()
            } else null
            savedDate ?: JalaliCalendar(1373, 1, 1)
        }
        JalaliDatePickerBottomSheet(
            openSheet = showDatePicker,
            initialDate = initialBirthday,
            onConfirm = { onIntent(ProfileEditIntent.UpdateBirthday("${it.year}/${it.month}/${it.day}")) }
        )
    }

    Box(Modifier.fillMaxSize().background(colors.bg0)) {
        Column(Modifier.fillMaxSize().imePadding().padding(horizontal = inset).padding(top = 10.dp)) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 44.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(Modifier.width(32.dp).heightIn(min = 44.dp), contentAlignment = Alignment.Center) {
                    IconButton(onClick = onBack, modifier = Modifier.offset(x = (-4).dp).requiredSize(44.dp)) {
                        Icon(DesignIcons.ArrowLeft, stringResource(Res.string.a11y_back), tint = colors.text)
                    }
                }
                Text(
                    stringResource(Res.string.profile_my_title),
                    modifier = Modifier.weight(1f),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.text
                )
                Box(Modifier.width(32.dp).heightIn(min = 44.dp), contentAlignment = Alignment.Center) {
                    IconButton(onClick = onBack, modifier = Modifier.offset(x = 4.dp).requiredSize(44.dp)) {
                        Icon(DesignIcons.X, stringResource(Res.string.a11y_close), Modifier.size(22.dp), tint = colors.text)
                    }
                }
            }
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                state = details.list,
                contentPadding = PaddingValues(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "completion") { ProfileCompletion(state.completionPercentage) }
                item(key = "profile-fields") { ProfileFields(state, onIntent) }
                recordDetailsHeader(details)
                if (details.expanded) {
                    item(key = "extra-fields") {
                        RecordGroup {
                            RecordInput(stringResource(Res.string.label_email), state.email,
                                keyboard = KeyboardType.Email, showKeyboardOnRowTap = true,
                                onChange = { onIntent(ProfileEditIntent.UpdateEmail(it)) })
                            ProfileDivider()
                            RecordRow(stringResource(Res.string.label_birthday), onClick = { showDatePicker.value = true }) {
                                Text(localizedDigits(state.birthday), color = colors.text, fontSize = 15.sp)
                            }
                            ProfileDivider()
                            ProfileGender(state.gender) { onIntent(ProfileEditIntent.UpdateGender(it)) }
                            ProfileDivider()
                            RecordInput(stringResource(Res.string.label_monthly_income), state.income,
                                keyboard = KeyboardType.Number, allowNumberCalculator = true,
                                onChange = { onIntent(ProfileEditIntent.UpdateIncome(it)) })
                        }
                    }
                    item(key = "avatar") {
                        val avatar = remember(state.avatar) {
                            state.avatar?.let { runCatching { it.decodeToImageBitmap() }.getOrNull() }
                        }
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            PhotoDrop(
                                photoBitmap = avatar,
                                onImagePicked = { onIntent(ProfileEditIntent.UpdateAvatar(it)) },
                                onRemove = { onIntent(ProfileEditIntent.RemoveAvatar) },
                                modifier = Modifier.size(166.dp)
                            )
                        }
                    }
                }
            }
            Button(
                onClick = { onIntent(ProfileEditIntent.SaveProfile) },
                modifier = Modifier.fillMaxWidth().padding(bottom = saveBottomSpacing).heightIn(min = 54.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.action, contentColor = colors.onAction)
            ) {
                Text(stringResource(Res.string.action_save_profile), fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ProfileFields(state: ProfileEditState, onIntent: (ProfileEditIntent) -> Unit) {
    RecordGroup {
        RecordInput(stringResource(Res.string.label_first_name), state.firstName, showKeyboardOnRowTap = true,
            onChange = { onIntent(ProfileEditIntent.UpdateFirstName(it)) })
        RecordInput(stringResource(Res.string.label_last_name), state.lastName, showKeyboardOnRowTap = true,
            onChange = { onIntent(ProfileEditIntent.UpdateLastName(it)) })
        RecordInput(stringResource(Res.string.profile_display_name), state.nickname, showKeyboardOnRowTap = true,
            onChange = { onIntent(ProfileEditIntent.UpdateNickname(it)) })
        RecordInput(stringResource(Res.string.label_city), state.city, showKeyboardOnRowTap = true,
            onChange = { onIntent(ProfileEditIntent.UpdateCity(it)) })
        RecordInput(stringResource(Res.string.label_job_title), state.jobTitle, showKeyboardOnRowTap = true,
            onChange = { onIntent(ProfileEditIntent.UpdateJobTitle(it)) })
        RecordInput(stringResource(Res.string.label_financial_goal), state.financialGoal, showKeyboardOnRowTap = true,
            onChange = { onIntent(ProfileEditIntent.UpdateFinancialGoal(it)) })
        RecordInput(stringResource(Res.string.profile_contact_number), state.phone, keyboard = KeyboardType.Phone,
            onChange = { onIntent(ProfileEditIntent.UpdatePhone(it)) })
    }
}

@Composable
private fun ProfileDivider() {
    HorizontalDivider(color = LocalFintrackColors.current.divider)
}

@Composable
private fun ProfileCompletion(progress: Float) {
    val colors = LocalFintrackColors.current
    Column(
        Modifier.fillMaxWidth().background(colors.cardSurface, RoundedCornerShape(22.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(Res.string.profile_completion), Modifier.weight(1f),
                color = colors.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, lineHeight = 25.sp)
            Text(
                stringResource(Res.string.percentage_format, localizedDigits((progress * 100).toInt().toString())),
                color = colors.text, fontSize = 15.sp, fontWeight = FontWeight(750)
            )
        }
        WidgetProgress(progress, thickness = 9.dp)
        Text(stringResource(Res.string.profile_financial_optional), fontSize = 13.sp, lineHeight = 20.sp,
            fontWeight = FontWeight.Medium, color = colors.text2)
    }
}

@Composable
private fun ProfileGender(selected: String, onSelect: (String) -> Unit) {
    val colors = LocalFintrackColors.current
    Column(Modifier.padding(top = 8.dp)) {
        Text(stringResource(Res.string.label_gender), fontSize = 14.sp, color = colors.text2)
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val options = listOf(
                "male" to Res.string.label_gender_male,
                "female" to Res.string.label_gender_female,
                "other" to Res.string.label_gender_other,
            )
            for ((value, caption) in options) {
                val checked = selected == value
                Row(
                    Modifier.weight(1f).heightIn(min = 48.dp).selectable(checked, role = Role.RadioButton) { onSelect(value) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = checked, onClick = null)
                    Text(stringResource(caption), color = colors.text, fontSize = 14.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
