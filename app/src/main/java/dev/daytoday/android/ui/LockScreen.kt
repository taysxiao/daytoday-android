package dev.daytoday.android.ui

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import dev.daytoday.android.model.Weather

/** App lock only needs a secure device lock; biometrics are used when available. */
fun canUseAppLock(context: Context): Boolean {
    val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager ?: return false
    return keyguard.isDeviceSecure
}

private tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
}

@Composable
fun LockScreen(
    onUnlocked: () -> Unit,
    onAuthStarted: () -> Unit,
    onAuthEnded: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val palette = LocalDayPalette.current
    val strings = LocalDayStrings.current
    var authenticating by remember { mutableStateOf(false) }

    val keyguardLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        authenticating = false
        onAuthEnded()
        if (result.resultCode == Activity.RESULT_OK) onUnlocked()
    }

    fun launchDeviceCredential() {
        val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val intent = keyguard?.createConfirmDeviceCredentialIntent(strings.unlockPromptTitle, strings.lockedSubtitle)
        if (intent == null) {
            Toast.makeText(context, strings.lockUnavailable, Toast.LENGTH_LONG).show()
            return
        }
        authenticating = true
        onAuthStarted()
        keyguardLauncher.launch(intent)
    }

    fun startUnlock() {
        if (authenticating) return
        val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (keyguard == null || !keyguard.isDeviceSecure) {
            Toast.makeText(context, strings.lockUnavailable, Toast.LENGTH_LONG).show()
            return
        }

        val manager = BiometricManager.from(context)
        val biometricOnly = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK
        val biometricAvailable = manager.canAuthenticate(biometricOnly) == BiometricManager.BIOMETRIC_SUCCESS
        val allowed = if (Build.VERSION.SDK_INT >= 30) {
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        } else {
            biometricOnly
        }
        if (Build.VERSION.SDK_INT < 30 && !biometricAvailable) {
            launchDeviceCredential()
            return
        }
        if (Build.VERSION.SDK_INT >= 30 && manager.canAuthenticate(allowed) != BiometricManager.BIOMETRIC_SUCCESS) {
            launchDeviceCredential()
            return
        }

        val activity = context.findFragmentActivity()
        if (activity == null) {
            launchDeviceCredential()
            return
        }
        authenticating = true
        onAuthStarted()
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                authenticating = false
                onAuthEnded()
                onUnlocked()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                authenticating = false
                onAuthEnded()
            }
        }
        try {
            val prompt = BiometricPrompt(
                activity,
                ContextCompat.getMainExecutor(context),
                callback,
            )
            val builder = BiometricPrompt.PromptInfo.Builder()
                .setTitle(strings.unlockPromptTitle)
                .setSubtitle(strings.lockedSubtitle)
                .setAllowedAuthenticators(allowed)
            if (Build.VERSION.SDK_INT < 30) {
                builder.setNegativeButtonText(strings.cancel)
            }
            prompt.authenticate(builder.build())
        } catch (_: Throwable) {
            authenticating = false
            onAuthEnded()
            launchDeviceCredential()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        SkyBackground(
            leading = Weather.CLOUDY,
            trailing = Weather.CLOUDY,
            reach = 0.62f,
            hour = null,
            drift = true,
            modifier = Modifier.fillMaxSize(),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            LockGlyph(
                size = 58.dp,
                tint = palette.ink,
                holeColor = palette.background,
            )
            Spacer(Modifier.height(22.dp))
            Text(
                text = strings.lockedTitle,
                color = palette.ink,
                fontFamily = Jakarta,
                fontWeight = FontWeight.Bold,
                fontSize = 27.sp,
                lineHeight = 33.sp,
                letterSpacing = (-0.5).sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = strings.lockedSubtitle,
                color = palette.meta,
                fontFamily = Jakarta,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
                lineHeight = 22.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(30.dp))
            Button(
                onClick = { startUnlock() },
                enabled = !authenticating,
                modifier = Modifier
                    .width(190.dp)
                    .height(52.dp),
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.ink,
                    contentColor = palette.background,
                    disabledContainerColor = palette.quietFill,
                    disabledContentColor = palette.meta,
                ),
            ) {
                Text(
                    text = if (authenticating) strings.unlocking else strings.unlock,
                    fontFamily = Jakarta,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                )
            }
        }
    }
}

@Composable
private fun LockGlyph(
    size: androidx.compose.ui.unit.Dp,
    tint: Color,
    holeColor: Color,
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.075f
        // Shackle: top arch plus two short legs down to the body.
        drawArc(
            color = tint,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.28f, h * 0.08f),
            size = Size(w * 0.44f, h * 0.44f),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.28f, h * 0.30f),
            end = Offset(w * 0.28f, h * 0.52f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.72f, h * 0.30f),
            end = Offset(w * 0.72f, h * 0.52f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        // Rounded lock body.
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.17f, h * 0.46f),
            size = Size(w * 0.66f, h * 0.45f),
            cornerRadius = CornerRadius(w * 0.13f, w * 0.13f),
        )
        // Keyhole cut-out.
        drawCircle(color = holeColor, radius = w * 0.065f, center = Offset(w * 0.5f, h * 0.66f))
        drawRoundRect(
            color = holeColor,
            topLeft = Offset(w * 0.47f, h * 0.67f),
            size = Size(w * 0.06f, h * 0.12f),
            cornerRadius = CornerRadius(w * 0.03f, w * 0.03f),
        )
    }
}
