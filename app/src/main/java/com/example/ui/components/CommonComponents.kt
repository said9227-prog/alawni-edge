package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.repository.AppDiscoveryRepository
import com.example.domain.model.QuickNote
import java.util.Locale

@Composable
fun LazyAppIcon(
  packageName: String,
  label: String,
  appRepository: AppDiscoveryRepository,
  size: Dp = 44.dp,
  modifier: Modifier = Modifier,
) {
  val bitmap by
    produceState<Bitmap?>(
      initialValue = appRepository.getCachedIconImmediate(packageName),
      key1 = packageName,
    ) {
      if (value == null) {
        value = appRepository.loadIconLazy(packageName)
      }
    }

  val loadedBitmap = bitmap
  if (loadedBitmap != null) {
    Image(
      bitmap = loadedBitmap.asImageBitmap(),
      contentDescription = label,
      contentScale = ContentScale.Fit,
      modifier = modifier.size(size).clip(RoundedCornerShape(12.dp)),
    )
  } else {
    Box(
      contentAlignment = Alignment.Center,
      modifier =
        modifier
          .size(size)
          .clip(RoundedCornerShape(12.dp))
          .background(MaterialTheme.colorScheme.primaryContainer),
    ) {
      Text(
        text = label.take(1).uppercase(),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

@Composable
fun MiniCalculatorCard(
  isArabic: Boolean,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var display by remember { mutableStateOf("0") }
  var pendingOp by remember { mutableStateOf<Char?>(null) }
  var storedValue by remember { mutableStateOf<Double?>(null) }
  var resetOnNextDigit by remember { mutableStateOf(false) }

  fun formatResult(v: Double): String =
    if (v % 1.0 == 0.0 && v in -1e12..1e12) v.toLong().toString()
    else String.format(Locale.US, "%.4f", v).trimEnd('0').trimEnd('.')

  fun applyPending(currentVal: Double): Double {
    val prev = storedValue ?: return currentVal
    return when (pendingOp) {
      '+' -> prev + currentVal
      '-' -> prev - currentVal
      '×' -> prev * currentVal
      '÷' -> if (currentVal == 0.0) Double.NaN else prev / currentVal
      else -> currentVal
    }
  }

  fun onKey(key: String) {
    when (key) {
      "C" -> {
        display = "0"
        pendingOp = null
        storedValue = null
        resetOnNextDigit = false
      }
      "⌫" -> {
        display = if (display.length <= 1 || resetOnNextDigit) "0" else display.dropLast(1)
        resetOnNextDigit = false
      }
      "+", "-", "×", "÷" -> {
        val cur = display.toDoubleOrNull() ?: 0.0
        val res = if (pendingOp != null && !resetOnNextDigit) applyPending(cur) else cur
        storedValue = res
        pendingOp = key[0]
        display = if (res.isNaN()) "Error" else formatResult(res)
        resetOnNextDigit = true
      }
      "=" -> {
        val cur = display.toDoubleOrNull() ?: 0.0
        val res = applyPending(cur)
        display = if (res.isNaN()) "Error" else formatResult(res)
        pendingOp = null
        storedValue = null
        resetOnNextDigit = true
      }
      "." -> {
        if (resetOnNextDigit) {
          display = "0."
          resetOnNextDigit = false
        } else if (!display.contains('.')) {
          display += "."
        }
      }
      else -> {
        display =
          if (resetOnNextDigit || display == "0" || display == "Error") {
            resetOnNextDigit = false
            key
          } else if (display.length < 12) {
            display + key
          } else {
            display
          }
      }
    }
  }

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 4.dp,
    modifier = modifier.fillMaxWidth().padding(12.dp),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (isArabic) "الآلة الحاسبة" else "Calculator",
          style = MaterialTheme.typography.titleMedium,
        )
        FilledTonalButton(onClick = onClose, modifier = Modifier.testTag("calc_close_btn")) {
          Text(if (isArabic) "إغلاق" else "Close")
        }
      }
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = display,
          style = MaterialTheme.typography.headlineMedium,
          textAlign = TextAlign.End,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        )
      }
      val rows =
        listOf(
          listOf("C", "⌫", "÷", "×"),
          listOf("7", "8", "9", "-"),
          listOf("4", "5", "6", "+"),
          listOf("1", "2", "3", "="),
          listOf("0", "."),
        )
      rows.forEach { row ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          row.forEach { k ->
            val isOp = k in listOf("+", "-", "×", "÷", "=")
            Surface(
              shape = RoundedCornerShape(12.dp),
              color =
                if (isOp) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant,
              modifier =
                Modifier.weight(if (k == "0") 2f else 1f)
                  .height(48.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .clickable { onKey(k) },
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = k,
                  style = MaterialTheme.typography.titleMedium,
                  color =
                    if (isOp) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun QuickTimerCard(
  remainingSec: Int,
  isRunning: Boolean,
  isArabic: Boolean,
  onStart: (Int) -> Unit,
  onPause: () -> Unit,
  onReset: () -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val mins = remainingSec / 60
  val secs = remainingSec % 60
  val formatted = String.format(Locale.US, "%02d:%02d", mins, secs)

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 4.dp,
    modifier = modifier.fillMaxWidth().padding(12.dp),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (isArabic) "المؤقت السريع" else "Quick Timer",
          style = MaterialTheme.typography.titleMedium,
        )
        FilledTonalButton(onClick = onClose, modifier = Modifier.testTag("timer_close_btn")) {
          Text(if (isArabic) "إغلاق" else "Close")
        }
      }

      Text(
        text = formatted,
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.testTag("timer_display"),
      )

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(60 to "1m", 180 to "3m", 300 to "5m", 600 to "10m").forEach { (sec, label) ->
          FilledTonalButton(onClick = { onStart(sec) }) { Text(label) }
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(
          onClick = { if (isRunning) onPause() else onStart(if (remainingSec > 0) remainingSec else 60) },
          modifier = Modifier.testTag("timer_toggle_btn"),
        ) {
          Icon(
            imageVector = if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
            contentDescription = null,
          )
          Spacer(Modifier.size(6.dp))
          Text(
            if (isRunning) (if (isArabic) "إيقاف" else "Pause")
            else (if (isArabic) "تشغيل" else "Start")
          )
        }
        FilledTonalButton(onClick = onReset, modifier = Modifier.testTag("timer_reset_btn")) {
          Icon(imageVector = Icons.Default.Refresh, contentDescription = null)
          Spacer(Modifier.size(6.dp))
          Text(if (isArabic) "تصفير" else "Reset")
        }
      }
    }
  }
}

@Composable
fun QuickNotesCard(
  notes: List<QuickNote>,
  isArabic: Boolean,
  onSaveNote: (String, String) -> Unit,
  onDeleteNote: (Long) -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var noteText by remember { mutableStateOf("") }

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 4.dp,
    modifier = modifier.fillMaxWidth().padding(12.dp),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (isArabic) "ملاحظات سريعة" else "Quick Notes",
          style = MaterialTheme.typography.titleMedium,
        )
        FilledTonalButton(onClick = onClose, modifier = Modifier.testTag("notes_close_btn")) {
          Text(if (isArabic) "إغلاق" else "Close")
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedTextField(
          value = noteText,
          onValueChange = { noteText = it },
          placeholder = { Text(if (isArabic) "اكتب ملاحظة…" else "Write a quick note…") },
          singleLine = true,
          modifier = Modifier.weight(1f).testTag("note_input"),
        )
        IconButton(
          onClick = {
            if (noteText.isNotBlank()) {
              onSaveNote(noteText.take(24), noteText)
              noteText = ""
            }
          },
          modifier =
            Modifier.clip(CircleShape)
              .background(MaterialTheme.colorScheme.primary)
              .testTag("note_save_btn"),
        ) {
          Icon(
            imageVector = Icons.Default.Add,
            contentDescription = if (isArabic) "حفظ" else "Save",
            tint = MaterialTheme.colorScheme.onPrimary,
          )
        }
      }

      LazyColumn(
        modifier = Modifier.fillMaxWidth().height(180.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        items(notes, key = { it.id }) { note ->
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = note.content,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              IconButton(onClick = { onDeleteNote(note.id) }) {
                Icon(
                  imageVector = Icons.Default.Delete,
                  contentDescription = if (isArabic) "حذف" else "Delete",
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}
