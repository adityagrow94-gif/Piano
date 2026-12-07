package com.example.piano.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.piano.model.PianoCatalog
import com.example.piano.model.PianoKey
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldDim
import com.example.ui.theme.EbonyBody
import com.example.ui.theme.EbonyPressedBody
import com.example.ui.theme.EbonyPressedTop
import com.example.ui.theme.EbonyTop
import com.example.ui.theme.IvoryBottom
import com.example.ui.theme.IvoryEdge
import com.example.ui.theme.IvoryPressedBottom
import com.example.ui.theme.IvoryPressedTop
import com.example.ui.theme.IvoryTop
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SansFontFamily
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioSapphire
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextMuted
import kotlin.math.floor

private val VelvetRedTop = Color(0xFF5A161D)
private val VelvetRedBottom = Color(0xFF932430)

/**
 * Interactive 88-key panoramic minimap allowing instant tap-jump or drag-scrub across A0..C8,
 * while displaying active notes in real time.
 */
@Composable
fun KeyboardMinimapStrip(
  scrollWhiteKeyOffset: Float,
  visibleWhiteKeys: Float,
  activeUserNotes: Set<Int>,
  activePlaybackNotes: Set<Int>,
  guideNotes: Set<Int>,
  onScrollOffsetChange: (Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val currentVisible by rememberUpdatedState(visibleWhiteKeys)
  val currentOffset by rememberUpdatedState(scrollWhiteKeyOffset)
  val textMeasurer = rememberTextMeasurer()

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .height(34.dp)
        .clip(RoundedCornerShape(8.dp))
        .background(StudioSurfaceElevated)
        .testTag("piano_minimap")
        .semantics { contentDescription = "88-key piano overview navigation bar" }
        .pointerInput(Unit) {
          detectTapGestures { offset ->
            val ratio = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
            val targetCenter = ratio * PianoCatalog.TOTAL_WHITE_KEYS
            onScrollOffsetChange(targetCenter - currentVisible / 2f)
          }
        }
        .pointerInput(Unit) {
          detectDragGestures { change, dragAmount ->
            change.consume()
            val deltaKeys = (dragAmount.x / size.width.toFloat()) * PianoCatalog.TOTAL_WHITE_KEYS
            onScrollOffsetChange(currentOffset + deltaKeys)
          }
        }
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      val whiteW = w / PianoCatalog.TOTAL_WHITE_KEYS.toFloat()

      // Draw all 52 miniature white keys
      for (key in PianoCatalog.whiteKeys) {
        val x = key.positionInWhiteKeys * whiteW
        val isUser = key.midiNote in activeUserNotes
        val isPlay = key.midiNote in activePlaybackNotes
        val isGuide = key.midiNote in guideNotes
        val fill =
          when {
            isUser -> ChampagneGold
            isPlay -> StudioEmerald
            isGuide -> StudioSapphire.copy(alpha = 0.7f)
            else -> Color(0xFFD6D3C9)
          }
        drawRect(
          color = fill,
          topLeft = Offset(x + 0.5f, 2f),
          size = Size((whiteW - 1f).coerceAtLeast(1f), h - 4f),
        )

        // Subtle octave marker for C notes
        if (key.noteName == "C" && whiteW >= 4f) {
          val measured =
            textMeasurer.measure(
              text = key.fullLabel,
              style =
                TextStyle(
                  fontFamily = MonoFontFamily,
                  fontSize = 7.sp,
                  fontWeight = FontWeight.Bold,
                  color = Color(0xFF1A1C24),
                ),
            )
          drawText(
            textLayoutResult = measured,
            topLeft = Offset(x + 1.5f, h - measured.size.height - 2f),
          )
        }
      }

      // Draw all 36 miniature black keys
      val blackW = whiteW * 0.60f
      val blackH = h * 0.58f
      for (key in PianoCatalog.blackKeys) {
        val x = key.positionInWhiteKeys * whiteW
        val isUser = key.midiNote in activeUserNotes
        val isPlay = key.midiNote in activePlaybackNotes
        val isGuide = key.midiNote in guideNotes
        val fill =
          when {
            isUser -> ChampagneGold
            isPlay -> StudioEmerald
            isGuide -> StudioSapphire
            else -> Color(0xFF161820)
          }
        drawRect(
          color = fill,
          topLeft = Offset(x, 2f),
          size = Size(blackW.coerceAtLeast(1.2f), blackH),
        )
      }

      // Viewport lens frame
      val viewX = (scrollWhiteKeyOffset / PianoCatalog.TOTAL_WHITE_KEYS) * w
      val viewW = (visibleWhiteKeys / PianoCatalog.TOTAL_WHITE_KEYS) * w

      // Dim regions outside active viewport
      if (viewX > 0f) {
        drawRect(color = StudioBackground.copy(alpha = 0.52f), topLeft = Offset.Zero, size = Size(viewX, h))
      }
      val rightEdge = viewX + viewW
      if (rightEdge < w) {
        drawRect(
          color = StudioBackground.copy(alpha = 0.52f),
          topLeft = Offset(rightEdge, 0f),
          size = Size(w - rightEdge, h),
        )
      }

      drawRoundRect(
        color = ChampagneGold,
        topLeft = Offset(viewX + 1f, 1.5f),
        size = Size((viewW - 2f).coerceAtLeast(8f), h - 3f),
        cornerRadius = CornerRadius(6f, 6f),
        style = Stroke(width = 3f),
      )
    }
  }
}

/**
 * Full 88-key polyphonic multi-touch piano keyboard rendered on hardware-accelerated Canvas.
 * Supports simultaneous multi-finger chords and smooth glissando slides without scroll interference.
 */
@Composable
fun MultiTouchPianoKeyboard(
  scrollWhiteKeyOffset: Float,
  visibleWhiteKeys: Float,
  activeUserNotes: Set<Int>,
  activePlaybackNotes: Set<Int>,
  guideNotes: Set<Int>,
  showLabels: Boolean,
  onKeyPressed: (Int) -> Unit,
  onKeyReleased: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val latestScroll by rememberUpdatedState(scrollWhiteKeyOffset)
  val latestVisible by rememberUpdatedState(visibleWhiteKeys)
  val latestOnPress by rememberUpdatedState(onKeyPressed)
  val latestOnRelease by rememberUpdatedState(onKeyReleased)

  val pointerToMidi = remember { mutableStateMapOf<Long, Int>() }
  val textMeasurer = rememberTextMeasurer()
  val density = LocalDensity.current

  BoxWithConstraints(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 10.dp, bottomEnd = 10.dp))
        .background(StudioBackground)
        .testTag("piano_keyboard_surface")
  ) {
    val widthPx = with(density) { maxWidth.toPx() }
    val heightPx = with(density) { maxHeight.toPx() }
    val whiteKeyWidthPx = (widthPx / visibleWhiteKeys).coerceAtLeast(16f)

    Canvas(
      modifier =
        Modifier.fillMaxSize().pointerInput(widthPx, heightPx) {
          awaitPointerEventScope {
            while (true) {
              val event = awaitPointerEvent()
              val wkWidth = (size.width.toFloat() / latestVisible).coerceAtLeast(16f)
              val keyTopPx = 14f // velvet felt top rail height
              val keyHeightPx = (size.height.toFloat() - keyTopPx).coerceAtLeast(40f)

              for (change in event.changes) {
                val pid = change.id.value
                if (!change.pressed) {
                  val oldMidi = pointerToMidi.remove(pid)
                  if (oldMidi != null && !pointerToMidi.values.contains(oldMidi)) {
                    latestOnRelease(oldMidi)
                  }
                } else {
                  val hitMidi =
                    hitTestPianoKey(
                      xPx = change.position.x,
                      yPx = change.position.y - keyTopPx,
                      scrollWhiteKeyOffset = latestScroll,
                      whiteKeyWidthPx = wkWidth,
                      keyboardHeightPx = keyHeightPx,
                    )
                  val previousMidi = pointerToMidi[pid]
                  if (hitMidi != null) {
                    if (previousMidi != hitMidi) {
                      if (previousMidi != null) {
                        pointerToMidi.remove(pid)
                        if (!pointerToMidi.values.contains(previousMidi)) {
                          latestOnRelease(previousMidi)
                        }
                      }
                      val alreadyHeld = pointerToMidi.values.contains(hitMidi)
                      pointerToMidi[pid] = hitMidi
                      if (!alreadyHeld) {
                        latestOnPress(hitMidi)
                      }
                    }
                  } else if (previousMidi != null) {
                    pointerToMidi.remove(pid)
                    if (!pointerToMidi.values.contains(previousMidi)) {
                      latestOnRelease(previousMidi)
                    }
                  }
                }
                change.consume()
              }
            }
          }
        }
    ) {
      val feltHeight = 14f
      val keyAreaTop = feltHeight
      val keyAreaHeight = size.height - keyAreaTop
      val blackKeyHeight = keyAreaHeight * 0.61f
      val blackKeyWidth = whiteKeyWidthPx * 0.60f

      // 1. Deep crimson velvet piano fallboard felt rail
      drawRect(
        brush = Brush.verticalGradient(listOf(VelvetRedTop, VelvetRedBottom)),
        topLeft = Offset.Zero,
        size = Size(size.width, feltHeight),
      )

      val minWhiteVisible = floor(scrollWhiteKeyOffset).toInt() - 1
      val maxWhiteVisible = floor(scrollWhiteKeyOffset + visibleWhiteKeys).toInt() + 1

      // 2. White keys
      for (key in PianoCatalog.whiteKeys) {
        if (key.whiteKeyIndex < minWhiteVisible || key.whiteKeyIndex > maxWhiteVisible) continue
        val leftX = (key.positionInWhiteKeys - scrollWhiteKeyOffset) * whiteKeyWidthPx
        val isUser = key.midiNote in activeUserNotes
        val isPlayback = key.midiNote in activePlaybackNotes
        val isGuide = key.midiNote in guideNotes
        val isPressed = isUser || isPlayback

        val pressShiftY = if (isPressed) 5f else 0f
        val keyW = (whiteKeyWidthPx - 2.5f).coerceAtLeast(4f)
        val keyH = keyAreaHeight - if (isPressed) 2f else 5f

        val keyBrush =
          when {
            isUser -> Brush.verticalGradient(listOf(IvoryPressedTop, IvoryPressedBottom))
            isPlayback -> Brush.verticalGradient(listOf(Color(0xFFD1FAE5), StudioEmerald))
            else -> Brush.verticalGradient(listOf(IvoryTop, IvoryBottom))
          }

        // Bottom 3D lip shadow
        drawRoundRect(
          color = if (isPressed) ChampagneGoldDim else IvoryEdge,
          topLeft = Offset(leftX + 1f, keyAreaTop + pressShiftY),
          size = Size(keyW, keyAreaHeight - 1f - pressShiftY),
          cornerRadius = CornerRadius(6f, 6f),
        )

        // Main ivory surface
        drawRoundRect(
          brush = keyBrush,
          topLeft = Offset(leftX + 1f, keyAreaTop + pressShiftY),
          size = Size(keyW, keyH - pressShiftY),
          cornerRadius = CornerRadius(6f, 6f),
        )

        // Beginner chord guide marker near bottom of white key
        if (isGuide && !isPressed) {
          drawCircle(
            color = StudioSapphire,
            radius = (whiteKeyWidthPx * 0.14f).coerceIn(5f, 10f),
            center = Offset(leftX + keyW / 2f, size.height - 46f),
          )
        }

        // Middle C indicator dot
        if (key.midiNote == PianoCatalog.MIDDLE_C_MIDI) {
          drawCircle(
            color = if (isPressed) Color(0xFF4A3512) else ChampagneGold,
            radius = 5f,
            center = Offset(leftX + keyW / 2f, size.height - 34f),
          )
        }

        // Key label (C4, D4, etc.)
        if (showLabels && whiteKeyWidthPx >= 24f) {
          val labelText =
            if (key.noteName == "C") key.fullLabel else key.noteName
          val labelColor =
            when {
              isPressed -> Color(0xFF1A160B)
              key.noteName == "C" -> Color(0xFF8C5B14)
              else -> TextMuted
            }
          val fontSizeSp = if (whiteKeyWidthPx > 64f) 11.sp else 9.sp
          val measured =
            textMeasurer.measure(
              text = labelText,
              style =
                TextStyle(
                  fontFamily = SansFontFamily,
                  fontSize = fontSizeSp,
                  fontWeight = if (key.noteName == "C") FontWeight.Bold else FontWeight.Medium,
                  color = labelColor,
                ),
            )
          drawText(
            textLayoutResult = measured,
            topLeft =
              Offset(
                x = leftX + (keyW - measured.size.width) / 2f,
                y = size.height - measured.size.height - 10f + pressShiftY * 0.5f,
              ),
          )
        }
      }

      // 3. Black keys (rendered above white keys with realistic 3D bevels)
      for (key in PianoCatalog.blackKeys) {
        if (key.whiteKeyIndex < minWhiteVisible - 1 || key.whiteKeyIndex > maxWhiteVisible + 1) continue
        val leftX = (key.positionInWhiteKeys - scrollWhiteKeyOffset) * whiteKeyWidthPx
        if (leftX + blackKeyWidth < -10f || leftX > size.width + 10f) continue

        val isUser = key.midiNote in activeUserNotes
        val isPlayback = key.midiNote in activePlaybackNotes
        val isGuide = key.midiNote in guideNotes
        val isPressed = isUser || isPlayback
        val pressShiftY = if (isPressed) 4f else 0f

        // Drop shadow on adjacent white keys
        drawRoundRect(
          color = Color.Black.copy(alpha = if (isPressed) 0.25f else 0.48f),
          topLeft = Offset(leftX + 3f, keyAreaTop + 3f),
          size = Size(blackKeyWidth + 2f, blackKeyHeight + 4f),
          cornerRadius = CornerRadius(6f, 6f),
        )

        val blackBrush =
          when {
            isUser -> Brush.verticalGradient(listOf(ChampagneGold, EbonyPressedTop, EbonyPressedBody))
            isPlayback -> Brush.verticalGradient(listOf(StudioEmerald, Color(0xFF0E4735)))
            else -> Brush.verticalGradient(listOf(EbonyTop, EbonyBody))
          }

        drawRoundRect(
          brush = blackBrush,
          topLeft = Offset(leftX, keyAreaTop + pressShiftY),
          size = Size(blackKeyWidth, blackKeyHeight - pressShiftY),
          cornerRadius = CornerRadius(6f, 6f),
        )

        // Subtle inner key face specular bevel
        if (!isPressed) {
          drawRoundRect(
            color = Color.White.copy(alpha = 0.08f),
            topLeft = Offset(leftX + 3f, keyAreaTop + 4f),
            size = Size((blackKeyWidth - 6f).coerceAtLeast(2f), (blackKeyHeight - 16f).coerceAtLeast(4f)),
            cornerRadius = CornerRadius(4f, 4f),
          )
        } else {
          drawRoundRect(
            color = if (isUser) ChampagneGold else StudioEmerald,
            topLeft = Offset(leftX + 1f, keyAreaTop + pressShiftY + 1f),
            size = Size(blackKeyWidth - 2f, blackKeyHeight - pressShiftY - 2f),
            cornerRadius = CornerRadius(6f, 6f),
            style = Stroke(width = 2.5f),
          )
        }

        if (isGuide && !isPressed) {
          drawCircle(
            color = StudioSapphire,
            radius = (blackKeyWidth * 0.20f).coerceIn(4f, 8f),
            center = Offset(leftX + blackKeyWidth / 2f, keyAreaTop + blackKeyHeight - 16f),
          )
        }

        if (showLabels && blackKeyWidth >= 24f) {
          val measured =
            textMeasurer.measure(
              text = key.noteName,
              style =
                TextStyle(
                  fontFamily = MonoFontFamily,
                  fontSize = 8.sp,
                  fontWeight = FontWeight.Medium,
                  color = if (isPressed) Color.White else Color(0xFFD0D4E4),
                ),
            )
          drawText(
            textLayoutResult = measured,
            topLeft =
              Offset(
                x = leftX + (blackKeyWidth - measured.size.width) / 2f,
                y = keyAreaTop + blackKeyHeight - measured.size.height - 8f,
              ),
          )
        }
      }
    }
  }
}

private fun hitTestPianoKey(
  xPx: Float,
  yPx: Float,
  scrollWhiteKeyOffset: Float,
  whiteKeyWidthPx: Float,
  keyboardHeightPx: Float,
): Int? {
  if (yPx < 0f || yPx > keyboardHeightPx) return null
  val posInWhiteKeys = scrollWhiteKeyOffset + (xPx / whiteKeyWidthPx)
  if (posInWhiteKeys < 0f || posInWhiteKeys > PianoCatalog.TOTAL_WHITE_KEYS.toFloat()) return null

  val blackKeyHeightPx = keyboardHeightPx * 0.61f
  if (yPx <= blackKeyHeightPx) {
    for (blackKey: PianoKey in PianoCatalog.blackKeys) {
      val left = blackKey.positionInWhiteKeys
      val right = left + 0.60f
      if (posInWhiteKeys in left..right) {
        return blackKey.midiNote
      }
    }
  }

  val whiteIdx = floor(posInWhiteKeys).toInt().coerceIn(0, PianoCatalog.TOTAL_WHITE_KEYS - 1)
  return PianoCatalog.whiteKeys[whiteIdx].midiNote
}
