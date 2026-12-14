package com.example.ui.screens.portals

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.FertilizerType
import com.example.ui.AppViewModel
import com.example.ui.components.OfflineSyncBadge
import com.example.ui.components.StatusBadge
import com.example.ui.components.StockKpiGrid
import com.example.ui.theme.*
import com.example.util.Formatters

@Composable
fun GodownPortalScreen(
  viewModel: AppViewModel,
  modifier: Modifier = Modifier,
) {
  val account by viewModel.activeAccount.collectAsStateWithLifecycle()
  val stocks by viewModel.dealerStocks.collectAsStateWithLifecycle()
  val sales by viewModel.dealerSales.collectAsStateWithLifecycle()
  val config by viewModel.dealerConfig.collectAsStateWithLifecycle()

  val manager = account ?: return
  val pendingDeliveries = sales.filter { it.godownStatus == "অপেক্ষমাণ" }
  val completedDeliveries = sales.filter { it.godownStatus == "ডেলিভারি সম্পন্ন" }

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
            Text("গোডাউন ম্যানেজমেন্ট পোর্টাল", style = MaterialTheme.typography.titleMedium, color = CardWhite, fontWeight = FontWeight.Bold)
            Text("${manager.displayName} • ${manager.shopName} (${manager.dealerCode})", style = MaterialTheme.typography.labelSmall, color = SoftMint)
          }
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OfflineSyncBadge()
            IconButton(onClick = { viewModel.logout() }) {
              Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "লগআউট", tint = CrimsonSurface)
            }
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
        Text("বর্তমান গোডাউন মজুদ (রিড-অনলি ভিউ)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        StockKpiGrid(stocks = stocks)
      }

      item {
        Text("বাস্তব গোডাউন মিল যাচাই", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
      }

      items(stocks, key = { it.id }) { st ->
        val label = FertilizerType.entries.firstOrNull { it.code == st.fertilizerType }?.labelBn ?: st.fertilizerType
        Card(colors = CardDefaults.cardColors(containerColor = CardWhite), border = BorderStroke(1.dp, SlateBorder), modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.padding(12.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text("$label: ${Formatters.formatBagsAndTons(st.currentBags)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              Text("স্ট্যাটাস: ${if (st.godownVerifiedMatch) "সঠিক" else "গরমিল"}", style = MaterialTheme.typography.labelSmall, color = if (st.godownVerifiedMatch) EmeraldDark else CrimsonText)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              FilledTonalButton(onClick = { viewModel.updateStockMatch(st.id, true, "সঠিক") }) { Text("সঠিক") }
              OutlinedButton(onClick = { viewModel.updateStockMatch(st.id, false, "গরমিল পাওয়া গেছে") }) { Text("গরমিল") }
            }
          }
        }
      }

      item {
        Text(
          "গেট পাস ডেলিভারি অপেক্ষমাণ (${pendingDeliveries.size}টি)" +
            if (config?.gatePassEnabled == false) " — গেট পাস বন্ধ" else "",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      }

      if (pendingDeliveries.isEmpty()) {
        item {
          Surface(color = SoftMint, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldPrimary)
              Text("সব গেট পাস ডেলিভারি সম্পন্ন হয়েছে।", style = MaterialTheme.typography.bodySmall, color = EmeraldDark)
            }
          }
        }
      } else {
        items(pendingDeliveries, key = { it.id }) { s ->
          Card(
            colors = CardDefaults.cardColors(containerColor = CardWhite),
            border = BorderStroke(1.dp, AmberBorder),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(14.dp).fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("${s.memoNo} • ${s.buyerName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("ইউরিয়া: ${s.ureaBags} | টিএসপি: ${s.tspBags} | ডিএপি: ${s.dapBags} | এমওপি: ${s.mopBags} বস্তা", style = MaterialTheme.typography.bodySmall)
                Text("তারিখ: ${s.saleDateDisplay}", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
              }
              Button(
                onClick = { viewModel.verifyGatePass(s.id) },
                modifier = Modifier.testTag("godown_verify_${s.id}"),
              ) {
                Icon(Icons.Filled.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("ডেলিভারি দিন")
              }
            }
          }
        }
      }

      if (completedDeliveries.isNotEmpty()) {
        item {
          Text("সম্পন্ন ডেলিভারি (${completedDeliveries.size}টি)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        items(completedDeliveries.take(8), key = { it.id }) { s ->
          Card(colors = CardDefaults.cardColors(containerColor = CardWhite), border = BorderStroke(1.dp, SlateBorder), modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Column {
                Text("${s.memoNo} • ${s.buyerName}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                Text("U:${s.ureaBags} T:${s.tspBags} D:${s.dapBags} M:${s.mopBags} বস্তা", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
              }
              StatusBadge(text = "ডেলিভারি সম্পন্ন")
            }
          }
        }
      }
    }
  }
}
