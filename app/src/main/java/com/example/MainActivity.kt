package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import java.text.NumberFormat
import java.util.Locale

// Custom modern colors modeled on Bold Typography design (Obsidian deep black, premium zinc grays and vibrant Cyan/Teal accents)
val ObsidianBlack = Color(0xFF050505)
val CharcoalGray = Color(0xFF0F0F11)
val CardBorderGray = Color(0x1BFFFFFF)
val SpotifyGreen = Color(0xFF22D3EE)
val TeslaCrimson = Color(0xFF06B6D4)
val AccentTeal = Color(0xFF22D3EE)
val StarGold = Color(0xFFFACC15)
val MutedSlate = Color(0xFF8E9196)
val IceWhite = Color(0xFFFFFFFF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = ObsidianBlack,
                    surface = CharcoalGray,
                    primary = SpotifyGreen,
                    secondary = TeslaCrimson,
                    onBackground = IceWhite,
                    onSurface = IceWhite
                )
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = ObsidianBlack
                ) {
                    UsedCarDiscoveryScreen()
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UsedCarDiscoveryScreen() {
    // 6 Slider values corresponding to attribute weights
    var wComfort by remember { mutableStateOf(3) }       // Conforto
    var wFuel by remember { mutableStateOf(3) }          // Economia
    var wSafety by remember { mutableStateOf(3) }        // Segurança
    var wTech by remember { mutableStateOf(3) }          // Tecnologia
    var wMaint by remember { mutableStateOf(3) }         // Manutenção
    var wBeauty by remember { mutableStateOf(3) }        // Beleza

    // Filters State
    var selectedTransmission by remember { mutableStateOf("Todos") }  // Todos, manual, automatic
    var selectedFuel by remember { mutableStateOf("Todos") }          // Todos, flex, gasoline
    var maxPrice by remember { mutableStateOf(110000f) }               // R$ 15k to R$ 110k
    var minYear by remember { mutableStateOf(2005f) }                  // 2005 to 2021
    var searchQuery by remember { mutableStateOf("") }
    
    // UI Layout Toggles
    var showPreferences by remember { mutableStateOf(true) }
    var showFilters by remember { mutableStateOf(false) }
    var activeIaCarId by remember { mutableStateOf<String?>(null) }
    var expandedCarId by remember { mutableStateOf<String?>(null) }
    
    val focusManager = LocalFocusManager.current

    // Helper formulas & Data filtering
    val originalVehicles = VehiclesDatabase.vehicles
    
    // Calculate compatibility score with state variables
    val scoredAndFilteredVehicles = remember(
        wComfort, wFuel, wSafety, wTech, wMaint, wBeauty,
        selectedTransmission, selectedFuel, maxPrice, minYear, searchQuery
    ) {
        val totalWeight = (wComfort + wFuel + wSafety + wTech + wMaint + wBeauty).toFloat()
        
        originalVehicles.map { car ->
            // Multiply the attribute score with the custom slider weight
            val weightedSum = (
                car.comfortScore * wComfort +
                car.fuelCostScore * wFuel +
                car.safetyScore * wSafety +
                car.technologyScore * wTech +
                car.maintenanceCostScore * wMaint +
                car.beautyScore * wBeauty
            ).toFloat()
            
            val compPercentage = if (totalWeight > 0) {
                (weightedSum / (totalWeight * 100f)) * 100
            } else {
                100f
            }
            
            car to compPercentage.coerceIn(0f, 100f)
        }
        .filter { (car, _) ->
            // 1. Search Query filter (matches brand, model or trim)
            val matchSearch = searchQuery.isEmpty() ||
                car.brand.contains(searchQuery, ignoreCase = true) ||
                car.model.contains(searchQuery, ignoreCase = true) ||
                car.trim.contains(searchQuery, ignoreCase = true)
                
            // 2. Transmission filter
            val matchTransmission = selectedTransmission == "Todos" ||
                (selectedTransmission == "Automático" && (car.transmission == "automatic" || car.transmission == "cvt")) ||
                (selectedTransmission == "Manual" && car.transmission == "manual")
                
            // 3. Fuel filter
            val matchFuel = selectedFuel == "Todos" ||
                (selectedFuel == "Flex" && car.fuel == "flex") ||
                (selectedFuel =="Gasolina" && car.fuel == "gasoline")
                
            // 4. Price filter
            val matchPrice = car.fipePrice <= maxPrice
            
            // 5. Year filter
            val matchYear = car.yearModel >= minYear.toInt()
            
            matchSearch && matchTransmission && matchFuel && matchPrice && matchYear
        }
        // Ordered by compatibility score (descending)
        .sortedByDescending { it.second }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = ObsidianBlack,
        topBar = {
            Column(
                modifier = Modifier
                    .background(ObsidianBlack)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .statusBarsPadding()
            ) {
                // Header Brand
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "MOTOR",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black,
                                color = SpotifyGreen,
                                letterSpacing = (-1.2).sp
                            )
                            Text(
                                text = "MIND",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black,
                                color = IceWhite,
                                letterSpacing = (-1.2).sp
                            )
                        }
                        Text(
                            text = "CURADORIA INTELIGENTE DE USADOS",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MutedSlate,
                            letterSpacing = 1.8.sp
                        )
                    }

                    // Smart Reset Button
                    TextButton(
                        onClick = {
                            wComfort = 3
                            wFuel = 3
                            wSafety = 3
                            wTech = 3
                            wMaint = 3
                            wBeauty = 3
                            selectedTransmission = "Todos"
                            selectedFuel = "Todos"
                            maxPrice = 110000f
                            minYear = 2005f
                            searchQuery = ""
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = MutedSlate)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Resetar",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Resetar", fontSize = 12.sp)
                    }
                }
                
                Spacer(modifier = Modifier.height(12.dp))
                
                // Search Bar + Filter/Pref Buttons combo
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        placeholder = { Text("Buscar marca, modelo...", color = MutedSlate, fontSize = 14.sp) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Buscar",
                                tint = MutedSlate,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Limpar",
                                        tint = MutedSlate,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SpotifyGreen,
                            unfocusedBorderColor = CardBorderGray,
                            focusedContainerColor = CharcoalGray,
                            unfocusedContainerColor = CharcoalGray,
                            focusedTextColor = IceWhite,
                            unfocusedTextColor = IceWhite
                        ),
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() })
                    )
                    
                    Spacer(modifier = Modifier.width(8.dp))
                    
                    // Sliders Toggle Button
                    IconButton(
                        onClick = { showPreferences = !showPreferences },
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (showPreferences) SpotifyGreen.copy(alpha = 0.15f) else CharcoalGray)
                            .border(1.dp, if (showPreferences) SpotifyGreen else CardBorderGray, RoundedCornerShape(12.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "Prioridades",
                            tint = if (showPreferences) SpotifyGreen else IceWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    
                    Spacer(modifier = Modifier.width(8.dp))
                    
                    // Filter Toggle Button
                    IconButton(
                        onClick = { showFilters = !showFilters },
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (showFilters) TeslaCrimson.copy(alpha = 0.15f) else CharcoalGray)
                            .border(1.dp, if (showFilters) TeslaCrimson else CardBorderGray, RoundedCornerShape(12.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Filtros",
                            tint = if (showFilters) TeslaCrimson else IceWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // Welcome Section / Dynamic Header Title
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                ) {
                    Text(
                        text = "SUA PRÓXIMA\nCONQUISTA.",
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Black,
                        lineHeight = 42.sp,
                        letterSpacing = (-2).sp,
                        color = IceWhite
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Curadoria inteligente baseada no seu perfil de direção, prioridades e orçamento.",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MutedSlate,
                        lineHeight = 18.sp
                    )
                }
            }

            // Preferences section (Tactile Priority Sliders) - Collapsible
            item {
                AnimatedVisibility(
                    visible = showPreferences,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .border(1.dp, CardBorderGray, RoundedCornerShape(16.dp)),
                        colors = CardDefaults.cardColors(containerColor = CharcoalGray),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "O QUE VOCÊ PRIORIZA NO VEÍCULO?",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = IceWhite,
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    "Tempo Real",
                                    fontSize = 10.sp,
                                    color = SpotifyGreen,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            
                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = CardBorderGray)
                            
                            // Stacked list for premium touch targets comfort on mobile devices
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                TactilePrioritySelector("Conforto", wComfort, { wComfort = it }, SpotifyGreen)
                                TactilePrioritySelector("Economia/Consumo", wFuel, { wFuel = it }, SpotifyGreen)
                                TactilePrioritySelector("Segurança Física", wSafety, { wSafety = it }, SpotifyGreen)
                                TactilePrioritySelector("Tecnologia embarcada", wTech, { wTech = it }, SpotifyGreen)
                                TactilePrioritySelector("Manutenção Acessível", wMaint, { wMaint = it }, SpotifyGreen)
                                TactilePrioritySelector("Aparência & Design", wBeauty, { wBeauty = it }, SpotifyGreen)
                            }
                        }
                    }
                }
            }

            // Collapsible Core Filters Panel
            item {
                AnimatedVisibility(
                    visible = showFilters,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .border(1.dp, CardBorderGray, RoundedCornerShape(16.dp)),
                        colors = CardDefaults.cardColors(containerColor = CharcoalGray),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(TeslaCrimson)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        "FILTROS OBJETIVOS DE MERCADO",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = IceWhite,
                                        letterSpacing = 1.sp
                                    )
                                }
                            }
                            
                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = CardBorderGray)
                            
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                // Transmission Selector Card
                                Column {
                                    Text("Câmbio", fontSize = 11.sp, color = MutedSlate, fontWeight = FontWeight.SemiBold)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(38.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(ObsidianBlack)
                                            .padding(2.dp)
                                    ) {
                                        listOf("Todos", "Manual", "Autom.").forEach { type ->
                                            val displayType = if (type == "Autom.") "Automático" else type
                                            val isSel = (type == "Todos" && selectedTransmission == "Todos") ||
                                                    (type == "Manual" && selectedTransmission == "Manual") ||
                                                    (type == "Autom." && selectedTransmission == "Automático")
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(if (isSel) TeslaCrimson else Color.Transparent)
                                                    .clickable { selectedTransmission = displayType }
                                                    .wrapContentSize(Alignment.Center)
                                            ) {
                                                Text(
                                                    text = type,
                                                    fontSize = 12.sp,
                                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (isSel) IceWhite else MutedSlate
                                                )
                                            }
                                        }
                                    }
                                }

                                // Fuel Selector Card
                                Column {
                                    Text("Combustível", fontSize = 11.sp, color = MutedSlate, fontWeight = FontWeight.SemiBold)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(38.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(ObsidianBlack)
                                            .padding(2.dp)
                                    ) {
                                        listOf("Todos", "Flex", "Gas.").forEach { fuelType ->
                                            val displayFuel = if (fuelType == "Gas.") "Gasolina" else fuelType
                                            val isSel = (fuelType == "Todos" && selectedFuel == "Todos") ||
                                                    (fuelType == "Flex" && selectedFuel == "Flex") ||
                                                    (fuelType == "Gas." && selectedFuel == "Gasolina")
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(if (isSel) TeslaCrimson else Color.Transparent)
                                                    .clickable { selectedFuel = displayFuel }
                                                    .wrapContentSize(Alignment.Center)
                                            ) {
                                                Text(
                                                    text = fuelType,
                                                    fontSize = 12.sp,
                                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (isSel) IceWhite else MutedSlate
                                                )
                                            }
                                        }
                                    }
                                }

                                // Max Price Budget
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Preço Máximo", fontSize = 11.sp, color = MutedSlate)
                                        Text(
                                            text = formatCurrency(maxPrice.toInt()),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TeslaCrimson
                                        )
                                    }
                                    Slider(
                                        value = maxPrice,
                                        onValueChange = { maxPrice = it },
                                        valueRange = 15000f..110000f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = TeslaCrimson,
                                            activeTrackColor = TeslaCrimson,
                                            inactiveTrackColor = ObsidianBlack
                                        )
                                    )
                                }
                                
                                // Year Slider
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Ano de Fabricação Mínimo", fontSize = 11.sp, color = MutedSlate)
                                        Text(
                                            text = "A partir de ${minYear.toInt()}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TeslaCrimson
                                        )
                                    }
                                    Slider(
                                        value = minYear,
                                        onValueChange = { minYear = it },
                                        valueRange = 2005f..2021f,
                                        steps = 15,
                                        colors = SliderDefaults.colors(
                                            thumbColor = TeslaCrimson,
                                            activeTrackColor = TeslaCrimson,
                                            inactiveTrackColor = ObsidianBlack
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Summary Indicator Strip
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${scoredAndFilteredVehicles.size} carros encontrados",
                        fontSize = 14.sp,
                        color = MutedSlate,
                        fontWeight = FontWeight.Bold
                    )
                    
                    // Show dynamic filters text summaries:
                    if (selectedTransmission != "Todos" || selectedFuel != "Todos" || maxPrice < 110000f || minYear > 2005f || searchQuery.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(TeslaCrimson.copy(alpha = 0.12f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(TeslaCrimson)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Filtros ativos",
                                fontSize = 11.sp,
                                color = TeslaCrimson,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Results Listing
            if (scoredAndFilteredVehicles.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp, horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Sem resultados",
                                tint = MutedSlate,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = "Nenhum carro atende a todos os critérios.",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = IceWhite,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Tente flexibilizar os filtros ou ajustar as barras de prioridade para encontrar combinações.",
                                fontSize = 13.sp,
                                color = MutedSlate,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(0.85f)
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = scoredAndFilteredVehicles,
                    key = { _, (car, _) -> car.vehicleId }
                ) { index, (car, score) ->
                    CompactRecommendationCard(
                        rank = index + 1,
                        car = car,
                        compatibility = score,
                        isExpanded = expandedCarId == car.vehicleId,
                        isIaActive = activeIaCarId == car.vehicleId,
                        wComfort = wComfort,
                        wFuel = wFuel,
                        wSafety = wSafety,
                        wTech = wTech,
                        wMaint = wMaint,
                        wBeauty = wBeauty,
                        maxPrice = maxPrice,
                        minYear = minYear,
                        onToggleExpand = {
                            expandedCarId = if (expandedCarId == car.vehicleId) null else car.vehicleId
                        },
                        onToggleIaReview = {
                            activeIaCarId = if (activeIaCarId == car.vehicleId) null else car.vehicleId
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun TactilePrioritySelector(
    label: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(vertical = 2.dp)
    ) {
        val priorityText = when (value) {
            1 -> "Irrelevante"
            2 -> "Baixa"
            3 -> "Média"
            4 -> "Alta"
            5 -> "Extrema"
            else -> "Média"
        }
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                color = IceWhite,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = priorityText,
                fontSize = 11.sp,
                color = if (value >= 4) SpotifyGreen else MutedSlate,
                fontWeight = FontWeight.Bold
            )
        }
        
        Spacer(modifier = Modifier.height(6.dp))
        
        // Premium tactile touch chunks blocks (Tesla / Spotify interface style)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            for (i in 1..5) {
                val isActive = i <= value
                val blockColor = if (isActive) {
                    when {
                        value <= 2 -> accentColor.copy(alpha = 0.4f)
                        value == 3 -> accentColor.copy(alpha = 0.7f)
                        else -> accentColor
                    }
                } else {
                    ObsidianBlack
                }
                
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(3.dp))
                        .background(blockColor)
                        .border(
                            1.dp,
                            if (isActive) Color.Transparent else CardBorderGray,
                            RoundedCornerShape(3.dp)
                        )
                        .clickable {
                            onValueChange(i)
                        }
                )
            }
        }
    }
}

@Composable
fun CompactRecommendationCard(
    rank: Int,
    car: Vehicle,
    compatibility: Float,
    isExpanded: Boolean,
    isIaActive: Boolean,
    wComfort: Int,
    wFuel: Int,
    wSafety: Int,
    wTech: Int,
    wMaint: Int,
    wBeauty: Int,
    maxPrice: Float,
    minYear: Float,
    onToggleExpand: () -> Unit,
    onToggleIaReview: () -> Unit
) {
    val rankColor = when (rank) {
        1 -> StarGold
        2 -> Color(0xFFC0C0C0)
        3 -> Color(0xFFCD7F32)
        else -> MutedSlate
    }
    
    val badgeBorderBrush = remember {
        Brush.sweepGradient(
            listOf(SpotifyGreen, AccentTeal, SpotifyGreen)
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .shadow(
                elevation = if (rank == 1) 4.dp else 0.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = if (rank == 1) SpotifyGreen else Color.Transparent,
                spotColor = if (rank == 1) SpotifyGreen else Color.Transparent
            )
            .border(
                1.dp,
                if (rank == 1) SpotifyGreen.copy(alpha = 0.6f) else CardBorderGray,
                RoundedCornerShape(16.dp)
            ),
        colors = CardDefaults.cardColors(containerColor = CharcoalGray),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column {
            // Main clickable element
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Large Thumbnail image from coil (representing dynamic loading)
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianBlack)
                ) {
                    AsyncImage(
                        model = car.imageUrl,
                        contentDescription = "Foto de ${car.brand} ${car.model}",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    
                    // Ranking Medal Banner
                    val isFirst = rank == 1
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .background(
                                color = if (isFirst) SpotifyGreen else ObsidianBlack.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(bottomEnd = 10.dp)
                            )
                            .border(
                                width = 1.dp, 
                                color = if (isFirst) SpotifyGreen else rankColor.copy(alpha = 0.5f), 
                                shape = RoundedCornerShape(bottomEnd = 10.dp)
                            )
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isFirst) "#1 RANKING" else "#$rank RECOMENDADO",
                            color = if (isFirst) Color.Black else rankColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp
                        )
                    }
                    
                    // Transmission micro-badge
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .background(
                                color = Color.Black.copy(alpha = 0.70f),
                                shape = RoundedCornerShape(topStart = 6.dp)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (car.transmission == "manual") "MANUAL" else "AUTOMÁTICO",
                            color = IceWhite,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                
                Spacer(modifier = Modifier.width(12.dp))
                
                // Specifications & Compatibility Section
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = car.brand.uppercase(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MutedSlate,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = car.model,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = IceWhite,
                        overflow = TextOverflow.Ellipsis,
                        maxLines = 1
                    )
                    Text(
                        text = car.trim,
                        fontSize = 11.sp,
                        color = MutedSlate,
                        overflow = TextOverflow.Ellipsis,
                        maxLines = 1
                    )
                    
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    // Secondary Spec Badges (Year/Fuel/Doors)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = car.yearModel.toString(),
                            fontSize = 11.sp,
                            color = IceWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Box(modifier = Modifier.size(3.dp).clip(CircleShape).background(MutedSlate))
                        Text(
                            text = car.fuel.uppercase(),
                            fontSize = 11.sp,
                            color = MutedSlate,
                            fontWeight = FontWeight.SemiBold
                        )
                        Box(modifier = Modifier.size(3.dp).clip(CircleShape).background(MutedSlate))
                        Text(
                            text = "${car.mileage / 1000}k km",
                            fontSize = 11.sp,
                            color = MutedSlate
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(6.dp))
                    
                    // Price Row
                    Row(
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = "FIPE: ",
                            fontSize = 11.sp,
                            color = MutedSlate
                        )
                        Text(
                            text = formatCurrency(car.fipePrice),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = SpotifyGreen
                        )
                    }
                }
                
                // Compatibility circular score
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .padding(2.dp)
                        .drawBehind {
                            // Circular background track
                            drawCircle(
                                color = Color(0xFF1E1E24),
                                style = Stroke(width = 8f, cap = StrokeCap.Round)
                            )
                            // Animated active circular progress
                            drawArc(
                                color = when {
                                    compatibility >= 80 -> SpotifyGreen
                                    compatibility >= 60 -> SpotifyGreen.copy(alpha = 0.6f)
                                    else -> MutedSlate
                                },
                                startAngle = -90f,
                                sweepAngle = (compatibility / 100f) * 360f,
                                useCenter = false,
                                style = Stroke(width = 8f, cap = StrokeCap.Round)
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${compatibility.toInt()}%",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            color = IceWhite
                        )
                        Text(
                            text = "MATCH",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = MutedSlate
                        )
                    }
                }
            }
            
            // Detail metrics & expanding elements
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .background(ObsidianBlack.copy(alpha = 0.40f))
                        .padding(14.dp)
                ) {
                    HorizontalDivider(color = CardBorderGray, modifier = Modifier.padding(bottom = 12.dp))
                    
                    // Attribute Radar/Linear Scores
                    Text(
                        text = "AVALIAÇÃO DE ACORDO COM AS PREFERÊNCIAS:",
                        fontSize = 10.sp,
                        color = MutedSlate,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    // Attribute ratings display - showing 6 items or top 3 depending on room
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ScoreLineIndicator("Conforto Geral", car.comfortScore, wComfort)
                        ScoreLineIndicator("Economia de Combustível", car.fuelCostScore, wFuel)
                        ScoreLineIndicator("Item de Segurança", car.safetyScore, wSafety)
                        ScoreLineIndicator("Tecnologia e Recursos", car.technologyScore, wTech)
                        ScoreLineIndicator("Preço de Manutenção", car.maintenanceCostScore, wMaint)
                        ScoreLineIndicator("Estética e Design", car.beautyScore, wBeauty)
                    }
                    
                    Spacer(modifier = Modifier.height(14.dp))
                    
                    // Smart summary bubble generated deterministically for high performance
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CharcoalGray)
                            .border(1.dp, CardBorderGray, RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Favorite,
                                        contentDescription = "IA",
                                        tint = SpotifyGreen,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "ANÁLISE INTELIGENTE DE COMPATIBILIDADE",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SpotifyGreen,
                                        letterSpacing = 0.8.sp
                                    )
                                }
                                
                                // Expandable IA interaction trigger
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isIaActive) SpotifyGreen.copy(alpha = 0.2f) else ObsidianBlack)
                                        .border(1.dp, if (isIaActive) SpotifyGreen else CardBorderGray, RoundedCornerShape(6.dp))
                                        .clickable { onToggleIaReview() }
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (isIaActive) "Fechar Consultor" else "Chamar Consultor IA",
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isIaActive) SpotifyGreen else MutedSlate
                                    )
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(6.dp))
                            
                            // Deterministic High Performance instant pitch
                            val matchPitch = remember(car.vehicleId, wComfort, wFuel, wSafety, wTech, wMaint, wBeauty) {
                                generateSmartReview(car, wComfort, wFuel, wSafety, wTech, wMaint, wBeauty)
                            }
                            Text(
                                text = matchPitch,
                                fontSize = 12.sp,
                                color = IceWhite,
                                lineHeight = 16.sp
                            )
                        }
                    }
                    
                    // AI Consultant Expandable Session Simulation
                    AnimatedVisibility(
                        visible = isIaActive,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(top = 10.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ObsidianBlack)
                                .border(1.dp, SpotifyGreen.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = "🧠 CHAT DE CONSULTORIA IA (Simulação de Análise em Tempo Real)",
                                fontSize = 9.sp,
                                color = SpotifyGreen,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Consultor: \"Analisando o ${car.brand} ${car.model}... Com o seu orçamento de R$ ${maxPrice.toInt() / 1000}k e preferência por ano mínimo de ${minYear.toInt()}:\"\n\n" +
                                        "📌 Prós do ${car.model}:\n" +
                                        "• Altíssima confiabilidade mecânica herdada da marca: Nota ${car.reliabilityScore}/100.\n" +
                                        "• Câmbio ${if (car.transmission == "manual") "manual de transmissão fluida" else "automático inteligente que otimiza as rotações"}.\n" +
                                        "• ${if (car.fipePrice < car.askingPrice) "Excelente preço anunciado (abaixo da tabela FIPE)!" else "Valor de mercado extremamente estável na revenda (Score ${car.resaleScore}/100)"}.\n\n" +
                                        "💡 O Veredito:\n" +
                                        "Este carro é uma opção inteligente porque seu score de segurança de ${car.safetyScore}/100 com ABS e airbags lhe trará tranquilidade, enquanto o custo geral de peças se encaixa no seu slider de manutenção recomendada (${car.maintenanceCostScore}/100).",
                                fontSize = 11.sp,
                                color = MutedSlate,
                                lineHeight = 16.sp
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    // Extra Quick Specs Checklist row
                    Text(
                        text = "EQUIPAMENTOS DESTAQUES:",
                        fontSize = 9.sp,
                        color = MutedSlate,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SpecTag("Ar Condicionado", car.airConditioning)
                        SpecTag("Vidros Elétricos", car.electricWindows)
                        SpecTag("Travas Elétricas", car.electricLocks)
                        SpecTag("Airbags", car.airbags)
                        SpecTag("Freios ABS", car.abs)
                        SpecTag("Central Multimídia", car.multimedia)
                        SpecTag("Câmera de Ré", car.reverseCamera)
                        SpecTag("Sensor de Estacionamento", car.parkingSensor)
                        SpecTag("Controle de Tração", car.tractionControl)
                        SpecTag("Bancos de Couro", car.leatherSeats)
                    }
                    
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    // Footer Region/Market information
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Local: ${car.region} • Anunciado em ${car.source}",
                            fontSize = 11.sp,
                            color = MutedSlate
                        )
                        
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Comprar ",
                                fontSize = 11.sp,
                                color = SpotifyGreen,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                imageVector = Icons.Default.ArrowForward,
                                contentDescription = null,
                                tint = SpotifyGreen,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ScoreLineIndicator(label: String, score: Int, weight: Int) {
    // Shows label, numerical score and weighted importance indicators
    val isImportant = weight >= 4
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = label,
                    fontSize = 11.sp,
                    color = if (isImportant) IceWhite else MutedSlate,
                    fontWeight = if (isImportant) FontWeight.Bold else FontWeight.Normal
                )
                if (isImportant) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "★ Prioridade",
                        color = SpotifyGreen,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            Text(
                text = "$score/100",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (score >= 80) SpotifyGreen else if (score >= 60) SpotifyGreen.copy(alpha = 0.7f) else MutedSlate
            )
        }
        
        Spacer(modifier = Modifier.height(2.dp))
        
        // Progress horizontal bar
        LinearProgressIndicator(
            progress = { score / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = if (score >= 80) SpotifyGreen else if (score >= 60) SpotifyGreen.copy(alpha = 0.6f) else MutedSlate.copy(alpha = 0.3f),
            trackColor = ObsidianBlack
        )
    }
}

@Composable
fun SpecTag(name: String, exists: Boolean) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (exists) SpotifyGreen.copy(alpha = 0.10f) else Color(0xFF1F1F24))
            .border(
                width = 0.5.dp,
                color = if (exists) SpotifyGreen.copy(alpha = 0.4f) else CardBorderGray,
                shape = RoundedCornerShape(6.dp)
            )
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (exists) Icons.Default.Check else Icons.Default.Close,
                contentDescription = null,
                tint = if (exists) SpotifyGreen else MutedSlate,
                modifier = Modifier.size(10.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = name,
                fontSize = 9.sp,
                color = if (exists) IceWhite else MutedSlate,
                fontWeight = if (exists) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

// Custom deterministic high-quality smart recommendation pitch based on priority slider configuration
fun generateSmartReview(vehicle: Vehicle, wComfort: Int, wFuel: Int, wSafety: Int, wTech: Int, wMaint: Int, wBeauty: Int): String {
    val priorities = mutableListOf<String>()
    if (wFuel >= 4) priorities.add("baixo consumo de combustível")
    if (wMaint >= 4) priorities.add("manutenção acessível")
    if (wComfort >= 4) priorities.add("conforto interno")
    if (wSafety >= 4) priorities.add("atendimento de segurança")
    if (wTech >= 4) priorities.add("item tecnológico")
    if (wBeauty >= 4) priorities.add("beleza e design moderno")

    val scoresAndLabels = listOf(
        Triple("economia", vehicle.fuelCostScore, "com nota de economia espetacular de ${vehicle.fuelCostScore}/100, ideal para fugir dos aumentos nos combustíveis"),
        Triple("manutenção", vehicle.maintenanceCostScore, "com custo de manutenção baixíssimo e mecânica ${vehicle.brand} super reconhecida no Brasil"),
        Triple("conforto", vehicle.comfortScore, "oferecendo excelente isolamento acústico e espaço no habitáculo incomparável para a categoria"),
        Triple("segurança", vehicle.safetyScore, "muito bem equipado que traz air-bags e freio ABS, oferecendo segurança de ${vehicle.safetyScore}/100"),
        Triple("tecnologia", vehicle.technologyScore, "trazendo modernidade, multimídia completa e interfaces de tecnologia com nota ${vehicle.technologyScore}/100")
    )
    val bestSpec = scoresAndLabels.maxByOrNull { it.second } ?: Triple("confiabilidade", vehicle.reliabilityScore, "que traz robustez absoluta")

    return when {
        priorities.isEmpty() -> {
            "O ${carLabel(vehicle)} ganha destaque por ser um modelo de alto custo-benefício, com destaque em ${bestSpec.first} (${bestSpec.third}) e satisfação de revenda nota ${vehicle.resaleScore}/100 no mercado de usados."
        }
        priorities.contains("baixo consumo de combustível") && vehicle.fuelCostScore >= 80 -> {
            "Para você que prioriza economia extrema, o ${carLabel(vehicle)} entrega até ${vehicle.fuelCostScore}/100 no score de autonomia. Uma das melhores escolhas no Brasil para consumo urbano!"
        }
        priorities.contains("manutenção acessível") && vehicle.maintenanceCostScore >= 85 -> {
            "Gastar fortunas na oficina é página virada. O ${carLabel(vehicle)} tem score de manutenção ${vehicle.maintenanceCostScore}/100. Peças fáceis de encontrar e mão de obra barata em qualquer oficina."
        }
        priorities.contains("conforto interno") && vehicle.comfortScore >= 82 -> {
            "Seu interesse em conforto e conveniência brilha aqui: o ${carLabel(vehicle)} é reconhecido pelo rodar suave, acabamento premium com bancos de costura ergonômica (Score ${vehicle.comfortScore}/100) para viagens."
        }
        priorities.contains("atendimento de segurança") && vehicle.safetyScore >= 80 -> {
            "Seus trajetos merecem proteção integral. O ${carLabel(vehicle)} entrega freios eficientes, controle avançado de rodagem e excelente nota de crash safety de ${vehicle.safetyScore}/100."
        }
        else -> {
            "Combinação excelente! Este ${vehicle.brand} atende em cheio seus interesses de ${priorities.joinToString(", ")}. Destaca-se principalmente em ${bestSpec.first}, ${bestSpec.third}."
        }
    }
}

fun carLabel(vehicle: Vehicle): String {
    return "${vehicle.brand} ${vehicle.model} (${vehicle.yearModel})"
}

fun formatCurrency(amount: Int): String {
    val formatter = NumberFormat.getNumberInstance(Locale("pt", "BR"))
    return "R$ " + formatter.format(amount)
}
