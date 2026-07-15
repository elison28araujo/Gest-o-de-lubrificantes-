package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.LubricantStock
import com.example.data.LubricantTransaction
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: LubricantViewModel) {
    val allStock by viewModel.allStock.collectAsStateWithLifecycle()
    val allTransactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val postResult by viewModel.postResult.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Show Snackbar on transaction results
    LaunchedEffect(postResult) {
        postResult?.let { result ->
            when (result) {
                is LubricantViewModel.PostResult.Success -> {
                    snackbarHostState.showSnackbar(result.message)
                }
                is LubricantViewModel.PostResult.Error -> {
                    snackbarHostState.showSnackbar("Erro: ${result.message}")
                }
            }
            viewModel.clearPostResult()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.OilBarrel,
                            contentDescription = "Ícone Lubrificante",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = buildAnnotatedString {
                                withStyle(
                                    style = SpanStyle(
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Black
                                    )
                                ) {
                                    append("LubeControl")
                                }
                                withStyle(
                                    style = SpanStyle(
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.Light,
                                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                                    )
                                ) {
                                    append(" Pro")
                                }
                            },
                            letterSpacing = 0.5.sp
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                actions = {
                    // Quick stats indicators
                    val lowStockCount = allStock.count { it.currentStock <= it.minStockAlert }
                    if (lowStockCount > 0) {
                        Badge(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Text("$lowStockCount Alerta${if (lowStockCount > 1) "s" else ""}", modifier = Modifier.padding(4.dp))
                        }
                    }
                    
                    // Admin Avatar
                    Box(
                        modifier = Modifier
                            .padding(end = 16.dp)
                            .size(36.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "ADM",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(
                windowInsets = WindowInsets.navigationBars,
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp
            ) {
                NavigationBarItem(
                    selected = currentTab == 0,
                    onClick = { currentTab = 0 },
                    icon = { Icon(Icons.Default.Inventory, contentDescription = "Estoque") },
                    label = { Text("Estoque") }
                )
                NavigationBarItem(
                    selected = currentTab == 1,
                    onClick = { currentTab = 1 },
                    icon = { Icon(Icons.Default.AddCircle, contentDescription = "Lançar") },
                    label = { Text("Lançar") },
                    modifier = Modifier.testTag("nav_lancar_tab")
                )
                NavigationBarItem(
                    selected = currentTab == 2,
                    onClick = { currentTab = 2 },
                    icon = { Icon(Icons.Default.BarChart, contentDescription = "Relatórios") },
                    label = { Text("Relatórios") }
                )
                NavigationBarItem(
                    selected = currentTab == 3,
                    onClick = { currentTab = 3 },
                    icon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = "Histórico") },
                    label = { Text("Histórico") },
                    modifier = Modifier.testTag("nav_admin_tab")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                0 -> StockTab(allStock = allStock, allTransactions = allTransactions, onUpdateAlertLimit = viewModel::updateAlertLimit)
                1 -> RegisterTransactionTab(onRegister = viewModel::registerTransaction)
                2 -> ReportsTab(allTransactions = allTransactions, allStock = allStock)
                3 -> AdminTab(allTransactions = allTransactions, onDeleteTransaction = viewModel::deleteTransaction)
            }
        }
    }
}

// ==========================================
// 1. STOCK TAB (ESTOQUE)
// ==========================================
@Composable
fun StockTab(
    allStock: List<LubricantStock>,
    allTransactions: List<LubricantTransaction>,
    onUpdateAlertLimit: (unitName: String, lubricantName: String, newLimit: Double) -> Unit
) {
    var selectedUnitFilter by remember { mutableStateOf("TODAS") }
    var searchQuery by remember { mutableStateOf("") }
    var editingStockLimitItem by remember { mutableStateOf<LubricantStock?>(null) }

    val filteredStock = allStock.filter { stock ->
        val matchesUnit = selectedUnitFilter == "TODAS" || stock.unitName.equals(selectedUnitFilter, ignoreCase = true)
        val matchesQuery = stock.lubricantName.contains(searchQuery, ignoreCase = true)
        matchesUnit && matchesQuery
    }

    val lowStockCount = allStock.count { it.currentStock <= it.minStockAlert }
    val totalConsumed = allTransactions.filter { it.type == "SAÍDA" }.sumOf { it.quantity }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF7F9FC))
            .padding(16.dp)
    ) {
        // Summary Dashboard Cards
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Alerts Card
            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(
                    containerColor = if (lowStockCount > 0) Color(0xFFFEF2F2) else Color(0xFFF8FAFC)
                ),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, if (lowStockCount > 0) Color(0xFFFEE2E2) else Color(0xFFE2E8F0))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "ALERTAS DE REPOSIÇÃO",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (lowStockCount > 0) Color(0xFFDC2626) else Color(0xFF64748B),
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = String.format("%02d", lowStockCount),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        color = if (lowStockCount > 0) Color(0xFFB91C1C) else Color(0xFF1E293B)
                    )
                }
            }

            // Consumption Card
            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFEFF6FF)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color(0xFFDBEAFE))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "CONSUMO TOTAL",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1D4ED8),
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${totalConsumed.toInt()}L",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF1E3A8A)
                    )
                }
            }
        }

        // Unit Switcher (Segmented Button Control)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .background(Color(0xFFF1F5F9), RoundedCornerShape(12.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("TODAS", "Unidade A", "Unidade B").forEach { filterOption ->
                val isSelected = selectedUnitFilter == filterOption
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) Color.White else Color.Transparent)
                        .clickable { selectedUnitFilter = filterOption }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = filterOption,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) Color(0xFF1D4ED8) else Color(0xFF64748B)
                    )
                }
            }
        }

        // Search Bar with modern subtle borders
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Buscar Lubrificante (ex: 10w)", color = Color(0xFF94A3B8)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Buscar", tint = Color(0xFF64748B)) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = Color(0xFF3B82F6),
                unfocusedBorderColor = Color(0xFFE2E8F0)
            ),
            singleLine = true
        )

        if (filteredStock.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.SearchOff,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    "Nenhum estoque encontrado",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Tente alterar os filtros ou cadastrar novos itens.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredStock) { item ->
                    StockCard(stockItem = item, onEditLimit = { editingStockLimitItem = item })
                }
            }
        }
    }

    // Dialog to adjust limit
    editingStockLimitItem?.let { item ->
        var limitInput by remember { mutableStateOf(item.minStockAlert.toString()) }
        var inputError by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { editingStockLimitItem = null },
            title = { Text("Ajustar Limite de Alerta") },
            text = {
                Column {
                    Text(
                        text = "${item.lubricantName} na ${item.unitName}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Defina a quantidade mínima em estoque (L) para disparar alertas de reposição para este local:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedTextField(
                        value = limitInput,
                        onValueChange = {
                            limitInput = it
                            inputError = it.toDoubleOrNull() == null
                        },
                        label = { Text("Limite de Alerta (Litros)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        isError = inputError,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (inputError) {
                        Text(
                            "Por favor, insira um número válido.",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val limit = limitInput.toDoubleOrNull()
                        if (limit != null && limit >= 0) {
                            onUpdateAlertLimit(item.unitName, item.lubricantName, limit)
                            editingStockLimitItem = null
                        } else {
                            inputError = true
                        }
                    }
                ) {
                    Text("Salvar")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingStockLimitItem = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
fun StockCard(stockItem: LubricantStock, onEditLimit: () -> Unit) {
    val isLowStock = stockItem.currentStock <= stockItem.minStockAlert
    
    // Safety percentage calculation
    val percentage = if (stockItem.minStockAlert > 0) {
        (stockItem.currentStock / (stockItem.minStockAlert * 2.5)).coerceIn(0.0, 1.0).toFloat()
    } else {
        1f
    }

    val cardBg = if (isLowStock) Color(0xFFFEF2F2) else Color.White
    val cardBorder = if (isLowStock) Color(0xFFFEE2E2) else Color(0xFFE2E8F0)
    val indicatorColor = if (isLowStock) Color(0xFFDC2626) else Color(0xFF22C55E)
    val indicatorTrackColor = if (isLowStock) Color(0xFFFEE2E2) else Color(0xFFDCFCE7)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("stock_card_${stockItem.unitName.replace(" ", "_")}_${stockItem.lubricantName}"),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stockItem.lubricantName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E293B)
                    )
                    
                    // Compact Unit Pill
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFFEFF6FF))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = stockItem.unitName,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1D4ED8)
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(4.dp))
                
                Text(
                    text = if (isLowStock) "Reposição Crítica" else "Nível Normal",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isLowStock) Color(0xFFDC2626) else Color(0xFF64748B)
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${stockItem.currentStock.toInt()} L",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = if (isLowStock) Color(0xFFB91C1C) else Color(0xFF0F172A)
                        )
                        Text(
                            text = "mín: ${stockItem.minStockAlert.toInt()} L",
                            fontSize = 10.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                    
                    IconButton(
                        onClick = onEditLimit,
                        modifier = Modifier.size(32.dp),
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = Color(0xFFF1F5F9),
                            contentColor = Color(0xFF334155)
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Ajustar Alerta",
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Modern thin compact horizontal bar
                Box(
                    modifier = Modifier
                        .width(64.dp)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(indicatorTrackColor)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(percentage)
                            .clip(RoundedCornerShape(3.dp))
                            .background(indicatorColor)
                    )
                }
            }
        }
    }
}


// ==========================================
// 2. REGISTER TRANSACTION TAB (LANÇAR)
// ==========================================
@Composable
fun RegisterTransactionTab(
    onRegister: (unit: String, lubricant: String, type: String, qty: Double, operator: String, obs: String) -> Unit
) {
    var selectedUnit by remember { mutableStateOf("Unidade A") }
    var selectedLubricant by remember { mutableStateOf("10w40") }
    var txType by remember { mutableStateOf("SAÍDA") } // "ENTRADA" or "SAÍDA"
    var quantityInput by remember { mutableStateOf("") }
    var operatorInput by remember { mutableStateOf("") }
    var obsInput by remember { mutableStateOf("") }

    val lubricants = listOf("10w40", "10w", "Sae30", "80w90", "XLC", "SAE60")
    val keyboardController = LocalSoftwareKeyboardController.current

    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "Registrar Movimentação",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Insira os dados para atualizar o estoque das unidades",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
            }

            // Unidade Selector
            item {
                Text("Unidade Requisitante *", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    listOf("Unidade A", "Unidade B").forEach { unit ->
                        val isSelected = selectedUnit == unit
                        OutlinedButton(
                            onClick = { selectedUnit = unit },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            ),
                            border = ButtonDefaults.outlinedButtonBorder(isSelected),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(
                                    imageVector = if (isSelected) Icons.Default.RadioButtonChecked else Icons.Default.RadioButtonUnchecked,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(unit)
                            }
                        }
                    }
                }
            }

            // Lubricant selection
            item {
                Text("Lubrificante *", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(8.dp))
                // Beautiful grid of 3x2 chips
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val chunkedLubricants = lubricants.chunked(3)
                    chunkedLubricants.forEach { rowLubricants ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowLubricants.forEach { lub ->
                                val isSelected = selectedLubricant == lub
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedLubricant = lub },
                                    label = { Text(lub, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) },
                                    leadingIcon = if (isSelected) {
                                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                    } else null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("lub_chip_$lub")
                                )
                            }
                        }
                    }
                }
            }

            // Type selector: Entrada vs Saída
            item {
                Text("Tipo de Movimentação *", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // SAÍDA
                    val isSaida = txType == "SAÍDA"
                    Button(
                        onClick = { txType = "SAÍDA" },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSaida) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (isSaida) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.ArrowDownward, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("SAÍDA (Consumo)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }

                    // ENTRADA
                    val isEntrada = txType == "ENTRADA"
                    Button(
                        onClick = { txType = "ENTRADA" },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isEntrada) Color(0xFF2E7D32) else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (isEntrada) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.ArrowUpward, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("ENTRADA (Aporte)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }

            // Quantity TextField
            item {
                OutlinedTextField(
                    value = quantityInput,
                    onValueChange = { quantityInput = it },
                    label = { Text("Quantidade (Litros / Unidades) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    leadingIcon = { Icon(Icons.Default.Scale, contentDescription = null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qty_input"),
                    singleLine = true
                )
            }

            // Operator TextField
            item {
                OutlinedTextField(
                    value = operatorInput,
                    onValueChange = { operatorInput = it },
                    label = { Text("Responsável / Motorista / Operador *") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("operator_input"),
                    singleLine = true
                )
            }

            // Observations TextField
            item {
                OutlinedTextField(
                    value = obsInput,
                    onValueChange = { obsInput = it },
                    label = { Text("Observações") },
                    leadingIcon = { Icon(Icons.Default.Comment, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
            }

            // Submit Button
            item {
                Button(
                    onClick = {
                        keyboardController?.hide()
                        val qty = quantityInput.toDoubleOrNull() ?: 0.0
                        onRegister(
                            selectedUnit,
                            selectedLubricant,
                            txType,
                            qty,
                            operatorInput,
                            obsInput
                        )
                        // Clear quantity inputs upon registration trigger to allow consecutive inserts
                        if (qty > 0 && operatorInput.isNotBlank()) {
                            quantityInput = ""
                            operatorInput = ""
                            obsInput = ""
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("submit_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null)
                        Text("REGISTRAR LANÇAMENTO", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }
        }
    }
}


// ==========================================
// 3. REPORTS TAB (RELATÓRIOS DETALHADOS)
// ==========================================
@Composable
fun ReportsTab(allTransactions: List<LubricantTransaction>, allStock: List<LubricantStock>) {
    val lubricants = listOf("10w40", "10w", "Sae30", "80w90", "XLC", "SAE60")

    // Filter exits (SAÍDA)
    val exitTransactions = allTransactions.filter { it.type == "SAÍDA" }

    // Consumed quantities calculations
    val consumptionByUnitAndLub = exitTransactions.groupBy { it.unitName to it.lubricantName }
        .mapValues { (_, txs) -> txs.sumOf { it.quantity } }

    val totalConsumedA = exitTransactions.filter { it.unitName == "Unidade A" }.sumOf { it.quantity }
    val totalConsumedB = exitTransactions.filter { it.unitName == "Unidade B" }.sumOf { it.quantity }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Relatórios de Consumo",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Detalhamento de litros consumidos (Saídas) por local",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))

        // Total Cards row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Unidade A", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "$totalConsumedA L",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text("Total consumido", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Unidade B", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "$totalConsumedB L",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text("Total consumido", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            "Consumo por Lubrificante",
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleLarge
        )
        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(lubricants) { lub ->
                val qtyA = consumptionByUnitAndLub["Unidade A" to lub] ?: 0.0
                val qtyB = consumptionByUnitAndLub["Unidade B" to lub] ?: 0.0
                val totalLub = qtyA + qtyB

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(0.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(lub, fontWeight = FontWeight.Black, fontSize = 18.sp)
                            Text(
                                "Total: ${totalLub} L",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Custom visual meters for Unidade A & Unidade B consumption comparisons
                        // Unidade A bar
                        val maxQtyVal = (consumptionByUnitAndLub.values.maxOrNull() ?: 1.0).coerceAtLeast(10.0)
                        val fractionA = (qtyA / maxQtyVal).coerceIn(0.0, 1.0).toFloat()
                        val fractionB = (qtyB / maxQtyVal).coerceIn(0.0, 1.0).toFloat()

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            // Row for Unidade A meter
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text("Unid. A: ", fontSize = 12.sp, modifier = Modifier.width(60.dp), fontWeight = FontWeight.SemiBold)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(14.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(fraction = if (fractionA > 0f) fractionA else 0.01f)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                                Text("${qtyA} L", fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(55.dp), textAlign = TextAlign.End)
                            }

                            // Row for Unidade B meter
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text("Unid. B: ", fontSize = 12.sp, modifier = Modifier.width(60.dp), fontWeight = FontWeight.SemiBold)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(14.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(fraction = if (fractionB > 0f) fractionB else 0.01f)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(MaterialTheme.colorScheme.secondary)
                                    )
                                }
                                Text("${qtyB} L", fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(55.dp), textAlign = TextAlign.End)
                            }
                        }
                    }
                }
            }
        }
    }
}


// ==========================================
// 4. ADMIN TAB (HISTÓRICO / PAINEL ADM)
// ==========================================
@Composable
fun AdminTab(
    allTransactions: List<LubricantTransaction>,
    onDeleteTransaction: (LubricantTransaction) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var transactionToDelete by remember { mutableStateOf<LubricantTransaction?>(null) }
    var selectedUnitFilter by remember { mutableStateOf("TODAS") }
    var selectedTypeFilter by remember { mutableStateOf("TODOS") }

    val filteredTxs = allTransactions.filter { tx ->
        val matchesUnit = selectedUnitFilter == "TODAS" || tx.unitName.equals(selectedUnitFilter, ignoreCase = true)
        val matchesType = selectedTypeFilter == "TODOS" || tx.type.equals(selectedTypeFilter, ignoreCase = true)
        val matchesSearch = tx.operatorName.contains(searchQuery, ignoreCase = true) ||
                tx.lubricantName.contains(searchQuery, ignoreCase = true) ||
                tx.observations.contains(searchQuery, ignoreCase = true)
        matchesUnit && matchesType && matchesSearch
    }

    val dateFormatter = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Histórico de Movimentações",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Painel administrativo de auditoria e estornos",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))

        // Search text field
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Filtrar por Responsável, Tipo ou Notas") },
            leadingIcon = { Icon(Icons.Default.FilterList, contentDescription = "Filtrar") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Advanced filter pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Unit Filter
            Box(modifier = Modifier.weight(1f)) {
                var expandedUnit by remember { mutableStateOf(false) }
                OutlinedButton(
                    onClick = { expandedUnit = true },
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Text(
                        "Unid: $selectedUnitFilter",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 11.sp
                    )
                }
                DropdownMenu(expanded = expandedUnit, onDismissRequest = { expandedUnit = false }) {
                    listOf("TODAS", "Unidade A", "Unidade B").forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option) },
                            onClick = {
                                selectedUnitFilter = option
                                expandedUnit = false
                            }
                        )
                    }
                }
            }

            // Type Filter
            Box(modifier = Modifier.weight(1f)) {
                var expandedType by remember { mutableStateOf(false) }
                OutlinedButton(
                    onClick = { expandedType = true },
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Text(
                        "Tipo: $selectedTypeFilter",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 11.sp
                    )
                }
                DropdownMenu(expanded = expandedType, onDismissRequest = { expandedType = false }) {
                    listOf("TODOS", "ENTRADA", "SAÍDA").forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option) },
                            onClick = {
                                selectedTypeFilter = option
                                expandedType = false
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (filteredTxs.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.HistoryToggleOff,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    "Nenhum lançamento registrado",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Novas movimentações aparecerão aqui.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filteredTxs) { tx ->
                    TransactionItem(
                        tx = tx,
                        dateString = dateFormatter.format(Date(tx.timestamp)),
                        onDeleteClick = { transactionToDelete = tx }
                    )
                }
            }
        }
    }

    // Confirmation delete / reverse dialog
    transactionToDelete?.let { tx ->
        AlertDialog(
            onDismissRequest = { transactionToDelete = null },
            title = { Text("Confirmar Estorno") },
            text = {
                Column {
                    Text(
                        "Você tem certeza que deseja estornar este lançamento?",
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "O estorno removerá este registro do histórico e REVERTERÁ a alteração de estoque correspondente. " +
                                "Estornar um consumo (Saída) devolverá ${tx.quantity} L de ${tx.lubricantName} ao estoque da ${tx.unitName}.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteTransaction(tx)
                        transactionToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Confirmar")
                }
            },
            dismissButton = {
                TextButton(onClick = { transactionToDelete = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
fun TransactionItem(tx: LubricantTransaction, dateString: String, onDeleteClick: () -> Unit) {
    val isEntrada = tx.type == "ENTRADA"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tx_item_${tx.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                // Type Icon (Up green / Down red)
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isEntrada) Color(0xFFE8F5E9) else Color(0xFFFFEBEE)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isEntrada) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                        contentDescription = tx.type,
                        tint = if (isEntrada) Color(0xFF2E7D32) else Color(0xFFC62828),
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = tx.lubricantName,
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = tx.unitName,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Text(
                        text = "Quant: ${tx.quantity} L | Responsável: ${tx.operatorName}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (tx.observations.isNotBlank()) {
                        Text(
                            text = "Obs: ${tx.observations}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = dateString,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                }
            }

            // Revoke / Reverse button
            IconButton(
                onClick = onDeleteClick,
                colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f)),
                modifier = Modifier.size(36.dp).testTag("delete_tx_btn_${tx.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteForever,
                    contentDescription = "Estornar Lançamento",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
