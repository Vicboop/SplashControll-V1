package com.example.splashcontrollv001.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.splashcontrollv001.AppConfig
import com.example.splashcontrollv001.auth.AuthRepository
import com.example.splashcontrollv001.auth.parseSwimTimeMillis
import com.example.splashcontrollv001.ui.theme.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.filled.Search
import android.util.Base64
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

// ─── Shared Cached Bitmaps ───────────────────────────────────────────────────

val sharedNoiseImageBitmap: ImageBitmap by lazy {
    createNoiseBitmap(width = 260, height = 520).asImageBitmap()
}

private val base64ImageCache = object : LruCache<String, ImageBitmap>(64) {}

fun decodeBase64ImageBitmapCached(photoBase64: String): ImageBitmap? {
    if (photoBase64.isBlank()) return null
    synchronized(base64ImageCache) {
        base64ImageCache.get(photoBase64)?.let { return it }
    }
    val decoded = runCatching {
        val bytes = Base64.decode(photoBase64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    }.getOrNull() ?: runCatching {
        val bytes = Base64.decode(photoBase64, Base64.NO_WRAP)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    }.getOrNull()
    if (decoded != null) {
        synchronized(base64ImageCache) {
            base64ImageCache.put(photoBase64, decoded)
        }
    }
    return decoded
}

@Composable
fun rememberBase64ImageBitmap(photoBase64: String): ImageBitmap? =
    remember(photoBase64) { decodeBase64ImageBitmapCached(photoBase64) }

// ─── Background ─────────────────────────────────────────────────────────────

@Composable
fun AuthBackground(compactLogo: Boolean = false, content: @Composable BoxScope.() -> Unit) {
    val context = LocalContext.current
    val logoImageBitmap = remember {
        runCatching {
            context.assets.open("media/logo_splash.png").use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
        }.getOrNull()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFFD72638),
                        Color(0xFFFF7A2F),
                        Color(0xFFFFF9F4),
                        Color(0xFFFFFFFF),
                        Color(0xFFFFEFE4),
                        Color(0xFFFF7A2F),
                        Color(0xFFD72638)
                    )
                )
            )
    ) {
        Image(
            bitmap = sharedNoiseImageBitmap,
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            alpha = 0.34f,
            modifier = Modifier.matchParentSize()
        )
        Column(modifier = Modifier.fillMaxSize()) {
            logoImageBitmap?.let { bitmap ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 16.dp, bottom = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = "SplashControll",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.height(if (compactLogo) 68.dp else 110.dp)
                    )
                }
            }
            Box(modifier = Modifier.weight(1f)) {
                content()
            }
        }
    }
}

private fun createNoiseBitmap(width: Int, height: Int): Bitmap {
    val pixels = IntArray(width * height) {
        val value = 170 + Random.nextInt(86)
        val alpha = 18 + Random.nextInt(42)
        (alpha shl 24) or (value shl 16) or (value shl 8) or value
    }
    return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
}

// ─── Title ───────────────────────────────────────────────────────────────────

@Composable
fun AuthTitle(text: String, modifier: Modifier = Modifier) {
    val screenWidth = LocalConfiguration.current.screenWidthDp
    val titleSize = when {
        screenWidth < 340 -> 40.sp
        screenWidth < 390 -> 48.sp
        else -> 56.sp
    }
    Text(
        text = text.uppercase(),
        style = TextStyle(
            fontSize = titleSize,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.SansSerif,
            color = Color(0xFF111111),
            lineHeight = titleSize * 0.95f,
            letterSpacing = (-1.5f).sp
        ),
        modifier = modifier
    )
}

@Composable
fun AuthSubtitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = TextStyle(
            fontSize = 15.sp,
            fontWeight = FontWeight.Normal,
            fontFamily = FontFamily.Serif,
            color = Color(0xFF2C1A1D).copy(alpha = 0.85f),
            lineHeight = 22.sp,
            letterSpacing = 0.sp
        ),
        modifier = modifier
    )
}

// ─── Divider ─────────────────────────────────────────────────────────────────

@Composable
fun AuthDivider() {
    HorizontalDivider(color = Color.White.copy(alpha = 0.32f), thickness = 1.dp)
}

// ─── Text Field ──────────────────────────────────────────────────────────────

@Composable
fun AuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    required: Boolean = false,
    errorText: String? = null
) {
    val shape = RoundedCornerShape(6.dp)
    val effectiveIsError = isError || errorText != null
    TextField(
        value = value,
        onValueChange = onValueChange,
        label = {
            Text(
                text = buildAnnotatedString {
                    append(label.uppercase())
                    if (required) {
                        append(" ")
                        withStyle(SpanStyle(color = Color(0xFFD72638))) { append("*") }
                    }
                },
                letterSpacing = 1.sp,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.SansSerif
            )
        },
        supportingText = if (errorText != null) {
            {
                Text(
                    text = errorText,
                    color = Color(0xFFD72638),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.SansSerif
                )
            }
        } else null,
        trailingIcon = trailingIcon,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation,
        isError = effectiveIsError,
        enabled = enabled,
        singleLine = singleLine,
        shape = shape,
        modifier = modifier
            .fillMaxWidth()
            .clip(shape),
        textStyle = TextStyle(
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.SansSerif,
            color = Color(0xFF2C1A1D)
        ),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            disabledContainerColor = Color.White.copy(alpha = 0.8f),
            errorContainerColor = Color(0xFFFFF0F0),
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            errorIndicatorColor = Color.Transparent,
            focusedTextColor = Color(0xFF2C1A1D),
            unfocusedTextColor = Color(0xFF2C1A1D),
            disabledTextColor = Color(0xFF2C1A1D).copy(alpha = 0.5f),
            focusedLabelColor = Color(0xFF2C1A1D).copy(alpha = 0.8f),
            unfocusedLabelColor = Color(0xFF2C1A1D).copy(alpha = 0.6f),
            errorLabelColor = Color(0xFFD72638),
            errorTextColor = Color(0xFF2C1A1D),
            cursorColor = Color(0xFFD72638),
            errorCursorColor = Color(0xFFD72638)
        )
    )
}

// ─── Password Field ───────────────────────────────────────────────────────────

@Composable
fun AuthPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String = "Password",
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    isError: Boolean = false
) {
    var visible by remember { mutableStateOf(false) }
    AuthTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        isError = isError,
        modifier = modifier,
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    imageVector = if (visible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                    contentDescription = if (visible) "Hide" else "Show",
                    tint = Color(0xFF2C1A1D).copy(alpha = 0.6f)
                )
            }
        }
    )
}

// ─── Password Strength ────────────────────────────────────────────────────────

fun passwordStrength(password: String): Int {
    if (password.isEmpty()) return 0
    var score = 0
    if (password.length >= 8) score++
    if (password.any { it.isUpperCase() }) score++
    if (password.any { it.isDigit() }) score++
    if (password.any { !it.isLetterOrDigit() }) score++
    return score
}

@Composable
fun PasswordStrengthBar(password: String) {
    val strength = passwordStrength(password)
    if (password.isEmpty()) return
    val (label, color) = when (strength) {
        1 -> "Weak" to StrengthWeak
        2 -> "Fair" to StrengthFair
        3 -> "Good" to StrengthGood
        else -> "Strong" to StrengthStrong
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            repeat(4) { i ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(3.dp)
                        .background(
                            color = if (i < strength) color else DividerColor,
                            shape = RoundedCornerShape(2.dp)
                        )
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontFamily = FontFamily.Serif,
            color = color,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.5.sp
        )
    }
}

// ─── Primary Button ───────────────────────────────────────────────────────────

@Composable
fun AuthButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    enabled: Boolean = true
) {
    val active = enabled && !isLoading
    Button(
        onClick = onClick,
        enabled = active,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFFD72638),
            contentColor = Color.White,
            disabledContainerColor = Color(0xFFD72638).copy(alpha = 0.5f),
            disabledContentColor = Color.White.copy(alpha = 0.8f)
        ),
        shape = RoundedCornerShape(6.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = Color.White,
                strokeWidth = 2.dp
            )
        } else {
            Text(
                text = text.uppercase(),
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.SansSerif,
                letterSpacing = 1.sp,
                fontSize = 16.sp
            )
        }
    }
}

// ─── Text Link Button ─────────────────────────────────────────────────────────

@Composable
fun AuthLink(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    TextButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
        modifier = modifier.clip(RoundedCornerShape(6.dp)),
        colors = ButtonDefaults.textButtonColors(
            contentColor = Color(0xFF2C1A1D),
            containerColor = Color.Transparent
        )
    ) {
        Text(
            text = text.uppercase(),
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.SansSerif,
            letterSpacing = 1.sp,
            fontSize = 13.sp,
            textDecoration = TextDecoration.Underline,
            maxLines = 1,
            softWrap = false
        )
    }
}

// ─── Error / Success Messages ─────────────────────────────────────────────────

@Composable
fun ErrorMessage(text: String, onDismiss: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    if (text.isBlank()) return
    Row(
        modifier = modifier
            .padding(top = 8.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF4A050D).copy(alpha = 0.85f))
            .border(1.dp, Color(0xFFFFB4A2).copy(alpha = 0.3f), RoundedCornerShape(8.dp))
            .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            color = Color(0xFFFFB4A2),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = FontFamily.Serif,
            modifier = Modifier.weight(1f)
        )
        if (onDismiss != null) {
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier.size(24.dp).clip(CircleShape).clickable { onDismiss() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Dismiss", tint = Color(0xFFFFB4A2).copy(alpha = 0.7f), modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
fun SuccessMessage(text: String, onDismiss: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    if (text.isBlank()) return
    Row(
        modifier = modifier
            .padding(top = 8.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF4A050D).copy(alpha = 0.85f))
            .border(1.dp, Color(0xFFB4FFA2).copy(alpha = 0.3f), RoundedCornerShape(8.dp))
            .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            color = Color(0xFFB4FFA2),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = FontFamily.Serif,
            modifier = Modifier.weight(1f)
        )
        if (onDismiss != null) {
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier.size(24.dp).clip(CircleShape).clickable { onDismiss() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Dismiss", tint = Color(0xFFB4FFA2).copy(alpha = 0.7f), modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
fun SuccessOverlay(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1A0005).copy(alpha = 0.88f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 40.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFD72638)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(48.dp))
            }
            Spacer(Modifier.height(28.dp))
            Text(
                text = message,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Black,
                fontSize = 20.sp,
                color = Color.White,
                textAlign = TextAlign.Center,
                lineHeight = 26.sp
            )
        }
    }
}

// Demo Code Banner

@Composable
fun DemoCodeBanner(label: String, code: String, modifier: Modifier = Modifier) {
    if (!AppConfig.showDemoCodes) return
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(18.dp, RoundedCornerShape(22.dp), ambientColor = Color(0xFF7A0610).copy(alpha = 0.12f), spotColor = Color(0xFF7A0610).copy(alpha = 0.12f))
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF5B0710).copy(alpha = 0.62f))
            .border(1.dp, Color(0xFFFFD7C2).copy(alpha = 0.34f), RoundedCornerShape(22.dp))
            .padding(16.dp)
    ) {
        Text(
            text = label.uppercase(),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            color = Color.White.copy(alpha = 0.68f)
        )
        Text(
            text = code,
            fontSize = 22.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 4.sp,
            color = Color.White
        )
        Text(
            text = "This code would be sent by email. Disable it in production (.env).",
            fontSize = 10.sp,
            color = Color.White.copy(alpha = 0.68f)
        )
    }
}

// ─── Checkbox ────────────────────────────────────────────────────────────────

@Composable
fun AuthCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (checked) Color(0xFFD72638) else Color.White)
                .border(
                    width = if (checked) 0.dp else 1.dp,
                    color = if (checked) Color.Transparent else Color(0xFF2C1A1D).copy(alpha = 0.2f),
                    shape = RoundedCornerShape(6.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            fontSize = 13.sp,
            fontFamily = FontFamily.Serif,
            color = Color(0xFF2C1A1D).copy(alpha = 0.85f)
        )
    }
}

// ─── OTP Input ────────────────────────────────────────────────────────────────

@Composable
fun OtpInput(
    value: String,
    onValueChange: (String) -> Unit,
    length: Int = 6,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(60.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            repeat(length) { index ->
                val isFilled = index < value.length
                val isCurrent = index == value.length

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White)
                        .border(
                            width = if (isCurrent) 2.dp else 0.dp,
                            color = if (isCurrent) Color(0xFFD72638) else Color.Transparent,
                            shape = RoundedCornerShape(6.dp)
                        )
                ) {
                    if (isFilled) {
                        Text(
                            text = value[index].toString(),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.SansSerif,
                            color = Color(0xFF2C1A1D)
                        )
                    } else if (isCurrent) {
                        CursorBlink()
                    }
                }
            }
        }

        BasicTextField(
            value = value,
            onValueChange = { new ->
                if (new.length <= length && new.all { it.isDigit() }) onValueChange(new)
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            cursorBrush = SolidColor(Color.Transparent),
            modifier = Modifier
                .matchParentSize()
                .focusRequester(focusRequester)
                .alpha(0f),
            decorationBox = { it() }
        )
    }

    LaunchedEffect(Unit) {
        delay(200)
        runCatching { focusRequester.requestFocus() }
    }
}

@Composable
private fun CursorBlink() {
    val alpha by rememberInfiniteTransition(label = "cursor").animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "blink"
    )
    Box(
        modifier = Modifier
            .width(2.dp)
            .height(28.dp)
            .alpha(alpha)
            .background(Color(0xFFD72638))
    )
}

// ─── Athlete Picker Sheet ────────────────────────────────────────────────────

@Composable
fun AthletePickerSheet(
    title: String,
    athletes: List<AuthRepository.AthleteProfile>,
    initialSelected: Set<String>,
    onDismiss: () -> Unit,
    onConfirm: (Set<String>) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf(initialSelected) }
    val filtered = athletes.filter { search.isBlank() || it.name.contains(search, ignoreCase = true) }

    // A separate window keeps the picker above the dashboard navigation bar.
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .clickable(onClick = onDismiss)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.88f)
                    .align(Alignment.BottomCenter)
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(Color(0xFFFFF9F4))
                    .clickable(onClick = {}, indication = null, interactionSource = remember { MutableInteractionSource() })
                    .padding(horizontal = 20.dp)
            ) {
                // Handle bar
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xFF2C1A1D).copy(alpha = 0.16f))
                        .align(Alignment.CenterHorizontally)
                )
                Spacer(Modifier.height(16.dp))

                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("SELECT ATHLETES", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 10.sp, color = Color(0xFFD72638))
                        Text(title.uppercase(), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 18.sp, color = Color(0xFF2C1A1D))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (selected.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Color(0xFFD72638).copy(alpha = 0.12f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("${selected.size} selected", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 11.sp, color = Color(0xFFD72638))
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color(0xFF2C1A1D))
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Search bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF2C1A1D).copy(alpha = 0.07f))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = Color(0xFF2C1A1D).copy(alpha = 0.38f), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (search.isEmpty()) Text("Search by name…", fontSize = 14.sp, fontFamily = FontFamily.SansSerif, color = Color(0xFF2C1A1D).copy(alpha = 0.36f))
                        BasicTextField(
                            value = search,
                            onValueChange = { search = it },
                            singleLine = true,
                            textStyle = TextStyle(color = Color(0xFF2C1A1D), fontSize = 14.sp, fontFamily = FontFamily.SansSerif),
                            cursorBrush = SolidColor(Color(0xFFD72638)),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (search.isNotBlank()) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF2C1A1D).copy(alpha = 0.15f))
                                .clickable { search = "" },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear", tint = Color(0xFF2C1A1D), modifier = Modifier.size(11.dp))
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                // Quick actions
                if (athletes.isNotEmpty()) {
                    val allFilteredIds = filtered.map { it.id }.toSet()
                    val allSelected = allFilteredIds.isNotEmpty() && allFilteredIds.all { it in selected }
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (allSelected) Color(0xFFD72638) else Color(0xFF2C1A1D).copy(alpha = 0.07f))
                                .clickable { selected = if (allSelected) selected - allFilteredIds else selected + allFilteredIds }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(if (allSelected) "Deselect all" else "Select all", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 11.sp, color = if (allSelected) Color.White else Color(0xFF2C1A1D).copy(alpha = 0.62f))
                        }
                        if (selected.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Color(0xFF2C1A1D).copy(alpha = 0.07f))
                                    .clickable { selected = emptySet() }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("Clear all", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 11.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.62f))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                // Scrollable athlete list
                Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    when {
                        athletes.isEmpty() -> Box(modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                            Text("No athletes yet.", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 14.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.38f))
                        }
                        filtered.isEmpty() -> Box(modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                            Text("No matches for \"$search\"", fontFamily = FontFamily.SansSerif, fontSize = 13.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.38f))
                        }
                        else -> filtered.forEach { athlete ->
                            val isSelected = athlete.id in selected
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selected = if (isSelected) selected - athlete.id else selected + athlete.id }
                                    .padding(vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0xFFD72638).copy(alpha = 0.13f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val avatarBitmap = rememberBase64ImageBitmap(athlete.photoBase64)
                                    if (avatarBitmap != null) {
                                        Image(bitmap = avatarBitmap, contentDescription = athlete.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().clip(CircleShape))
                                    } else {
                                        Text(athlete.name.take(1).uppercase().ifBlank { "A" }, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, color = Color(0xFFD72638), fontSize = 15.sp)
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(athlete.name, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 14.sp, color = Color(0xFF2C1A1D))
                                    val meta = listOfNotNull(
                                        athlete.gender.takeIf { it.isNotBlank() },
                                        athlete.mainStyle.takeIf { it.isNotBlank() }
                                    ).joinToString(" · ")
                                    if (meta.isNotBlank()) Text(meta, fontFamily = FontFamily.Serif, fontSize = 11.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.52f))
                                }
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) Color(0xFFD72638) else Color.Transparent)
                                        .border(2.dp, if (isSelected) Color(0xFFD72638) else Color(0xFF2C1A1D).copy(alpha = 0.22f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                }
                            }
                            HorizontalDivider(color = Color(0xFF2C1A1D).copy(alpha = 0.06f))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                Spacer(Modifier.height(12.dp))

                AuthButton(
                    text = if (selected.isEmpty()) "Confirm — no athletes" else "Confirm — ${selected.size} athlete${if (selected.size != 1) "s" else ""}",
                    onClick = { onConfirm(selected) }
                )

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}


@Composable
fun TimeNotesFields(
    title: String,
    onTitleChange: (String) -> Unit,
    comment: String,
    onCommentChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AuthTextField(title, onTitleChange, "Título (opcional)")
        AuthTextField(comment, onCommentChange, "Comentário (opcional)", singleLine = false)
    }
}

@Composable
fun TimeNotesText(title: String, comment: String) {
    if (title.isNotBlank() || comment.isNotBlank()) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            if (title.isNotBlank()) Text(title, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF2C1A1D))
            if (comment.isNotBlank()) Text(comment, fontFamily = FontFamily.SansSerif, fontSize = 11.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.65f))
        }
    }
}

@Composable
fun TimeEntryEditor(
    label: String,
    initialTime: String,
    initialTitle: String,
    initialComment: String,
    onDismiss: () -> Unit,
    onSave: suspend (String, String, String) -> AuthRepository.AuthResult
) {
    var time by remember { mutableStateOf(initialTime) }
    var title by remember { mutableStateOf(initialTitle) }
    var comment by remember { mutableStateOf(initialComment) }
    val validTime = parseSwimTimeMillis(time) != null
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }
    Dialog(onDismissRequest = { if (!saving) onDismiss() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp).imePadding()
                .clip(RoundedCornerShape(18.dp)).background(Color(0xFFFFF9F4))
                .verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("EDITAR REGISTO", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 12.sp, color = Color(0xFFD72638))
            Text(label, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, color = Color(0xFF2C1A1D))
            AuthSwimTimeField(time, { time = it }, "Tempo (ex: 1:12.34)", errorText = if (time.isNotBlank() && !validTime) "Tempo inválido" else null)
            TimeNotesFields(title, { title = it }, comment, { comment = it })
            saveError?.let { Text(it, color = Color(0xFFD72638), fontSize = 12.sp) }
            AuthButton(if (saving) "A guardar…" else "Guardar", onClick = {
                saving = true
                saveError = null
                scope.launch {
                    try {
                        when (val result = onSave(time, title, comment)) {
                            is AuthRepository.AuthResult.Success -> onDismiss()
                            is AuthRepository.AuthResult.Error -> saveError = result.message
                        }
                    } finally {
                        saving = false
                    }
                }
            }, enabled = validTime && !saving)
            TextButton(onClick = onDismiss, enabled = !saving, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Cancelar") }
        }
    }
}


@Composable
fun TimeSheetOverlay(onDismiss: () -> Unit, content: @Composable BoxScope.() -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().imePadding()
                .clickable(onClick = onDismiss),
            content = content
        )
    }
}
