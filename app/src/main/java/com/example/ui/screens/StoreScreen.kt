package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.*
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentProvider
import com.example.data.model.StoreCategory
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun StoreScreen(
    settings: SchoolSettingsEntity,
    products: List<StoreProductEntity>,
    orders: List<StoreOrderEntity>,
    students: List<StudentEntity>,
    cart: Map<StoreProductEntity, Int>,
    isOnline: Boolean,
    onAddToCart: (StoreProductEntity) -> Unit,
    onUpdateCartQty: (StoreProductEntity, Int) -> Unit,
    onClearCart: () -> Unit,
    onCheckoutCart: (StudentEntity, PaymentProvider, String, (StoreOrderEntity?) -> Unit) -> Unit,
    onDownloadDigitalOrder: (StoreOrderEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf<String>("TOUS") }
    var showCartModal by remember { mutableStateOf(false) }

    val filteredProducts = remember(products, selectedCategory) {
        if (selectedCategory == "TOUS") products
        else products.filter { it.category == selectedCategory }
    }
    val cartCount = cart.values.sum()
    val cartTotal = cart.entries.sumOf { (p, qty) -> p.priceGnf * qty }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Boutique Scolaire KPC", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Documents officiels, fournitures & tenues • Paiement vers ${settings.receivingNumber}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    BadgedBox(
                        badge = {
                            if (cartCount > 0) {
                                Badge { Text("$cartCount") }
                            }
                        }
                    ) {
                        FilledTonalIconButton(
                            onClick = { showCartModal = true },
                            modifier = Modifier.testTag("store_cart_button")
                        ) {
                            Icon(Icons.Rounded.ShoppingCart, contentDescription = "Ouvrir le panier")
                        }
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategory == "TOUS",
                            onClick = { selectedCategory = "TOUS" },
                            label = { Text("Tous") }
                        )
                    }
                    items(StoreCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat.name,
                            onClick = { selectedCategory = cat.name },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }

            items(filteredProducts, key = { it.id }) { product ->
                val cat = StoreCategory.safeValueOf(product.category)
                val icon = when (cat) {
                    StoreCategory.DOCUMENTS_ADMINISTRATIFS -> Icons.Rounded.Description
                    StoreCategory.FOURNITURES -> Icons.Rounded.MenuBook
                    StoreCategory.ARTICLES_SCOLAIRES -> Icons.Rounded.Checkroom
                }
                ElevatedCard(shape = RoundedCornerShape(18.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(product.name, style = MaterialTheme.typography.titleMedium)
                                Text(cat.label, style = MaterialTheme.typography.labelSmall, color = KpcGoldRich)
                            }
                            Text(
                                text = formatGnf(product.priceGnf),
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Text(
                            product.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (product.isDigitalDownload) {
                                    AssistChip(onClick = {}, label = { Text("PDF Numérique") })
                                } else {
                                    AssistChip(onClick = {}, label = { Text("Stock : ${product.stockQty}") })
                                }
                                if (product.requiresAdminValidation) {
                                    AssistChip(onClick = {}, label = { Text("Validation admin") })
                                }
                            }
                            Button(
                                onClick = { onAddToCart(product) },
                                enabled = product.isAvailable && (product.isDigitalDownload || product.stockQty > 0),
                                modifier = Modifier.testTag("buy_product_${product.id}")
                            ) {
                                Text("Acheter")
                            }
                        }
                    }
                }
            }

            item {
                SectionTitleRow(title = "Historique des commandes (${orders.size})")
            }

            if (orders.isEmpty()) {
                item {
                    Text("Aucune commande passée pour le moment.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                items(orders, key = { it.id }) { order ->
                    val status = OrderStatus.safeValueOf(order.status)
                    ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${order.orderNumber} • ${order.studentName}", style = MaterialTheme.typography.titleMedium)
                                Surface(color = KpcNavySoft, shape = RoundedCornerShape(50)) {
                                    Text(
                                        status.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KpcNavyPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Text(order.itemsSummary, style = MaterialTheme.typography.bodySmall)
                            Text("Total : ${formatGnf(order.totalGnf)} • Réf : ${order.paymentReference}", style = MaterialTheme.typography.labelSmall)
                            if (order.downloadReady) {
                                FilledTonalButton(
                                    onClick = { onDownloadDigitalOrder(order) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Télécharger le document validé (PDF)")
                                }
                            }
                        }
                    }
                }
            }
        }

        if (cartCount > 0) {
            ExtendedFloatingActionButton(
                onClick = { showCartModal = true },
                icon = { Icon(Icons.Rounded.ShoppingCartCheckout, contentDescription = null) },
                text = { Text("Panier ($cartCount) • ${formatGnf(cartTotal)}") },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("store_fab_checkout")
            )
        }
    }

    if (showCartModal) {
        var selectedStudent by remember { mutableStateOf(students.firstOrNull()) }
        var provider by remember { mutableStateOf(PaymentProvider.ORANGE_MONEY_GN) }
        var payerPhone by remember { mutableStateOf("622") }

        AlertDialog(
            onDismissRequest = { showCartModal = false },
            title = { Text("Panier Boutique KPC") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (cart.isEmpty()) {
                        Text("Votre panier est actuellement vide.")
                    } else {
                        cart.entries.forEach { (product, qty) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(product.name, style = MaterialTheme.typography.bodyMedium)
                                    Text(formatGnf(product.priceGnf * qty), style = MaterialTheme.typography.labelSmall)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { onUpdateCartQty(product, -1) }) {
                                        Icon(Icons.Rounded.Remove, contentDescription = "Diminuer")
                                    }
                                    Text("$qty")
                                    IconButton(onClick = { onUpdateCartQty(product, 1) }) {
                                        Icon(Icons.Rounded.Add, contentDescription = "Augmenter")
                                    }
                                }
                            }
                        }
                        HorizontalDivider()
                        Text("Total à régler : ${formatGnf(cartTotal)}", style = MaterialTheme.typography.titleMedium)

                        if (students.isNotEmpty()) {
                            Text("Élève bénéficiaire :", style = MaterialTheme.typography.labelMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                students.take(3).forEach { stu ->
                                    FilterChip(
                                        selected = selectedStudent?.id == stu.id,
                                        onClick = { selectedStudent = stu },
                                        label = { Text(stu.firstName) }
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = payerPhone,
                            onValueChange = { payerPhone = it },
                            label = { Text("Téléphone Mobile Money") },
                            singleLine = true
                        )
                    }
                }
            },
            confirmButton = {
                if (cart.isNotEmpty() && selectedStudent != null) {
                    Button(onClick = {
                        onCheckoutCart(selectedStudent!!, provider, payerPhone) {
                            showCartModal = false
                        }
                    }) {
                        Text(if (isOnline) "Payer & Commander" else "Préparer hors ligne")
                    }
                }
            },
            dismissButton = {
                Row {
                    if (cart.isNotEmpty()) {
                        TextButton(onClick = onClearCart) { Text("Vider") }
                    }
                    TextButton(onClick = { showCartModal = false }) { Text("Fermer") }
                }
            }
        )
    }
}
