package com.ironlog.notebook.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ironlog.notebook.data.*
import com.ironlog.notebook.ui.theme.*
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun DailyCalorieSummaryBanner(
    summary: DailyCalorieSummary,
    dailyCalorieGoal: Int,
    onAddFood: () -> Unit,
    onLogCardio: () -> Unit
) {
    var showBreakdown by remember { mutableStateOf(false) }

    val isDeficit = summary.calorieDeficit >= 0
    val deficitColor = if (isDeficit) AccentPrimary else DangerRed
    val deficitLabel = if (isDeficit) "CALORIE DEFICIT" else "CALORIE SURPLUS"
    val deficitValue = "${abs(summary.calorieDeficit)} kcal"

    Surface(
        color = SurfaceDark,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = AccentPrimary, modifier = Modifier.size(18.dp))
                    Text("DAILY CALORIES & DEFICIT", style = MaterialTheme.typography.labelMedium, color = AccentPrimary)
                }
                Text(
                    text = "Wt ${formatNum(summary.bodyWeightKg)} kg",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }

            // Top 3 KPI metrics: Calorie Deficit, Calories Burned, Calories Intake
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CalorieKpiBox(
                    label = deficitLabel,
                    value = deficitValue,
                    accent = deficitColor,
                    modifier = Modifier.weight(1f)
                )
                CalorieKpiBox(
                    label = "CALORIES BURNED",
                    value = "${summary.totalActivityBurn} kcal",
                    accent = AccentOchre,
                    modifier = Modifier.weight(1f)
                )
                CalorieKpiBox(
                    label = "CALORIES INTAKE",
                    value = "${summary.totalFoodIntake} kcal",
                    accent = AccentSteel,
                    modifier = Modifier.weight(1f)
                )
            }

            // Formula explanation
            val goalSuffix = if (dailyCalorieGoal > 0) " · Goal ${summary.totalFoodIntake}/$dailyCalorieGoal" else ""
            Text(
                text = "Out ${summary.totalEnergyOut} (Resting ${summary.restingBmrCalories} + Activity ${summary.totalActivityBurn}) − Intake ${summary.totalFoodIntake}$goalSuffix",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )

            // Activity-wise quick pills + toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(SurfaceElevated)
                    .clickable { showBreakdown = !showBreakdown }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Workouts ${summary.totalWorkoutBurn} · Walk/Run ${summary.totalCardioBurn} · Steps ${summary.extraStepsBurn} kcal",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (showBreakdown) "Hide" else "Breakdown",
                        style = MaterialTheme.typography.labelSmall,
                        color = AccentPrimary
                    )
                    Icon(
                        imageVector = if (showBreakdown) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = null,
                        tint = AccentPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            AnimatedVisibility(visible = showBreakdown) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(BgBlack.copy(alpha = 0.65f))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("ACTIVITY-WISE CALORIE BURN", style = MaterialTheme.typography.labelSmall, color = AccentOchre)

                    if (summary.workoutBurns.isEmpty() && summary.cardioBurns.isEmpty() && summary.extraStepsBurn == 0) {
                        Text(
                            "Log sets/reps in workouts, walking/running, or steps to calculate activity burn.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    } else {
                        summary.workoutBurns.forEach { wb ->
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = wb.workoutLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AccentPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${wb.totalCalories} kcal",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AccentPrimary
                                    )
                                }
                                wb.exercises.forEach { ex ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(start = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${ex.exerciseName} (${ex.activeSetsCount} sets)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${ex.calories} kcal",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextPrimary
                                        )
                                    }
                                }
                            }
                        }

                        summary.cardioBurns.forEach { cb ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                val distPart = if (cb.distanceKm > 0) " · ${formatNum(cb.distanceKm)} km" else ""
                                Text(
                                    text = "${cb.activityType} (${cb.durationMinutes} min$distPart)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AccentSteel,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${cb.calories} kcal",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AccentSteel
                                )
                            }
                        }

                        if (summary.totalDailySteps > 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                val note = if (summary.unloggedSteps < summary.totalDailySteps) {
                                    "Daily Steps (${summary.unloggedSteps} extra of ${summary.totalDailySteps})"
                                } else {
                                    "Daily Steps (${summary.totalDailySteps} steps)"
                                }
                                Text(
                                    text = note,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${summary.extraStepsBurn} kcal",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary
                                )
                            }
                        }

                        HorizontalDivider(color = BorderSubtle)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Total Activity Burned", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                            Text("${summary.totalActivityBurn} kcal", style = MaterialTheme.typography.labelMedium, color = AccentOchre)
                        }
                    }
                }
            }

            // Quick Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onAddFood,
                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceElevated),
                    border = BorderStroke(1.dp, AccentPrimary.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Restaurant, contentDescription = null, tint = AccentPrimary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("+ Add Food", color = AccentPrimary, style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = onLogCardio,
                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceElevated),
                    border = BorderStroke(1.dp, AccentSteel.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.DirectionsRun, contentDescription = null, tint = AccentSteel, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("+ Walk / Run", color = AccentSteel, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun CalorieKpiBox(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SurfaceElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun FoodLogSectionCard(
    foodForDate: List<FoodEntryEntity>,
    onAddFoodForCategory: (MealCategory) -> Unit,
    onDeleteFood: (FoodEntryEntity) -> Unit,
    onSaveFoodLog: (() -> Unit)? = null
) {
    val totalIntake = foodForDate.sumOf { it.totalCalories }
    val totalProtein = foodForDate.sumOf { it.proteinG }
    val totalCarbs = foodForDate.sumOf { it.carbsG }
    val totalFat = foodForDate.sumOf { it.fatG }

    Surface(
        color = SurfaceDark,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("FOOD LOG & MEALS", style = MaterialTheme.typography.labelMedium, color = AccentSteel)
                    Text(
                        text = "$totalIntake kcal intake  ·  P ${formatNum(totalProtein)}g · C ${formatNum(totalCarbs)}g · F ${formatNum(totalFat)}g",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
                OutlinedButton(
                    onClick = { onAddFoodForCategory(MealCategory.BREAKFAST) },
                    border = BorderStroke(1.dp, AccentPrimary.copy(alpha = 0.6f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, tint = AccentPrimary, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Food", color = AccentPrimary, style = MaterialTheme.typography.labelMedium)
                }
            }

            MealCategory.entries.forEach { category ->
                val itemsInCategory = foodForDate.filter {
                    it.mealCategory.equals(category.label, ignoreCase = true)
                }
                val catCalories = itemsInCategory.sumOf { it.totalCalories }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(SurfaceElevated)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = category.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "$catCalories kcal",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (catCalories > 0) AccentOchre else TextSecondary
                            )
                        }
                        TextButton(
                            onClick = { onAddFoodForCategory(category) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("+ Add", style = MaterialTheme.typography.labelMedium, color = AccentPrimary)
                        }
                    }

                    if (itemsInCategory.isEmpty()) {
                        Text(
                            text = "No items logged in ${category.label.lowercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    } else {
                        itemsInCategory.forEach { entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(BgBlack.copy(alpha = 0.45f))
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.foodName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Medium
                                    )
                                    val qtyStr = "${formatNum(entry.quantity)} × ${entry.unitLabel}"
                                    val macroPart = if (entry.proteinG > 0 || entry.carbsG > 0) {
                                        " · P ${formatNum(entry.proteinG)}g · C ${formatNum(entry.carbsG)}g"
                                    } else ""
                                    Text(
                                        text = "${entry.foodType} · $qtyStr$macroPart",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "${entry.totalCalories} kcal",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AccentSteel,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    IconButton(
                                        onClick = { onDeleteFood(entry) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            Icons.Outlined.Close,
                                            contentDescription = "Remove food",
                                            tint = TextSecondary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (onSaveFoodLog != null) {
                Button(
                    onClick = onSaveFoodLog,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Food Log ($totalIntake kcal)", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun AddFoodDialog(
    initialCategory: MealCategory,
    onDismiss: () -> Unit,
    onSave: (
        mealCategory: String,
        foodType: String,
        foodName: String,
        quantity: Double,
        unitLabel: String,
        caloriesPerUnit: Int,
        totalCalories: Int,
        proteinG: Double,
        carbsG: Double,
        fatG: Double,
        notes: String
    ) -> Unit
) {
    var selectedCategory by remember { mutableStateOf(initialCategory) }
    var selectedType by remember {
        mutableStateOf(
            if (initialCategory == MealCategory.BREAKFAST) FoodType.SOUTH_INDIAN else FoodType.FRUITS
        )
    }
    var selectedFruitSize by remember { mutableStateOf(FruitSize.MEDIUM) }
    var searchQuery by remember { mutableStateOf("") }
    var dropdownExpanded by remember { mutableStateOf(true) }

    var selectedCatalogItem by remember { mutableStateOf<FoodCatalogItem?>(null) }
    var foodNameDraft by remember { mutableStateOf("") }
    var unitDraft by remember { mutableStateOf("1 serving") }
    var kcalPerUnitDraft by remember { mutableStateOf("") }
    var qtyDraft by remember { mutableStateOf("1") }
    var totalKcalDraft by remember { mutableStateOf("0") }
    var notesDraft by remember { mutableStateOf("") }

    val matchingItems = remember(searchQuery, selectedType) {
        if (selectedType == FoodType.CUSTOM) emptyList()
        else FoodCatalog.search(searchQuery, selectedType)
    }

    val isFruitContext = selectedType == FoodType.FRUITS || selectedCatalogItem?.type == FoodType.FRUITS
    val orderedTypes = remember(selectedCategory) { FoodType.orderedFor(selectedCategory) }

    val qtyVal = qtyDraft.toDoubleOrNull()?.coerceAtLeast(0.1) ?: 1.0
    val unitKcalVal = kcalPerUnitDraft.toIntOrNull() ?: 0
    val finalTotalKcal = totalKcalDraft.toIntOrNull() ?: 0

    fun syncTotalFromUnitAndQty(unitKcalStr: String = kcalPerUnitDraft, qtyStr: String = qtyDraft) {
        val u = unitKcalStr.toIntOrNull() ?: 0
        val q = qtyStr.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 1.0
        totalKcalDraft = (u * q).roundToInt().toString()
    }

    fun applyCatalogItem(item: FoodCatalogItem, fruitSize: FruitSize) {
        selectedCatalogItem = item
        foodNameDraft = item.name
        if (item.type == FoodType.FRUITS) {
            val scaledKcal = (item.calories * fruitSize.multiplier).roundToInt()
            unitDraft = "${fruitSize.label} (${item.unitLabel})"
            kcalPerUnitDraft = scaledKcal.toString()
            syncTotalFromUnitAndQty(scaledKcal.toString(), qtyDraft)
        } else {
            unitDraft = item.unitLabel
            kcalPerUnitDraft = item.calories.toString()
            syncTotalFromUnitAndQty(item.calories.toString(), qtyDraft)
        }
    }

    val scaleFactor = if (unitKcalVal > 0 && (selectedCatalogItem?.calories ?: 0) > 0) {
        finalTotalKcal.toDouble() / selectedCatalogItem!!.calories.toDouble()
    } else if (isFruitContext) {
        qtyVal * selectedFruitSize.multiplier
    } else {
        qtyVal
    }
    val finalP = ((selectedCatalogItem?.proteinG ?: 0.0) * scaleFactor * 10.0).roundToInt() / 10.0
    val finalC = ((selectedCatalogItem?.carbsG ?: 0.0) * scaleFactor * 10.0).roundToInt() / 10.0
    val finalF = ((selectedCatalogItem?.fatG ?: 0.0) * scaleFactor * 10.0).roundToInt() / 10.0

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = { Text("Add Food Item", color = TextPrimary) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 530.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("1. MEAL CATEGORY", style = MaterialTheme.typography.labelSmall, color = AccentPrimary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(MealCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = {
                                selectedCategory = cat
                                if (cat == MealCategory.BREAKFAST && selectedCatalogItem == null && searchQuery.isBlank()) {
                                    selectedType = FoodType.SOUTH_INDIAN
                                    dropdownExpanded = true
                                }
                            },
                            label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Text(
                    text = if (selectedCategory == MealCategory.BREAKFAST) {
                        "2. BREAKFAST & FOOD TYPE (Tiffins, Oats, Fruits...)"
                    } else {
                        "2. FOOD TYPE"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = AccentSteel
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(orderedTypes) { type ->
                        val countTag = when (type) {
                            FoodType.FRUITS -> " (${FoodCatalog.fruits.size})"
                            FoodType.CARBS -> " (${FoodCatalog.carbs.size})"
                            FoodType.CURRY -> " (${FoodCatalog.curries.size})"
                            FoodType.CUSTOM -> ""
                            else -> " (${FoodCatalog.itemsForType(type).size})"
                        }
                        FilterChip(
                            selected = selectedType == type,
                            onClick = {
                                selectedType = type
                                searchQuery = ""
                                dropdownExpanded = type != FoodType.CUSTOM
                                selectedCatalogItem = null
                                if (type == FoodType.CUSTOM) {
                                    foodNameDraft = ""
                                    unitDraft = "1 serving"
                                    kcalPerUnitDraft = ""
                                    totalKcalDraft = ""
                                }
                            },
                            label = { Text("${type.label}$countTag", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                if (selectedType != FoodType.CUSTOM) {
                    Text(
                        text = "3. SEARCH & SELECT ${selectedType.label.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AccentOchre
                    )
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = {
                            searchQuery = it
                            dropdownExpanded = true
                        },
                        placeholder = {
                            Text(
                                when (selectedType) {
                                    FoodType.SOUTH_INDIAN -> "Type dosa, idli, vada, pongal, upma..."
                                    FoodType.NORTH_INDIAN -> "Type paratha, poha, chilla, poori..."
                                    FoodType.OATS -> "Type oats, overnight oats, muesli..."
                                    FoodType.FRUITS -> "Type fruit (e.g. Apple, Mango, Guava)..."
                                    FoodType.CARBS -> "Type carb (e.g. Rice, Roti, Oats, Idli)..."
                                    FoodType.CURRY -> "Type curry (e.g. Chicken, Dal, Paneer)..."
                                    else -> "Type ${selectedType.label.lowercase()} name..."
                                },
                                color = TextSecondary,
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = AccentSteel, modifier = Modifier.size(18.dp)) },
                        trailingIcon = {
                            Row {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = {
                                        searchQuery = ""
                                        dropdownExpanded = true
                                    }) {
                                        Icon(Icons.Outlined.Close, contentDescription = "Clear", tint = TextSecondary, modifier = Modifier.size(16.dp))
                                    }
                                }
                                IconButton(onClick = { dropdownExpanded = !dropdownExpanded }) {
                                    Icon(
                                        if (dropdownExpanded) Icons.Outlined.ArrowDropUp else Icons.Outlined.ArrowDropDown,
                                        contentDescription = "Toggle list",
                                        tint = TextPrimary
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    if (dropdownExpanded) {
                        Surface(
                            color = SurfaceElevated,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp, max = 200.dp)
                        ) {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(vertical = 4.dp)
                            ) {
                                if (matchingItems.isEmpty()) {
                                    item {
                                        Text(
                                            text = "No match in ${selectedType.label}. Tap below to add \"$searchQuery\" manually.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                } else {
                                    items(matchingItems) { item ->
                                        val isSelected = selectedCatalogItem?.name == item.name
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(if (isSelected) AccentPrimary.copy(alpha = 0.16f) else SurfaceElevated)
                                                .clickable {
                                                    applyCatalogItem(item, selectedFruitSize)
                                                    searchQuery = item.name
                                                    dropdownExpanded = false
                                                }
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = item.name,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = if (isSelected) AccentPrimary else TextPrimary,
                                                    fontWeight = FontWeight.Medium
                                                )
                                                Text(
                                                    text = "${item.unitLabel} · P ${formatNum(item.proteinG)}g · C ${formatNum(item.carbsG)}g · F ${formatNum(item.fatG)}g",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextSecondary
                                                )
                                            }
                                            Text(
                                                text = "${item.calories} kcal",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = AccentOchre,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        HorizontalDivider(color = BorderSubtle.copy(alpha = 0.4f))
                                    }
                                }

                                if (searchQuery.isNotBlank()) {
                                    item {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    selectedCatalogItem = null
                                                    foodNameDraft = searchQuery.trim()
                                                    unitDraft = "1 serving"
                                                    dropdownExpanded = false
                                                }
                                                .padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Outlined.Add, contentDescription = null, tint = AccentSteel, modifier = Modifier.size(16.dp))
                                            Text(
                                                text = "Use custom item: \"${searchQuery.trim()}\"",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = AccentSteel
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = foodNameDraft,
                        onValueChange = { foodNameDraft = it },
                        label = { Text("Food Name") },
                        placeholder = { Text("e.g. Homemade Protein Bowl") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Fruit Size selector (Small / Medium / Large)
                if (isFruitContext) {
                    Text("FRUIT SIZE", style = MaterialTheme.typography.labelSmall, color = AccentPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FruitSize.entries.forEach { size ->
                            FilterChip(
                                selected = selectedFruitSize == size,
                                onClick = {
                                    val prevMult = selectedFruitSize.multiplier
                                    selectedFruitSize = size
                                    val currentItem = selectedCatalogItem
                                    if (currentItem != null) {
                                        applyCatalogItem(currentItem, size)
                                    } else if (unitKcalVal > 0 && prevMult > 0) {
                                        val base = unitKcalVal / prevMult
                                        val nextUnitKcal = (base * size.multiplier).roundToInt()
                                        kcalPerUnitDraft = nextUnitKcal.toString()
                                        unitDraft = "${size.label} fruit"
                                        syncTotalFromUnitAndQty(nextUnitKcal.toString(), qtyDraft)
                                    } else {
                                        unitDraft = "${size.label} fruit"
                                    }
                                },
                                label = {
                                    val tag = when (size) {
                                        FruitSize.SMALL -> "Small"
                                        FruitSize.MEDIUM -> "Medium"
                                        FruitSize.LARGE -> "Large"
                                    }
                                    Text(tag, style = MaterialTheme.typography.labelSmall)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Selected / Quantity / Calorie Editor
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val next = (qtyVal - 0.5).coerceAtLeast(0.5)
                            val nextStr = formatNum(next)
                            qtyDraft = nextStr
                            syncTotalFromUnitAndQty(kcalPerUnitDraft, nextStr)
                        },
                        modifier = Modifier.size(36.dp).background(SurfaceElevated, RoundedCornerShape(8.dp))
                    ) {
                        Icon(Icons.Outlined.Remove, contentDescription = "Decrease qty", tint = TextPrimary, modifier = Modifier.size(16.dp))
                    }
                    OutlinedTextField(
                        value = qtyDraft,
                        onValueChange = {
                            qtyDraft = it
                            syncTotalFromUnitAndQty(kcalPerUnitDraft, it)
                        },
                        label = { Text("Qty") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(0.75f)
                    )
                    IconButton(
                        onClick = {
                            val next = qtyVal + 0.5
                            val nextStr = formatNum(next)
                            qtyDraft = nextStr
                            syncTotalFromUnitAndQty(kcalPerUnitDraft, nextStr)
                        },
                        modifier = Modifier.size(36.dp).background(SurfaceElevated, RoundedCornerShape(8.dp))
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Increase qty", tint = TextPrimary, modifier = Modifier.size(16.dp))
                    }
                    OutlinedTextField(
                        value = unitDraft,
                        onValueChange = { unitDraft = it },
                        label = { Text("Serving / Unit") },
                        singleLine = true,
                        modifier = Modifier.weight(1.35f)
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("0.5", "1", "2", "3", "4")) { q ->
                        AssistChip(
                            onClick = {
                                qtyDraft = q
                                syncTotalFromUnitAndQty(kcalPerUnitDraft, q)
                            },
                            label = { Text("${q}×", style = MaterialTheme.typography.labelSmall) },
                            border = BorderStroke(1.dp, BorderSubtle)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = kcalPerUnitDraft,
                        onValueChange = {
                            kcalPerUnitDraft = it
                            syncTotalFromUnitAndQty(it, qtyDraft)
                        },
                        label = { Text("kcal / unit") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = totalKcalDraft,
                        onValueChange = { totalKcalDraft = it },
                        label = { Text("Total kcal") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (foodNameDraft.isNotBlank()) {
                    Surface(
                        color = BgBlack.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${foodNameDraft} · ${finalTotalKcal} kcal (P ${formatNum(finalP)}g · C ${formatNum(finalC)}g · F ${formatNum(finalF)}g)",
                            style = MaterialTheme.typography.labelSmall,
                            color = AccentPrimary,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = notesDraft,
                    onValueChange = { notesDraft = it },
                    label = { Text("Notes (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = (foodNameDraft.isNotBlank() || searchQuery.isNotBlank()) && finalTotalKcal >= 0,
                onClick = {
                    val resolvedName = foodNameDraft.ifBlank { searchQuery.trim() }
                    onSave(
                        selectedCategory.label,
                        selectedType.label,
                        resolvedName,
                        qtyVal,
                        unitDraft.ifBlank { "serving" },
                        unitKcalVal,
                        finalTotalKcal,
                        finalP,
                        finalC,
                        finalF,
                        notesDraft
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary)
            ) {
                Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save to ${selectedCategory.label}", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}
