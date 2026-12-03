package com.ironlog.notebook.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import android.widget.Toast
import com.ironlog.notebook.MainViewModel
import com.ironlog.notebook.data.CalorieCalculator
import com.ironlog.notebook.data.MealCategory
import com.ironlog.notebook.ui.theme.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun FoodScreen(
    vm: MainViewModel,
    onOpenLogCardio: () -> Unit = {}
) {
    val context = LocalContext.current
    val selectedDateIso by vm.selectedDate.collectAsState()
    val allSessions by vm.allSessions.collectAsState()
    val allCardio by vm.allCardio.collectAsState()
    val userProfile by vm.userProfile.collectAsState()
    val todaySteps by vm.todaySteps.collectAsState()
    val allDailySteps by vm.allDailySteps.collectAsState()
    val allFood by vm.allFood.collectAsState()

    val todayIso = remember { LocalDate.now().toString() }
    val sessionsForDate = remember(allSessions, selectedDateIso) {
        allSessions.filter { it.session.dateIso == selectedDateIso }.sortedBy { it.session.createdAt }
    }
    val cardioForDate = remember(allCardio, selectedDateIso) {
        allCardio.filter { it.dateIso == selectedDateIso }.sortedBy { it.createdAt }
    }
    val foodForDate = remember(allFood, selectedDateIso) {
        allFood.filter { it.dateIso == selectedDateIso }.sortedBy { it.createdAt }
    }
    val stepsForDate = remember(todaySteps, allDailySteps, selectedDateIso, todayIso) {
        if (selectedDateIso == todayIso) todaySteps?.steps ?: 0
        else allDailySteps.firstOrNull { it.dateIso == selectedDateIso }?.steps ?: 0
    }
    val dailySummary = remember(
        selectedDateIso, userProfile, sessionsForDate, cardioForDate, stepsForDate, foodForDate
    ) {
        CalorieCalculator.buildDailySummary(
            dateIso = selectedDateIso,
            profile = userProfile,
            sessionsForDate = sessionsForDate,
            cardioForDate = cardioForDate,
            dailySteps = stepsForDate,
            foodForDate = foodForDate
        )
    }

    var addFoodCategory by remember { mutableStateOf<MealCategory?>(null) }

    val formattedDate = remember(selectedDateIso) {
        try {
            LocalDate.parse(selectedDateIso).format(DateTimeFormatter.ofPattern("EEE, dd MMM yyyy"))
        } catch (e: Exception) {
            selectedDateIso
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("FOOD & CALORIE LOG", style = MaterialTheme.typography.labelMedium, color = AccentPrimary)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = {
                            val prev = runCatching { LocalDate.parse(selectedDateIso).minusDays(1).toString() }
                                .getOrDefault(todayIso)
                            vm.selectDate(prev)
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous Day", tint = TextSecondary)
                    }
                    Text(
                        text = if (selectedDateIso == todayIso) "Today · $formattedDate" else formattedDate,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (selectedDateIso == todayIso) TextPrimary else AccentOchre,
                        fontWeight = FontWeight.SemiBold
                    )
                    IconButton(
                        onClick = {
                            val next = runCatching { LocalDate.parse(selectedDateIso).plusDays(1).toString() }
                                .getOrDefault(todayIso)
                            vm.selectDate(next)
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Outlined.ChevronRight, contentDescription = "Next Day", tint = TextSecondary)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (selectedDateIso != todayIso) {
                    OutlinedButton(
                        onClick = { vm.selectDate(todayIso) },
                        border = BorderStroke(1.dp, BorderSubtle),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text("Today", color = TextPrimary, style = MaterialTheme.typography.labelSmall)
                    }
                }
                Button(
                    onClick = { addFoodCategory = MealCategory.BREAKFAST },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Food", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item {
                DailyCalorieSummaryBanner(
                    summary = dailySummary,
                    dailyCalorieGoal = userProfile?.dailyCalorieGoal ?: 0,
                    onAddFood = { addFoodCategory = MealCategory.BREAKFAST },
                    onLogCardio = onOpenLogCardio
                )
            }

            item {
                FoodLogSectionCard(
                    foodForDate = foodForDate,
                    onAddFoodForCategory = { cat -> addFoodCategory = cat },
                    onDeleteFood = { entry ->
                        vm.deleteFoodEntry(entry)
                        Toast.makeText(context, "Removed ${entry.foodName}", Toast.LENGTH_SHORT).show()
                    },
                    onSaveFoodLog = {
                        Toast.makeText(
                            context,
                            "Food log saved (${dailySummary.totalFoodIntake} kcal)",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )
            }

            // Helpful reminder of user's saved Simple Diet Plan from Profile if filled
            userProfile?.let { prof ->
                val hasPlan = listOf(prof.breakfastPlan, prof.lunchPlan, prof.snackPlan, prof.dinnerPlan)
                    .any { it.isNotBlank() }
                if (hasPlan) {
                    item {
                        Surface(
                            color = SurfaceDark,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Outlined.Restaurant, contentDescription = null, tint = AccentOchre, modifier = Modifier.size(16.dp))
                                    Text("MY DIET PLAN REFERENCE", style = MaterialTheme.typography.labelMedium, color = AccentOchre)
                                }
                                if (prof.breakfastPlan.isNotBlank()) {
                                    Text("Breakfast: ${prof.breakfastPlan}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                if (prof.lunchPlan.isNotBlank()) {
                                    Text("Lunch: ${prof.lunchPlan}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                if (prof.snackPlan.isNotBlank()) {
                                    Text("Snack: ${prof.snackPlan}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                if (prof.dinnerPlan.isNotBlank()) {
                                    Text("Dinner: ${prof.dinnerPlan}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    addFoodCategory?.let { initCategory ->
        AddFoodDialog(
            initialCategory = initCategory,
            onDismiss = { addFoodCategory = null },
            onSave = { mealCategory, foodType, foodName, quantity, unitLabel, caloriesPerUnit, totalCalories, proteinG, carbsG, fatG, notes ->
                vm.addFoodEntry(
                    dateIso = selectedDateIso,
                    mealCategory = mealCategory,
                    foodType = foodType,
                    foodName = foodName,
                    quantity = quantity,
                    unitLabel = unitLabel,
                    caloriesPerUnit = caloriesPerUnit,
                    totalCalories = totalCalories,
                    proteinG = proteinG,
                    carbsG = carbsG,
                    fatG = fatG,
                    notes = notes
                )
                Toast.makeText(
                    context,
                    "Saved $foodName to $mealCategory ($totalCalories kcal)",
                    Toast.LENGTH_SHORT
                ).show()
                addFoodCategory = null
            }
        )
    }
}
