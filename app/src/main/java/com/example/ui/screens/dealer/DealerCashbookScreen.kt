package com.example.ui.screens.dealer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.*
import com.example.data.repository.CashbookSummary
import com.example.ui.AppViewModel
import com.example.ui.components.StatusBadge
import com.example.ui.theme.*
import com.example.util.Formatters

@Composable
fun DealerCashbookScreen(
  dealer: UserAccountEntity,
  summary: CashbookSummary,
  entries: List<CashbookEntryEntity>,
  closings: List<DailyClosingEntity>,
  buyers: List<BuyerEntity>,
  viewModel: AppViewModel,
  modifier: Modifier = Modifier,
) {
  var activeSubTab by remember { mutableIntStateOf(0) } // 0: Daily Cashbook, 1: All Due, 2: Farmer Due, 3: Sub-Dealer Due
  var showExpenseDialog by remember { mutableStateOf(false) }
  var collectDueBuyer by remember { mutableStateOf<BuyerEntity?>(null) }

  Column(
    modifier = modifier
      .fillMaxSize()
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Text("বাকি ও ক্যাশ ব্যবস্থাপনা", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      listOf(
        0 to "আজকের দৈনিক হিসাব",
        1 to "সকল বকেয়া",
        2 to "কৃষক বাকি",
        3 to "সাব-ডিলার বাকি",
      ).forEach { (idx, label) ->
        FilterChip(
          selected = activeSubTab == idx,
          onClick = { activeSubTab = idx },
          label = { Text(label, style = MaterialTheme.typography.labelSmall) },
          modifier = Modifier.testTag("cashbook_tab_$idx"),
        )
      }
    }

    if (activeSubTab == 0) {
      Column(
        modifier = Modifier
          .weight(1f)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Cash In Card
        Card(
          colors = CardDefaults.cardColors(containerColor = CardWhite),
          border = BorderStroke(1.dp, MintBorder),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("মোট ক্যাশ ইন (+)", style = MaterialTheme.typography.titleSmall, color = EmeraldDark, fontWeight = FontWeight.Bold)
            CashRow("প্রারম্ভিক ক্যাশ (Opening Cash)", summary.openingCash)
            CashRow("আজকের নগদ বিক্রয়", summary.cashSales)
            CashRow("পুরাতন বকেয়া আদায়", summary.dueCollected)
            HorizontalDivider()
            CashRow("মোট ক্যাশ ইন (+)", summary.totalCashIn, bold = true, valueColor = EmeraldPrimary)
          }
        }

        // Cash Out Card
        Card(
          colors = CardDefaults.cardColors(containerColor = CardWhite),
          border = BorderStroke(1.dp, SlateBorder),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("মোট ক্যাশ আউট (-)", style = MaterialTheme.typography.titleSmall, color = CrimsonText, fontWeight = FontWeight.Bold)
              TextButton(onClick = { showExpenseDialog = true }, modifier = Modifier.testTag("add_cash_out_button")) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("খরচ/জমা যোগ")
              }
            }
            CashRow("দৈনিক খরচ (লেবার/ভ্যান/গোডাউন)", summary.dailyExpenses)
            CashRow("ব্যাংক জমা / ডিও পেমেন্ট", summary.bankDepositDo)
            CashRow("মালিক উত্তোলন", summary.ownerWithdrawal)
            HorizontalDivider()
            CashRow("মোট ক্যাশ আউট (-)", summary.totalCashOut, bold = true, valueColor = CrimsonText)
          }
        }

        // Closing Cash & Net Profit Card
        Card(
          colors = CardDefaults.cardColors(containerColor = SoftMint),
          border = BorderStroke(1.dp, EmeraldPrimary),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            CashRow("হাতে নগদ (Closing Cash)", summary.closingCash, bold = true, valueColor = EmeraldDark)
            HorizontalDivider(color = MintBorder)
            CashRow("আজকের মোট বিক্রয় মূল্য", summary.totalSalesValue)
            CashRow("সারের ক্রয়মূল্য", summary.purchaseCost)
            CashRow("দৈনিক খরচ", summary.dailyExpenses)
            HorizontalDivider(color = MintBorder)
            CashRow("আজকের নিট লাভ (Net Profit)", summary.netProfit, bold = true, valueColor = if (summary.netProfit >= 0) EmeraldPrimary else CrimsonText)
            Spacer(modifier = Modifier.height(6.dp))
            Button(
              onClick = { viewModel.closeDayAndPrint() },
              modifier = Modifier.fillMaxWidth().testTag("close_day_print_button"),
            ) {
              Icon(Icons.Filled.Print, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text("আজকের হিসাব ক্লোজ ও প্রিন্ট করুন")
            }
          }
        }

        // Quick Collect Due Panel right inside Daily Cashbook
        val dueBuyers = buyers.filter { it.totalDue > 0 }
        if (dueBuyers.isNotEmpty()) {
          Text("দ্রুত বকেয়া আদায় (টাকা জমা নিন)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          dueBuyers.take(3).forEach { b ->
            DueBuyerRow(buyer = b, onCollect = { collectDueBuyer = b })
          }
        }

        // Today's Cashbook Entries
        Text("আজকের লেনদেন সমূহ (${entries.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        entries.forEach { e ->
          Card(
            colors = CardDefaults.cardColors(containerColor = CardWhite),
            border = BorderStroke(1.dp, SlateBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(12.dp).fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(e.description, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                Text(Formatters.formatDateTime(e.createdAt), style = MaterialTheme.typography.labelSmall, color = SlateMuted)
              }
              Text(
                text = "${if (e.direction == "IN") "+" else "-"}${Formatters.formatTaka(e.amount)}",
                color = if (e.direction == "IN") EmeraldPrimary else CrimsonText,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }

        if (closings.isNotEmpty()) {
          Text("পূর্ববর্তী ক্লোজিং ইতিহাস", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          closings.take(5).forEach { c ->
            Text(
              "• ${c.dateKey}: ক্লোজিং ক্যাশ ${Formatters.formatTaka(c.closingCash)} | নিট লাভ ${Formatters.formatTaka(c.netProfit)}",
              style = MaterialTheme.typography.bodySmall,
              color = SlateMuted,
            )
          }
        }
      }
    } else {
      val dueList = buyers.filter { b ->
        b.totalDue > 0 && when (activeSubTab) {
          2 -> b.buyerType == "FARMER"
          3 -> b.buyerType == "SUB_DEALER"
          else -> true
        }
      }
      val totalDueSum = dueList.sumOf { it.totalDue }
      Surface(color = CrimsonSurface, border = BorderStroke(1.dp, CrimsonBorder), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("মোট বকেয়া পাওনা (${dueList.size} জন)", style = MaterialTheme.typography.titleSmall, color = CrimsonText, fontWeight = FontWeight.Bold)
          Text(Formatters.formatTaka(totalDueSum), style = MaterialTheme.typography.titleMedium, color = CrimsonText, fontWeight = FontWeight.Bold)
        }
      }

      Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (dueList.isEmpty()) {
          Text("কোনো বকেয়া বাকি নেই।", style = MaterialTheme.typography.bodyMedium, color = SlateMuted)
        } else {
          dueList.forEach { b ->
            DueBuyerRow(buyer = b, onCollect = { collectDueBuyer = b })
          }
        }
      }
    }
  }

  if (showExpenseDialog) {
    AddCashOutDialog(
      onDismiss = { showExpenseDialog = false },
      onSave = { type, amt, desc ->
        viewModel.addCashbookOut(type, amt, desc) { res ->
          if (res.isSuccess) showExpenseDialog = false else viewModel.notify(res.exceptionOrNull()?.message ?: "ত্রুটি")
        }
      },
    )
  }

  collectDueBuyer?.let { buyer ->
    CollectDueDialog(
      buyer = buyer,
      onDismiss = { collectDueBuyer = null },
      onCollect = { amt, note ->
        viewModel.collectDue(buyer.id, amt, note) { res ->
          if (res.isSuccess) collectDueBuyer = null else viewModel.notify(res.exceptionOrNull()?.message ?: "ত্রুটি")
        }
      },
    )
  }
}

@Composable
private fun CashRow(
  label: String,
  amount: Double,
  bold: Boolean = false,
  valueColor: androidx.compose.ui.graphics.Color = SlateInk,
) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
    Text(Formatters.formatTaka(amount), style = MaterialTheme.typography.bodyMedium, color = valueColor, fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold)
  }
}

@Composable
private fun DueBuyerRow(buyer: BuyerEntity, onCollect: () -> Unit) {
  Card(
    colors = CardDefaults.cardColors(containerColor = CardWhite),
    border = BorderStroke(1.dp, SlateBorder),
    shape = RoundedCornerShape(12.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(14.dp).fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
          Text(buyer.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          StatusBadge(text = if (buyer.buyerType == "FARMER") "কৃষক" else "সাব-ডিলার")
        }
        Text("${buyer.mobile} • ${buyer.villageOrBazar}", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
        Text("মোট বাকি: ${Formatters.formatTaka(buyer.totalDue)}", style = MaterialTheme.typography.titleSmall, color = CrimsonText, fontWeight = FontWeight.Bold)
      }
      Button(onClick = onCollect, modifier = Modifier.testTag("collect_due_${buyer.id}")) {
        Text("টাকা জমা নিন")
      }
    }
  }
}

@Composable
private fun AddCashOutDialog(
  onDismiss: () -> Unit,
  onSave: (String, Double, String) -> Unit,
) {
  var type by remember { mutableStateOf("EXPENSE_LABOR_VAN") }
  var amount by remember { mutableStateOf("") }
  var desc by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("ক্যাশ আউট এন্ট্রি যোগ করুন", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
          "EXPENSE_LABOR_VAN" to "দৈনিক খরচ (লেবার/ভ্যান/গোডাউন)",
          "BANK_DO_PAYMENT" to "ব্যাংক জমা / ডিও পেমেন্ট",
          "OWNER_WITHDRAWAL" to "মালিক উত্তোলন",
        ).forEach { (code, label) ->
          FilterChip(
            selected = type == code,
            onClick = { type = code },
            label = { Text(label) },
            modifier = Modifier.fillMaxWidth(),
          )
        }
        OutlinedTextField(
          value = amount,
          onValueChange = { amount = it },
          label = { Text("টাকার পরিমাণ *") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = desc,
          onValueChange = { desc = it },
          label = { Text("বিবরণ *") },
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(onClick = { onSave(type, amount.toDoubleOrNull() ?: 0.0, desc) }) { Text("সংরক্ষণ") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } },
  )
}

@Composable
private fun CollectDueDialog(
  buyer: BuyerEntity,
  onDismiss: () -> Unit,
  onCollect: (Double, String) -> Unit,
) {
  var amount by remember { mutableStateOf(buyer.totalDue.toInt().toString()) }
  var note by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("টাকা জমা নিন: ${buyer.name}", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("বর্তমান বাকি: ${Formatters.formatTaka(buyer.totalDue)}", color = CrimsonText, fontWeight = FontWeight.Bold)
        OutlinedTextField(
          value = amount,
          onValueChange = { amount = it },
          label = { Text("জমাকৃত টাকা") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          label = { Text("মন্তব্য (ঐচ্ছিক)") },
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(onClick = { onCollect(amount.toDoubleOrNull() ?: 0.0, note) }) { Text("জমা নিশ্চিত করুন") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } },
  )
}
