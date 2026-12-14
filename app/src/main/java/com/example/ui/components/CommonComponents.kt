package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.FertilizerStockEntity
import com.example.data.local.FertilizerType
import com.example.data.local.UserRole
import com.example.ui.theme.*
import com.example.util.Formatters
import com.example.util.SignatureCodec

@Composable
fun DemoQuickLoginBar(
  activeRole: UserRole?,
  onQuickLogin: (UserRole) -> Unit,
  onLogoutToLanding: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = SoftMint,
    border = BorderStroke(1.dp, MintBorder),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.SwapHoriz,
          contentDescription = "ডেমো রোল পরিবর্তন",
          tint = EmeraldPrimary,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = "ডেমো কুইক-লগইন (সব রোল টেস্ট):",
          style = MaterialTheme.typography.labelMedium,
          color = EmeraldDark,
          fontWeight = FontWeight.Bold,
        )
      }
      Spacer(modifier = Modifier.height(6.dp))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (activeRole != null) {
          FilterChip(
            selected = false,
            onClick = onLogoutToLanding,
            label = { Text("পাবলিক পোর্টাল", style = MaterialTheme.typography.labelSmall) },
            modifier = Modifier.testTag("demo_public_home_chip"),
          )
        }
        val chips = listOf(
          UserRole.DEALER to "সার ডিলার",
          UserRole.UAO to "UAO অফিসার",
          UserRole.SAAO to "SAAO (ইউনিয়ন)",
          UserRole.GODOWN_MANAGER to "গোডাউন ম্যানেজার",
          UserRole.SUPER_ADMIN to "সুপার অ্যাডমিন",
        )
        chips.forEach { (role, label) ->
          FilterChip(
            selected = activeRole == role,
            onClick = { onQuickLogin(role) },
            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = EmeraldPrimary,
              selectedLabelColor = CardWhite,
            ),
            modifier = Modifier.testTag("demo_role_${role.name.lowercase()}"),
          )
        }
      }
    }
  }
}

@Composable
fun StatusBadge(
  text: String,
  containerColor: Color = SoftMint,
  contentColor: Color = EmeraldDark,
  borderColor: Color = MintBorder,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = containerColor,
    shape = RoundedCornerShape(50),
    border = BorderStroke(1.dp, borderColor),
    modifier = modifier,
  ) {
    Text(
      text = text,
      color = contentColor,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun OfflineSyncBadge(modifier: Modifier = Modifier) {
  Surface(
    color = SoftMint,
    shape = RoundedCornerShape(50),
    border = BorderStroke(1.dp, MintBorder),
    modifier = modifier,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
      Icon(
        imageVector = Icons.Filled.CloudDone,
        contentDescription = "অফলাইন সিঙ্ক সক্রিয়",
        tint = EmeraldPrimary,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = "অফলাইন-প্রস্তুত",
        style = MaterialTheme.typography.labelSmall,
        color = EmeraldDark,
        fontWeight = FontWeight.SemiBold,
      )
    }
  }
}

@Composable
fun StockKpiGrid(
  stocks: List<FertilizerStockEntity>,
  modifier: Modifier = Modifier,
) {
  val map = stocks.associateBy { it.fertilizerType }
  Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = modifier.fillMaxWidth()) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
      StockKpiCard(FertilizerType.UREA, map["UREA"], Modifier.weight(1f))
      StockKpiCard(FertilizerType.TSP, map["TSP"], Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
      StockKpiCard(FertilizerType.DAP, map["DAP"], Modifier.weight(1f))
      StockKpiCard(FertilizerType.MOP, map["MOP"], Modifier.weight(1f))
    }
  }
}

@Composable
fun StockKpiCard(
  type: FertilizerType,
  stock: FertilizerStockEntity?,
  modifier: Modifier = Modifier,
) {
  val bags = stock?.currentBags ?: 0
  val lowStock = bags < 20
  Card(
    colors = CardDefaults.cardColors(containerColor = CardWhite),
    border = BorderStroke(1.dp, if (lowStock) AmberBorder else SlateBorder),
    shape = RoundedCornerShape(12.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = type.labelBn,
          style = MaterialTheme.typography.titleMedium,
          color = SlateInk,
          fontWeight = FontWeight.Bold,
        )
        StatusBadge(
          text = type.code,
          containerColor = if (lowStock) AmberSurface else SoftMint,
          contentColor = if (lowStock) AmberText else EmeraldDark,
          borderColor = if (lowStock) AmberBorder else MintBorder,
        )
      }
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = "$bags বস্তা",
        style = MaterialTheme.typography.headlineSmall,
        color = if (lowStock) AmberText else EmeraldPrimary,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = Formatters.formatTons(bags / 20.0),
        style = MaterialTheme.typography.bodySmall,
        color = SlateMuted,
      )
    }
  }
}

@Composable
fun SignaturePadCard(
  isSkipped: Boolean,
  hasSignature: Boolean,
  onToggleSkip: (Boolean) -> Unit,
  onSigned: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var strokes by remember { mutableStateOf<List<List<Offset>>>(emptyList()) }
  var currentStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
  var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }

  fun emitEncoded(allStrokes: List<List<Offset>>) {
    val w = canvasSize.width.coerceAtLeast(1).toFloat()
    val h = canvasSize.height.coerceAtLeast(1).toFloat()
    val normalized = allStrokes.map { s -> s.map { pt -> (pt.x / w) to (pt.y / h) } }
    onSigned(SignatureCodec.encodeNormalizedStrokes(normalized))
  }

  Card(
    colors = CardDefaults.cardColors(containerColor = CardWhite),
    border = BorderStroke(1.5.dp, MintBorder),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    shape = RoundedCornerShape(12.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Surface(
        color = SoftMint,
        border = BorderStroke(1.dp, MintBorder),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "ক্রেতা / কৃষকের স্বাক্ষর প্যাড",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = EmeraldDark,
          )
          TextButton(
            onClick = {
              if (!isSkipped) {
                strokes = emptyList()
                onToggleSkip(true)
              } else {
                onToggleSkip(false)
              }
            },
            modifier = Modifier.testTag("signature_skip_button"),
          ) {
            Text(
              text = if (isSkipped) "স্বাক্ষর যোগ করুন" else "দরকার নেই / স্কিপ",
              color = EmeraldPrimary,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      if (isSkipped) {
        Surface(
          color = SoftMint,
          border = BorderStroke(1.dp, MintBorder),
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
            Text("স্বাক্ষর স্কিপ করা হয়েছে (খাতা থেকেও পরে নেওয়া যাবে)", style = MaterialTheme.typography.bodySmall, color = EmeraldDark)
          }
        }
      } else {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(156.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(SignaturePadBg)
            .border(2.dp, EmeraldPrimary, RoundedCornerShape(10.dp))
            .onSizeChanged { canvasSize = it }
            .pointerInput(Unit) {
              detectDragGestures(
                onDragStart = { offset ->
                  currentStroke = listOf(offset)
                },
                onDrag = { change, _ ->
                  change.consume()
                  currentStroke = currentStroke + change.position
                },
                onDragEnd = {
                  if (currentStroke.size >= 2) {
                    val updated = strokes + listOf(currentStroke)
                    strokes = updated
                    currentStroke = emptyList()
                    emitEncoded(updated)
                  } else {
                    currentStroke = emptyList()
                  }
                },
              )
            },
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            // Dashed signature baseline guide so signing area is unmistakable
            val lineY = size.height * 0.78f
            drawLine(
              color = EmeraldDark.copy(alpha = 0.30f),
              start = Offset(24f, lineY),
              end = Offset(size.width - 24f, lineY),
              strokeWidth = 2.5f,
              pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f),
            )
            val all = strokes + if (currentStroke.isNotEmpty()) listOf(currentStroke) else emptyList()
            all.forEach { pts ->
              if (pts.size > 1) {
                val path = Path().apply {
                  moveTo(pts.first().x, pts.first().y)
                  pts.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(
                  path = path,
                  color = SignatureInk,
                  style = Stroke(width = 6.5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
              }
            }
          }
          if (strokes.isEmpty() && currentStroke.isEmpty()) {
            Surface(
              color = CardWhite.copy(alpha = 0.92f),
              border = BorderStroke(1.dp, MintBorder),
              shape = RoundedCornerShape(50),
              modifier = Modifier.align(Alignment.Center),
            ) {
              Text(
                text = "এখানে আঙুল দিয়ে স্বাক্ষর আঁকুন",
                color = EmeraldDark,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
              )
            }
          }
          Surface(
            color = CrimsonSurface,
            border = BorderStroke(1.dp, CrimsonBorder),
            shape = RoundedCornerShape(50),
            modifier = Modifier
              .align(Alignment.TopEnd)
              .padding(8.dp)
              .defaultMinSize(minWidth = 48.dp, minHeight = 36.dp)
              .clickable {
                strokes = emptyList()
                currentStroke = emptyList()
                onSigned("")
              },
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(Icons.Filled.Clear, contentDescription = "স্বাক্ষর মুছুন", tint = CrimsonText, modifier = Modifier.size(16.dp))
              Text("মুছুন", style = MaterialTheme.typography.labelSmall, color = CrimsonText, fontWeight = FontWeight.Bold)
            }
          }
        }
        Surface(
          color = if (hasSignature) SoftMint else AmberSurface,
          border = BorderStroke(1.dp, if (hasSignature) MintBorder else AmberBorder),
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            if (hasSignature) {
              Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(16.dp))
            }
            Text(
              text = if (hasSignature) "ই-স্বাক্ষর সংরক্ষিত হয়েছে — পরবর্তী ধাপে যেতে পারেন" else "স্বাক্ষর দিতে উপরের হলুদ বক্সের ভেতরে আঙুল টানুন",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = if (hasSignature) EmeraldDark else AmberText,
            )
          }
        }
      }
    }
  }
}

@Composable
fun SignaturePreviewBox(
  signatureData: String,
  modifier: Modifier = Modifier,
) {
  val parsed = remember(signatureData) { SignatureCodec.decodeNormalizedStrokes(signatureData) }
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(6.dp))
      .background(SignaturePadBg)
      .border(1.5.dp, EmeraldPrimary.copy(alpha = 0.65f), RoundedCornerShape(6.dp)),
    contentAlignment = Alignment.Center,
  ) {
    if (parsed.isEmpty()) {
      Text("স্বাক্ষর নেই", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
    } else {
      Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
        val lineY = size.height * 0.80f
        drawLine(
          color = EmeraldDark.copy(alpha = 0.25f),
          start = Offset(4f, lineY),
          end = Offset(size.width - 4f, lineY),
          strokeWidth = 1.5f,
        )
        parsed.forEach { pts ->
          if (pts.size > 1) {
            val path = Path().apply {
              moveTo(pts.first().first * size.width, pts.first().second * size.height)
              pts.drop(1).forEach { (nx, ny) ->
                lineTo(nx * size.width, ny * size.height)
              }
            }
            drawPath(
              path = path,
              color = SignatureInk,
              style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
          }
        }
      }
    }
  }
}
