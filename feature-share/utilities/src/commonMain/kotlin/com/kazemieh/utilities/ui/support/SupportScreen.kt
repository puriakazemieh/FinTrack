package com.kazemieh.utilities.ui.support

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.designsystem.DesignIcons
import com.kazemieh.designsystem.LocalFintrackColors
import com.kazemieh.designsystem.LocalSpacing
import com.kazemieh.designsystem.component.FintrackButton
import com.kazemieh.designsystem.component.surface.CardTone
import com.kazemieh.designsystem.component.surface.FintrackScreen
import com.kazemieh.designsystem.component.surface.FintrackCard
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SupportScreen(
    viewModel: SupportViewModel = koinViewModel(),
    onFaqClick: () -> Unit,
    onBackClick: () -> Unit
) {
    val space = LocalSpacing.current
    val uriHandler = LocalUriHandler.current

    val colors = LocalFintrackColors.current
    val snackbar = remember { SnackbarHostState() }
    val unavailable = stringResource(Res.string.support_unavailable)
    LaunchedEffect(viewModel, unavailable) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is SupportEffect.OpenUri -> {
                    try {
                        uriHandler.openUri(effect.uri)
                    } catch (e: Exception) {
                        snackbar.showSnackbar(unavailable)
                    }
                }
            }
        }
    }

    FintrackScreen(
        title = stringResource(Res.string.title_support),
        onBack = onBackClick
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = space.pageInset, vertical = 12.dp)) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    Modifier.fillMaxWidth().background(colors.balanceSurface, RoundedCornerShape(22.dp)).padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(DesignIcons.Headphones, null, Modifier.align(Alignment.End).size(40.dp), tint = colors.highlight)
                    Text(stringResource(Res.string.support_heading), color = colors.onBalance,
                        fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text(stringResource(Res.string.support_hint), color = colors.onBalance, fontSize = 15.sp)
                }
                FintrackCard(padding = 6.dp) {
                    Column {
                        SupportItem(DesignIcons.MessageSquareText, stringResource(Res.string.support_chat)) {
                            viewModel.onIntent(SupportIntent.OpenTelegram)
                        }
                        SupportItem(Icons.Default.Call, stringResource(Res.string.support_phone)) {
                            viewModel.onIntent(SupportIntent.CallPhone)
                        }
                        SupportItem(Icons.Default.Email, stringResource(Res.string.support_email)) {
                            viewModel.onIntent(SupportIntent.SendEmail)
                        }
                    }
                }
                FintrackCard(tone = CardTone.Error, padding = 14.dp) {
                    Text(stringResource(Res.string.support_safety), Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.onErrorContainer, fontSize = 14.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            FintrackButton(stringResource(Res.string.title_faq), Modifier.fillMaxWidth().heightIn(min = 54.dp),
                onClick = onFaqClick)
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun SupportItem(icon: ImageVector, title: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 62.dp).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(Modifier.size(42.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(17.dp)),
            contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(21.dp), tint = MaterialTheme.colorScheme.primary)
        }
        Text(title, Modifier.weight(1f), color = LocalFintrackColors.current.text, fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold)
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(18.dp), tint = LocalFintrackColors.current.text2)
    }
}
