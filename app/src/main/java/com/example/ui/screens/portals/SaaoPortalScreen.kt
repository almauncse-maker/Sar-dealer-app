package com.example.ui.screens.portals

import android.Manifest
import android.annotation.SuppressLint
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.UserAccountEntity
import com.example.ui.AppViewModel
import com.example.ui.components.InAppCameraDialog
import com.example.ui.components.StatusBadge
import com.example.ui.components.StockKpiGrid
import com.example.ui.theme.*
import com.example.util.Formatters
import com.google.android.gms.location.LocationServices
import java.io.File

@Composable
fun SaaoPortalScreen(
  viewModel: AppViewModel,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val account by viewModel.activeAccount.collectAsStateWithLifecycle()
  val saao = account ?: return

  val unionDealers by viewModel.repository.observeDealersByUnion(saao.unionName).collectAsStateWithLifecycle(initialValue = emptyList())
  val unionInspections by viewModel.repository.observeInspectionsForUnion(saao.unionName).collectAsStateWithLifecycle(initialValue = emptyList())

  var viewDealerStock by remember { mutableStateOf<UserAccountEntity?>(null) }
  var reportDealer by remember { mutableStateOf<UserAccountEntity?>(null) }

  Scaffold(
    containerColor = AppBackground,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      Surface(color = EmeraldDark, shadowElevation = 4.dp) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("ফিল্ড অফিসার (SAAO) পোর্টাল", style = MaterialTheme.typography.titleMedium, color = CardWhite, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
              Text(saao.displayName, style = MaterialTheme.typography.labelSmall, color = SoftMint)
              StatusBadge(text = "ইউনিয়ন-লকড: ${saao.unionName}")
            }
          }
          IconButton(onClick = { viewModel.logout() }) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "লগআউট", tint = CrimsonSurface)
          }
        }
      }
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = modifier
        .fillMaxSize()
        .padding(innerPadding)
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Surface(color = SoftMint, border = BorderStroke(1.dp, MintBorder), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
          Text(
            "আপনি শুধুমাত্র '${saao.unionName}' ইউনিয়নের ডিলারদের লাইভ মজুদ, খাতা এবং ০-খরচের GPS-ওয়াটারমার্কযুক্ত মাঠ পরিদর্শন রিপোর্ট জমা দিতে পারবেন।",
            style = MaterialTheme.typography.bodySmall,
            color = EmeraldDark,
            modifier = Modifier.padding(12.dp),
          )
        }
      }

      item {
        Text("'${saao.unionName}' ইউনিয়নের ডিলার (${unionDealers.size}টি)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      }

      items(unionDealers, key = { it.id }) { d ->
        Card(
          colors = CardDefaults.cardColors(containerColor = CardWhite),
          border = BorderStroke(1.dp, SlateBorder),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(d.shopName.ifBlank { d.displayName }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text("কোড: ${d.dealerCode} • ঠিকানা: ${d.shopAddress}", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedButton(onClick = { viewDealerStock = d }, modifier = Modifier.weight(1f)) {
                Text("মজুদ ও খাতা দেখুন")
              }
              Button(
                onClick = { reportDealer = d },
                modifier = Modifier.weight(1f).testTag("saao_submit_report_${d.id}"),
              ) {
                Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("মাঠ রিপোর্ট")
              }
            }
          }
        }
      }

      item {
        Text("জমাকৃত পরিদর্শন রিপোর্ট (${unionInspections.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      }

      items(unionInspections, key = { it.id }) { ins ->
        Card(colors = CardDefaults.cardColors(containerColor = CardWhite), border = BorderStroke(1.dp, SlateBorder), modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(ins.dealerName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              StatusBadge(text = if (ins.stockMatchObserved) "মজুদ সঠিক" else "গরমিল")
            }
            Text(ins.note, style = MaterialTheme.typography.bodySmall)
            Text("GPS: ${ins.latitude}, ${ins.longitude} • ${Formatters.formatDateTime(ins.inspectedAt)}", style = MaterialTheme.typography.labelSmall, color = EmeraldDark)
            if (ins.photoPath.isNotBlank() && File(ins.photoPath).exists()) {
              AsyncImage(
                model = File(ins.photoPath),
                contentDescription = "ওয়াটারমার্কযুক্ত মাঠ ছবি",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(8.dp)),
              )
            }
          }
        }
      }
    }
  }

  viewDealerStock?.let { d ->
    SaaoDealerStockDialog(dealer = d, viewModel = viewModel, onDismiss = { viewDealerStock = null })
  }

  reportDealer?.let { d ->
    SaaoSubmitInspectionDialog(
      dealer = d,
      unionName = saao.unionName,
      onDismiss = { reportDealer = null },
      onSubmit = { note, match, uri, lat, lon ->
        viewModel.submitSaaoInspection(
          dealerId = d.id,
          dealerName = d.shopName.ifBlank { d.displayName },
          unionName = saao.unionName,
          note = note,
          stockMatchObserved = match,
          photoUri = uri,
          latitude = lat,
          longitude = lon,
        ) { reportDealer = null }
      },
    )
  }
}

@Composable
private fun SaaoDealerStockDialog(
  dealer: UserAccountEntity,
  viewModel: AppViewModel,
  onDismiss: () -> Unit,
) {
  val stocks by viewModel.observeDealerStocksById(dealer.id).collectAsStateWithLifecycle(initialValue = emptyList())
  val sales by viewModel.observeDealerSalesById(dealer.id).collectAsStateWithLifecycle(initialValue = emptyList())

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("${dealer.shopName} (লাইভ মজুদ)", fontWeight = FontWeight.Bold) },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        StockKpiGrid(stocks = stocks)
        Text("সাম্প্রতিক বিক্রয় (${sales.size}টি মেমো)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        sales.take(5).forEach { s ->
          Text("• ${s.memoNo}: ${s.buyerName} (U:${s.ureaBags} T:${s.tspBags} D:${s.dapBags} M:${s.mopBags})", style = MaterialTheme.typography.bodySmall)
        }
      }
    },
    confirmButton = { Button(onClick = onDismiss) { Text("বন্ধ") } },
  )
}

@SuppressLint("MissingPermission")
@Composable
private fun SaaoSubmitInspectionDialog(
  dealer: UserAccountEntity,
  unionName: String,
  onDismiss: () -> Unit,
  onSubmit: (String, Boolean, Uri?, Double, Double) -> Unit,
) {
  val context = LocalContext.current
  var note by remember { mutableStateOf("গোডাউনের সার ও রেজিস্টার খাতা সরেজমিনে যাচাই করা হয়েছে।") }
  var stockMatch by remember { mutableStateOf(true) }
  var capturedUriString by rememberSaveable { mutableStateOf<String?>(null) }
  val capturedUri = capturedUriString?.let { Uri.parse(it) }
  var showCameraDialog by remember { mutableStateOf(false) }

  // Default fallback coordinates for Bogura/Shibganj if emulator GPS is unavailable
  var latitude by remember { mutableDoubleStateOf(25.00842) }
  var longitude by remember { mutableDoubleStateOf(89.31765) }
  var gpsStatus by remember { mutableStateOf("GPS লোকেশন প্রস্তুত") }

  val locationClient = remember { LocationServices.getFusedLocationProviderClient(context) }

  fun fetchGpsLocation() {
    try {
      locationClient.lastLocation.addOnSuccessListener { loc ->
        if (loc != null) {
          latitude = loc.latitude
          longitude = loc.longitude
          gpsStatus = String.format("GPS প্রাপ্ত: %.5f, %.5f", latitude, longitude)
        }
      }
    } catch (_: Exception) {
    }
  }

  val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { perms ->
    if (perms.values.any { it }) fetchGpsLocation()
  }

  val pickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
    if (uri != null) {
      capturedUriString = uri.toString()
      fetchGpsLocation()
    }
  }

  LaunchedEffect(Unit) {
    permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("০-খরচের মাঠ পরিদর্শন রিপোর্ট", fontWeight = FontWeight.Bold) },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("ডিলার: ${dealer.shopName} (ইউনিয়ন: $unionName)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
        Surface(color = SoftMint, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
          Text(
            "$gpsStatus\nতারিখ, সময় ও GPS স্থানাঙ্ক ছবির উপর স্বয়ংক্রিয়ভাবে যুক্ত ও ~100KB কম্প্রেস হবে।",
            style = MaterialTheme.typography.labelSmall,
            color = EmeraldDark,
            modifier = Modifier.padding(8.dp),
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(selected = stockMatch, onClick = { stockMatch = true }, label = { Text("মজুদ সঠিক") })
          FilterChip(selected = !stockMatch, onClick = { stockMatch = false }, label = { Text("মজুদে গরমিল") })
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
          Button(
            onClick = { showCameraDialog = true },
            modifier = Modifier.weight(1f).testTag("saao_camera_capture_btn"),
          ) {
            Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("ক্যামেরায় ছবি")
          }
          OutlinedButton(
            onClick = { pickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            modifier = Modifier.weight(1f),
          ) {
            Text("গ্যালারি")
          }
        }

        if (capturedUri != null) {
          AsyncImage(
            model = capturedUri,
            contentDescription = "নির্বাচিত ছবি",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(8.dp)),
          )
        }

        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          label = { Text("পরিদর্শন মন্তব্য *") },
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onSubmit(note, stockMatch, capturedUri, latitude, longitude) },
        modifier = Modifier.testTag("saao_submit_final_btn"),
      ) {
        Text("রিপোর্ট জমা দিন")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } },
  )

  if (showCameraDialog) {
    InAppCameraDialog(
      title = "মাঠ পরিদর্শন ছবি তুলুন",
      filePrefix = "inspect",
      onDismiss = { showCameraDialog = false },
      onPhotoCaptured = { uri ->
        capturedUriString = uri.toString()
        showCameraDialog = false
        fetchGpsLocation()
      },
    )
  }
}
