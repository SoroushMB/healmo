package com.healmo.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.healmo.app.R
import com.healmo.app.data.HealmoConstants
import com.healmo.app.rust.HealmoRustBridge
import com.healmo.app.ui.AuthGateState
import com.healmo.app.ui.HealmoUiState
import com.healmo.app.ui.HealmoViewModel
import com.healmo.app.ui.components.EmailPreviewDialog
import com.healmo.app.ui.components.HealmoLogoHeader
import com.healmo.app.ui.components.ThemeTogglePill
import com.healmo.app.ui.components.sportIconVector
import com.healmo.app.ui.theme.HealmoTheme
import com.healmo.app.ui.theme.PeydaFontFamily

@Composable
fun AuthAndSurveyScreen(
    state: HealmoUiState,
    viewModel: HealmoViewModel,
    forceSurveyOnly: Boolean = false,
) {
    val colors = HealmoTheme.colors
    val isSurveyMode = forceSurveyOnly || state.authGate == AuthGateState.NEEDS_SURVEY
    val focusRequesters = remember { List(4) { FocusRequester() } }

    LaunchedEffect(state.isOtpStep) {
        if (state.isOtpStep && !isSurveyMode) {
            try {
                focusRequesters[0].requestFocus()
            } catch (_: Exception) {
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .imePadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top bar with Full-Logo + Theme Toggle + optional back if resurvey
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                HealmoLogoHeader(compact = false)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (forceSurveyOnly) {
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { viewModel.closeResurvey() },
                            shape = CircleShape,
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.border),
                        ) {
                            Text(
                                text = "بازگشت",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                    }
                    ThemeTogglePill(
                        isDark = state.isDarkMode,
                        onToggle = { viewModel.toggleDarkMode() },
                    )
                }
            }

            // Compact Hero Strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(124.dp)
                    .clip(RoundedCornerShape(24.dp)),
            ) {
                Image(
                    painter = painterResource(R.drawable.hero_court),
                    contentDescription = "زمین ورزشی هیلمو",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0x33090B2A),
                                    Color(0xDD090B2A),
                                ),
                            ),
                        ),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Surface(shape = CircleShape, color = colors.lime) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = colors.onLime,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = "باشگاه و رزرو زمین",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.onLime,
                            )
                        }
                    }
                    Text(
                        text = "هم‌تیمی پیدا کن، بازی کن، رتبه بگیر",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                    )
                }
            }

            // Main Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border),
                shadowElevation = if (colors.isDark) 0.dp else 4.dp,
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (!isSurveyMode) {
                        if (!state.isOtpStep) {
                            EmailEntryStep(state = state, viewModel = viewModel)
                        } else {
                            OtpVerificationStep(
                                state = state,
                                viewModel = viewModel,
                                focusRequesters = focusRequesters,
                            )
                        }
                    } else {
                        OnboardingSurveyStep(state = state, viewModel = viewModel)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (state.emailPreviewOpen && !state.emailPreviewHtml.isNullOrBlank()) {
        EmailPreviewDialog(
            email = state.authEmail,
            html = state.emailPreviewHtml,
            devOtp = state.devOtp,
            onQuickFill = { viewModel.quickFillDevOtp() },
            onDismiss = { viewModel.setEmailPreviewOpen(false) },
        )
    }
}

@Composable
private fun EmailEntryStep(
    state: HealmoUiState,
    viewModel: HealmoViewModel,
) {
    val colors = HealmoTheme.colors
    Surface(
        shape = CircleShape,
        color = colors.limeSoftBg,
        border = BorderStroke(1.dp, colors.limeSoftBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(Icons.Rounded.Key, null, tint = colors.limeAccentText, modifier = Modifier.size(14.dp))
            Text(
                text = "ورود و عضویت سریع با کد تایید",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = colors.limeAccentText,
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "به هیلمو خوش آمدید",
            style = MaterialTheme.typography.headlineMedium,
            color = colors.textPrimary,
        )
        Text(
            text = "نشانی ایمیل خود را وارد کنید. کد تایید ۴ رقمی برای ورود یا ساخت حساب جدید ارسال می‌شود.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
        )
    }

    if (!state.authError.isNullOrBlank()) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.dangerBg,
            border = BorderStroke(1.dp, colors.dangerBorder),
        ) {
            Text(
                text = state.authError,
                style = MaterialTheme.typography.bodySmall,
                color = colors.dangerText,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "نشانی ایمیل",
            style = MaterialTheme.typography.labelLarge,
            color = colors.textPrimary,
        )
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            OutlinedTextField(
                value = state.authEmail,
                onValueChange = { viewModel.onAuthEmailChanged(it) },
                placeholder = { Text("you@example.com") },
                leadingIcon = {
                    Icon(Icons.Rounded.MailOutline, contentDescription = null, tint = colors.textMuted)
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { viewModel.requestOtp() }),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.cobalt,
                    unfocusedBorderColor = colors.border,
                    focusedContainerColor = colors.surfaceInput,
                    unfocusedContainerColor = colors.surfaceInput,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary,
                ),
            )
        }
    }

    Button(
        onClick = { viewModel.requestOtp() },
        enabled = !state.requestingOtp,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.lime,
            contentColor = colors.onLime,
        ),
    ) {
        if (state.requestingOtp) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = colors.onLime,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("در حال ارسال کد تایید...", style = MaterialTheme.typography.labelLarge)
        } else {
            Text("دریافت کد تایید", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.width(6.dp))
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, modifier = Modifier.size(18.dp))
        }
    }

    HorizontalDivider(color = colors.border)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(Icons.Rounded.Shield, null, tint = colors.limeAccentText, modifier = Modifier.size(15.dp))
            Text(
                text = "ورود امن بدون نیاز به رمز عبور",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
            )
        }
        Text(
            text = "تایید فوری ایمیل",
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
        )
    }
}

@Composable
private fun OtpVerificationStep(
    state: HealmoUiState,
    viewModel: HealmoViewModel,
    focusRequesters: List<FocusRequester>,
) {
    val colors = HealmoTheme.colors

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "کد تایید ۴ رقمی را وارد کنید",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textPrimary,
            )
            Text(
                text = "کد یک‌بارمصرف به ${state.authEmail} ارسال شد.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Surface(
            modifier = Modifier
                .padding(start = 8.dp)
                .clip(CircleShape)
                .clickable { viewModel.backToEmailStep() },
            shape = CircleShape,
            color = colors.surfaceInput,
            border = BorderStroke(1.dp, colors.border),
        ) {
            Text(
                text = "ویرایش ایمیل",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            )
        }
    }

    if (!state.authError.isNullOrBlank()) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.dangerBg,
            border = BorderStroke(1.dp, colors.dangerBorder),
        ) {
            Text(
                text = state.authError,
                style = MaterialTheme.typography.bodySmall,
                color = colors.dangerText,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
            )
        }
    }

    // 4 Inline Single-Digit OTP Boxes in explicit LTR row
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (index in 0 until 4) {
                    val digit = state.otpDigits[index]
                    val filled = digit.isNotEmpty()
                    Surface(
                        modifier = Modifier.size(width = 58.dp, height = 66.dp),
                        shape = RoundedCornerShape(18.dp),
                        color = if (filled) colors.limeSoftBg else colors.surfaceInput,
                        border = BorderStroke(
                            2.dp,
                            if (filled) colors.limeAccentText else colors.border,
                        ),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            BasicTextField(
                                value = if (digit.isNotEmpty()) HealmoRustBridge.toPersian(digit) else "",
                                onValueChange = { raw ->
                                    val nextIdx = viewModel.onOtpDigitInput(index, raw)
                                    if (nextIdx != null) {
                                        try {
                                            focusRequesters[nextIdx].requestFocus()
                                        } catch (_: Exception) {
                                        }
                                    }
                                },
                                enabled = !state.verifyingOtp,
                                singleLine = true,
                                cursorBrush = SolidColor(colors.cobalt),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = if (index == 3) ImeAction.Done else ImeAction.Next,
                                ),
                                textStyle = TextStyle(
                                    fontFamily = PeydaFontFamily,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 24.sp,
                                    color = if (filled && colors.isDark) colors.lime else colors.textPrimary,
                                    textAlign = TextAlign.Center,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequesters[index])
                                    .onPreviewKeyEvent { keyEvent ->
                                        if (keyEvent.type == KeyEventType.KeyDown && keyEvent.key == Key.Backspace) {
                                            val prevIdx = viewModel.onOtpBackspace(index)
                                            if (prevIdx != null) {
                                                try {
                                                    focusRequesters[prevIdx].requestFocus()
                                                } catch (_: Exception) {
                                                }
                                            }
                                            true
                                        } else {
                                            false
                                        }
                                    },
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = "با وارد کردن رقم چهارم، تایید به صورت خودکار انجام می‌شود.",
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
            textAlign = TextAlign.Center,
        )
    }

    // Countdown & Resend Row
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceInput,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.Schedule, null, tint = colors.limeAccentText, modifier = Modifier.size(16.dp))
                val secs = state.otpCountdownSeconds
                val minsPart = (secs / 60).toString().padStart(2, '0')
                val secsPart = (secs % 60).toString().padStart(2, '0')
                Text(
                    text = if (secs > 0) {
                        "امکان ارسال مجدد تا ${HealmoRustBridge.toPersian("$minsPart:$secsPart")}"
                    } else {
                        "کد را دریافت نکردید؟"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                )
            }

            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(enabled = state.otpCountdownSeconds == 0 && !state.requestingOtp) {
                        viewModel.requestOtp()
                    }
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    Icons.Rounded.Refresh,
                    null,
                    tint = if (state.otpCountdownSeconds == 0) colors.limeAccentText else colors.textMuted,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = "ارسال مجدد",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (state.otpCountdownSeconds == 0) colors.limeAccentText else colors.textMuted,
                )
            }
        }
    }

    // Email Template Preview & Quick-Fill Card
    if (!state.emailPreviewHtml.isNullOrBlank() || !state.devOtp.isNullOrBlank()) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.limeSoftBg,
            border = BorderStroke(1.dp, colors.limeSoftBorder),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "پیش‌نمایش ایمیل ارسالی (محیط توسعه)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.limeAccentText,
                        )
                        if (!state.devOtp.isNullOrBlank()) {
                            Text(
                                text = "کد تایید تولیدشده: ${HealmoRustBridge.toPersian(state.devOtp)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                            )
                        }
                    }

                    if (!state.devOtp.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { viewModel.quickFillDevOtp() },
                            shape = CircleShape,
                            color = colors.lime,
                        ) {
                            Text(
                                text = "درج خودکار کد",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.onLime,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                if (!state.emailPreviewHtml.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = { viewModel.setEmailPreviewOpen(true) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.limeSoftBorder),
                    ) {
                        Icon(Icons.Rounded.Visibility, null, tint = colors.limeAccentText, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "مشاهده قالب ایمیل",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.limeAccentText,
                        )
                    }
                }
            }
        }
    }

    Button(
        onClick = { viewModel.verifyOtp() },
        enabled = !state.verifyingOtp && state.otpDigits.joinToString("").length == 4,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.lime,
            contentColor = colors.onLime,
        ),
    ) {
        if (state.verifyingOtp) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.onLime)
            Spacer(modifier = Modifier.width(8.dp))
            Text("در حال بررسی کد...", style = MaterialTheme.typography.labelLarge)
        } else {
            Text("تایید و ادامه", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun OnboardingSurveyStep(
    state: HealmoUiState,
    viewModel: HealmoViewModel,
) {
    val colors = HealmoTheme.colors
    val progress = when (state.surveyStep) {
        1 -> 0.25f
        2 -> 0.50f
        3 -> 0.75f
        else -> 1f
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Surface(
                shape = CircleShape,
                color = colors.limeSoftBg,
                border = BorderStroke(1.dp, colors.limeSoftBorder),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = colors.limeAccentText, modifier = Modifier.size(14.dp))
                    Text(
                        text = "شخصی‌سازی تجربه هیلمو",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.limeAccentText,
                    )
                }
            }

            Text(
                text = "گام ${HealmoRustBridge.toPersian(state.surveyStep)} از ${HealmoRustBridge.toPersian(4)}",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
            )
        }

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape),
            color = if (colors.isDark) colors.lime else colors.cobalt,
            trackColor = colors.surfaceSubtle,
        )
    }

    if (!state.surveyError.isNullOrBlank()) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.dangerBg,
            border = BorderStroke(1.dp, colors.dangerBorder),
        ) {
            Text(
                text = state.surveyError,
                style = MaterialTheme.typography.bodySmall,
                color = colors.dangerText,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
            )
        }
    }

    when (state.surveyStep) {
        1 -> {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("نقش، نام و محدوده ورزشی شما", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                Text(
                    text = "به‌عنوان ورزشکار یا پزشک ورزشی وارد شوید تا امکانات متناسب با شما فعال شود.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }

            // Role Selector: ورزشکار vs پزشک ورزشی
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("athlete" to "ورزشکار", "doctor" to "پزشک ورزشی").forEach { (roleId, roleLabel) ->
                    val active = state.surveyRole == roleId
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { viewModel.updateSurveyRole(roleId) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) colors.limeSoftBg else colors.surfaceInput,
                        border = BorderStroke(1.5.dp, if (active) colors.limeAccentText else colors.border),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = if (roleId == "doctor") Icons.Rounded.MedicalServices else Icons.Rounded.Person,
                                contentDescription = null,
                                tint = if (active) colors.limeAccentText else colors.textMuted,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = roleLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) colors.limeAccentText else colors.textSecondary,
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = state.surveyFullName,
                onValueChange = { viewModel.updateSurveyFullName(it) },
                label = { Text(if (state.surveyRole == "doctor") "نام و نام خانوادگی پزشک" else "نام و نام خانوادگی") },
                placeholder = { Text(if (state.surveyRole == "doctor") "مثلاً: دکتر سارا مهرآیین" else "مثلاً: آرمان کاظمی") },
                leadingIcon = { Icon(Icons.Rounded.Person, null, tint = colors.limeAccentText) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
            )

            if (state.surveyRole == "doctor") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surfaceInput,
                    border = BorderStroke(1.dp, colors.limeSoftBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.LocalHospital, null, tint = colors.limeAccentText, modifier = Modifier.size(16.dp))
                            Text(
                                text = "مشخصات نظام پزشکی و مطب",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.limeAccentText,
                            )
                        }
                        OutlinedTextField(
                            value = state.surveyDoctorCode,
                            onValueChange = { viewModel.updateSurveyDoctorCode(it) },
                            label = { Text("کد نظام پزشکی") },
                            placeholder = { Text("مثلاً: IRMC-۱۸۴۲۰") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                        )
                        OutlinedTextField(
                            value = state.surveyDoctorSpecialty,
                            onValueChange = { viewModel.updateSurveyDoctorSpecialty(it) },
                            label = { Text("تخصص پزشکی") },
                            placeholder = { Text("متخصص طب ورزشی و ارتوپدی") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                        )
                        OutlinedTextField(
                            value = state.surveyDoctorClinic,
                            onValueChange = { viewModel.updateSurveyDoctorClinic(it) },
                            label = { Text("نام کلینیک یا مطب") },
                            placeholder = { Text("کلینیک تخصصی ورزش سعادت‌آباد") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.LocationOn, null, tint = colors.limeAccentText, modifier = Modifier.size(16.dp))
                Text("انتخاب شهر و محله", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HealmoConstants.CITY_OPTIONS.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        pair.forEach { cityOpt ->
                            val active = state.surveyCity == cityOpt
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { viewModel.updateSurveyCity(cityOpt) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (active) colors.limeSoftBg else colors.surfaceInput,
                                border = BorderStroke(1.dp, if (active) colors.limeAccentText else colors.border),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = cityOpt,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) colors.limeAccentText else colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (active) {
                                        Icon(Icons.Rounded.Check, null, tint = colors.limeAccentText, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        2 -> {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("ورزش‌ها و فعالیت‌های مورد علاقه", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                Text(
                    text = "یک یا چند رشته را انتخاب کنید تا پیشنهادهای متناسب برایتان بسازیم.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HealmoConstants.SURVEY_SPORT_OPTIONS.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        pair.forEach { sport ->
                            val selected = state.surveySports.contains(sport)
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { viewModel.toggleSurveySport(sport) },
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) colors.limeSoftBg else colors.surfaceInput,
                                border = BorderStroke(1.dp, if (selected) colors.limeAccentText else colors.border),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(
                                            imageVector = sportIconVector(sport),
                                            contentDescription = null,
                                            tint = if (selected) colors.limeAccentText else colors.cobalt,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = sport,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) colors.limeAccentText else colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(if (selected) colors.lime else colors.surface),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (selected) {
                                            Icon(Icons.Rounded.Check, null, tint = colors.onLime, modifier = Modifier.size(13.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        3 -> {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("هدف و سبک بازی شما", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                Text(
                    text = "برنامه و پیشنهادهای تمرینی را دقیقاً با هدف ورزشی شما هماهنگ می‌کنیم.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HealmoConstants.SURVEY_GOAL_OPTIONS.forEach { opt ->
                    val active = state.surveyGoal == opt.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { viewModel.updateSurveyGoal(opt.id) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (active) colors.limeSoftBg else colors.surfaceInput,
                        border = BorderStroke(1.dp, if (active) colors.limeAccentText else colors.border),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = opt.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) colors.limeAccentText else colors.textPrimary,
                                )
                                Text(
                                    text = opt.hint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted,
                                )
                            }
                            if (active) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(colors.lime),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.Check, null, tint = colors.onLime, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
            }

            Text("زمان ترجیحی", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                HealmoConstants.SURVEY_TIME_OPTIONS.forEach { t ->
                    val active = state.surveyTime == t
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { viewModel.updateSurveyTime(t) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) colors.lime else colors.surfaceInput,
                        border = BorderStroke(1.dp, if (active) colors.lime else colors.border),
                    ) {
                        Text(
                            text = t,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) colors.onLime else colors.textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                        )
                    }
                }
            }

            Text("سطح مهارت", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HealmoConstants.SURVEY_LEVEL_OPTIONS.forEach { lvl ->
                    val active = state.surveyLevel == lvl
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { viewModel.updateSurveyLevel(lvl) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) colors.lime else colors.surfaceInput,
                        border = BorderStroke(1.dp, if (active) colors.lime else colors.border),
                    ) {
                        Text(
                            text = lvl,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) colors.onLime else colors.textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 10.dp),
                        )
                    }
                }
            }
        }

        else -> {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("مشخصات زیست‌سنجی (اختیاری)", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                Text(
                    text = "برای محاسبه دقیق ناحیه‌های ضربان قلب، کالری و شاخص آمادگی بدنی با موتور بومی Rust.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("مرد", "زن").forEach { g ->
                    val active = state.surveyGender == g
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { viewModel.updateSurveyGender(g) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) colors.cobalt else colors.surfaceInput,
                        border = BorderStroke(1.dp, if (active) colors.cobalt else colors.border),
                    ) {
                        Text(
                            text = g,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) Color.White else colors.textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 10.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = state.surveyAge,
                    onValueChange = { viewModel.updateSurveyAge(it) },
                    label = { Text("سن (سال)") },
                    placeholder = { Text("۲۷") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                )
                OutlinedTextField(
                    value = state.surveyRestingHr,
                    onValueChange = { viewModel.updateSurveyRestingHr(it) },
                    label = { Text("ضربان استراحت") },
                    placeholder = { Text("۵۸") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = state.surveyHeightCm,
                    onValueChange = { viewModel.updateSurveyHeightCm(it) },
                    label = { Text("قد (سانتی‌متر)") },
                    placeholder = { Text("۱۷۸") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                )
                OutlinedTextField(
                    value = state.surveyWeightKg,
                    onValueChange = { viewModel.updateSurveyWeightKg(it) },
                    label = { Text("وزن (کیلوگرم)") },
                    placeholder = { Text("۷۵") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                )
            }

            OutlinedTextField(
                value = state.surveyInjuries,
                onValueChange = { viewModel.updateSurveyInjuries(it) },
                label = { Text("آسیب‌دیدگی یا محدودیت (اختیاری)") },
                placeholder = { Text("مثلاً: بدون محدودیت") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (state.surveyStep > 1) {
            OutlinedButton(
                onClick = { viewModel.prevSurveyStep() },
                modifier = Modifier.height(48.dp),
                shape = CircleShape,
                border = BorderStroke(1.dp, colors.border),
            ) {
                Text("مرحله قبل", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            }
        }

        Button(
            onClick = {
                if (state.surveyStep < 4) viewModel.nextSurveyStep() else viewModel.submitSurvey()
            },
            enabled = !state.submittingSurvey,
            modifier = Modifier
                .weight(1f)
                .height(48.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.lime,
                contentColor = colors.onLime,
            ),
        ) {
            if (state.submittingSurvey) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.onLime)
                Spacer(modifier = Modifier.width(8.dp))
                Text("در حال آماده‌سازی...", style = MaterialTheme.typography.labelLarge)
            } else if (state.surveyStep < 4) {
                Text("ادامه", style = MaterialTheme.typography.labelLarge)
            } else {
                Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("ذخیره و ورود به هیلمو", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
