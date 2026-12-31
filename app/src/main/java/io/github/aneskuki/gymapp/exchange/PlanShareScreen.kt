package io.github.aneskuki.gymapp.exchange

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.Encoder
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.data.OwnExercise
import io.github.aneskuki.gymapp.domain.plan.Plan
import io.github.aneskuki.gymapp.plans.dayCount
import io.github.aneskuki.gymapp.ui.MainButton
import io.github.aneskuki.gymapp.ui.Motion
import io.github.aneskuki.gymapp.ui.Note
import io.github.aneskuki.gymapp.ui.PosterPage
import io.github.aneskuki.gymapp.ui.SmallText
import io.github.aneskuki.gymapp.ui.theme.AppTheme

/** Zeigt einen Plan als QR-Code zum Abscannen. Passt er nicht hinein, geht er nur als Datei. */
@Composable
fun PlanShareScreen(plan: Plan, own: List<OwnExercise>, onBack: () -> Unit) {
    val context = LocalContext.current
    val code = remember(plan, own) { PlanFormat.writeQr(plan, own) }
    PosterPage(
        title = plan.name,
        onBack = onBack,
        facts = listOf(plan.dayCount()),
        buttons = {
            MainButton(stringResource(R.string.plan_send_file)) {
                context.startActivity(ShareSheet(context).textFile("gym-plan.json", "application/json", PlanFormat.write(plan, own)))
            }
        },
    ) {
        if (code != null) QrCode(code)
        Note(stringResource(if (code != null) R.string.plan_share_note else R.string.plan_share_large))
        SmallText(stringResource(R.string.plan_share_privacy), Modifier.padding(top = 16.dp))
    }
}

/** Dunkle Kästchen, die nach unten zu glühen beginnen. Beim Öffnen läuft der Code von oben herein. */
@Composable
private fun QrCode(content: String) {
    val theme = AppTheme.current
    val modules = remember(content) {
        val matrix = Encoder.encode(content, ErrorCorrectionLevel.L).matrix
        val path = Path()
        for (y in 0 until matrix.height) for (x in 0 until matrix.width) {
            if (matrix[x, y].toInt() == 1) path.addRect(Rect(Offset(x.toFloat(), y.toFloat()), Size(1f, 1f)))
        }
        matrix.width to path
    }
    val shown = remember { Animatable(0f) }
    LaunchedEffect(Unit) { shown.animateTo(1f, tween(900, delayMillis = 200, easing = Motion.EaseOut)) }
    val description = stringResource(R.string.qr_code)
    Canvas(
        Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .background(theme.colors.background)
            .border(1.dp, theme.colors.line)
            .semantics {
                contentDescription = description
                role = Role.Image
            },
    ) {
        val (width, path) = modules
        // Ohne vier leere Kästchen ringsum finden Kameras den Code schlecht.
        val step = size.width / (width + 2 * QUIET)
        val glow = Brush.verticalGradient(0f to theme.colors.onBackground, .55f to theme.colors.onBackground, 1f to theme.colors.heat.first(), startY = 0f, endY = width.toFloat())
        clipRect(bottom = size.height * shown.value) {
            drawContext.transform.scale(step, step, Offset.Zero)
            drawContext.transform.translate(QUIET.toFloat(), QUIET.toFloat())
            drawPath(path, glow)
        }
    }
}

private const val QUIET = 4
