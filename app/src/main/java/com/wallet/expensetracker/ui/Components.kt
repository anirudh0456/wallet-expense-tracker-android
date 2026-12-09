package com.wallet.expensetracker.ui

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wallet.expensetracker.core.Dates
import com.wallet.expensetracker.core.Money
import com.wallet.expensetracker.data.CategoryEntity
import com.wallet.expensetracker.data.TransactionEntity
import com.wallet.expensetracker.data.TxnType
import java.time.LocalDate

fun iconFor(key: String): ImageVector = when (key) {
    "coffee" -> Icons.Filled.LocalCafe
    "cart" -> Icons.Filled.ShoppingCart
    "transport" -> Icons.Filled.DirectionsBus
    "home" -> Icons.Filled.Home
    "bill" -> Icons.Filled.ReceiptLong
    "tag" -> Icons.Filled.Sell
    "health" -> Icons.Filled.Favorite
    "play" -> Icons.Filled.PlayArrow
    "book" -> Icons.Filled.MenuBook
    "salary" -> Icons.Filled.AccountBalanceWallet
    "freelance" -> Icons.Filled.Work
    "gift" -> Icons.Filled.CardGiftcard
    "interest" -> Icons.Filled.TrendingUp
    else -> Icons.Filled.MoreHoriz
}

@Composable
fun WalletCard(
    modifier: Modifier = Modifier,
    padding: Dp = 18.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    val base = modifier.fillMaxWidth()
    Surface(
        modifier = if (onClick != null) base.clickable { onClick() } else base,
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Box(Modifier.padding(padding)) { content() }
    }
}

@Composable
fun SectionHeader(title: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        if (action != null && onAction != null) {
            Text(
                action,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clickable { onAction() }
                    .padding(horizontal = 4.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
fun CategoryBadge(category: CategoryEntity?, size: Dp = 40.dp, iconSize: Dp = 20.dp) {
    val extras = LocalWalletColors.current
    val income = category?.type == TxnType.INCOME
    Box(
        Modifier
            .size(size)
            .background(extras.mint, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = iconFor(category?.icon ?: "tag"),
            contentDescription = null,
            tint = if (income) extras.income else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun TransactionRow(
    transaction: TransactionEntity,
    category: CategoryEntity?,
    onClick: () -> Unit
) {
    val extras = LocalWalletColors.current
    val income = transaction.type == TxnType.INCOME
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryBadge(category)
        Column(Modifier.padding(start = 12.dp).weight(1f)) {
            Text(
                text = transaction.note.ifBlank { category?.name ?: "Transaction" },
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            Text(
                text = buildString {
                    append(category?.name ?: "Uncategorised")
                    append(" \u00B7 ")
                    append(if (transaction.paymentMethod == "CASH") "Cash" else "UPI")
                    append(" \u00B7 ")
                    append(Dates.dayLabel(LocalDate.ofEpochDay(transaction.epochDay)))
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        Text(
            text = Money.formatSigned(transaction.amountPaise, income),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (income) extras.income else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun MonthSwitcher(
    label: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            Icons.Outlined.ChevronLeft, contentDescription = "Previous month",
            modifier = Modifier
                .size(28.dp)
                .clickable { onPrevious() }
                .padding(4.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(label, style = MaterialTheme.typography.titleMedium)
        Icon(
            Icons.Outlined.ChevronRight, contentDescription = "Next month",
            modifier = Modifier
                .size(28.dp)
                .clickable { onNext() }
                .padding(4.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun WalletPill(
    text: String,
    onPrimary: Boolean = false,
    selected: Boolean = false,
    tint: Color? = null,
    onClick: (() -> Unit)? = null
) {
    val extras = LocalWalletColors.current
    val background = when {
        onPrimary -> MaterialTheme.colorScheme.primary
        selected -> extras.mint
        else -> MaterialTheme.colorScheme.surface
    }
    val foreground = when {
        onPrimary -> MaterialTheme.colorScheme.onPrimary
        selected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = background,
        border = if (onPrimary || selected) null else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = if (onClick != null) Modifier.clickable { onClick() } else Modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = tint ?: foreground,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
        )
    }
}

@Composable
fun EmptyState(title: String, body: String) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
