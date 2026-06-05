package com.therealprince.untildone.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.therealprince.untildone.data.Journey
import com.therealprince.untildone.data.SessionManager
import com.therealprince.untildone.ui.theme.Emerald500
import com.therealprince.untildone.ui.theme.UntilDoneTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateJourneySheet(
    isOpen: Boolean,
    onClose: () -> Unit,
    onCreate: (Journey) -> Unit,
    userId: Long,
    categories: List<String>,
    onAddCategory: (String) -> Unit,
    onDeleteCategory: (String) -> Unit,
    isDefaultCategory: (String) -> Boolean,
    units: List<String>,
    onAddUnit: (String) -> Unit,
    initialData: Journey? = null
) {
    if (!isOpen) return

    val colors = UntilDoneTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val isEditing = initialData != null

    var title by remember(isOpen, initialData) {
        mutableStateOf(initialData?.title ?: "")
    }
    var target by remember(isOpen, initialData) {
        mutableStateOf(initialData?.target?.toString() ?: "90")
    }
    var dailyTarget by remember(isOpen, initialData) {
        mutableStateOf(initialData?.dailyTarget?.toString() ?: "1")
    }
    var dailyMax by remember(isOpen, initialData) {
        mutableStateOf(initialData?.dailyMax?.toString() ?: "")
    }
    var unit by remember(isOpen, initialData) {
        mutableStateOf(
            initialData?.unit?.replaceFirstChar { it.uppercase() }
                ?: if (units.isNotEmpty()) units.last() else "sessions"
        )
    }
    var tag by remember(isOpen, initialData) {
        mutableStateOf(
            initialData?.tag
                ?: if (categories.isNotEmpty()) categories.first() else "SKILL"
        )
    }

    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }
    var showAddUnitDialog by remember { mutableStateOf(false) }
    var newUnitName by remember { mutableStateOf("") }
    var unitDropdownExpanded by remember { mutableStateOf(false) }

    // Add Category Dialog
    if (showAddCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showAddCategoryDialog = false },
            title = {
                Text("Add Category", color = colors.textPrimary)
            },
            text = {
                TextField(
                    value = newCategoryName,
                    onValueChange = { newCategoryName = it },
                    placeholder = { Text("e.g. CODING", color = colors.textTertiary) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp)),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = colors.inputBackground,
                        unfocusedContainerColor = colors.inputBackground,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        cursorColor = colors.textPrimary,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                    ),
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newCategoryName.isNotBlank()) {
                        val cat = newCategoryName.uppercase().trim()
                        onAddCategory(cat)
                        tag = cat
                        newCategoryName = ""
                        showAddCategoryDialog = false
                    }
                }) {
                    Text("Add", color = Emerald500)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    newCategoryName = ""
                    showAddCategoryDialog = false
                }) {
                    Text("Cancel", color = colors.textTertiary)
                }
            },
            containerColor = colors.elevatedSurface
        )
    }

    // Add Unit Dialog
    if (showAddUnitDialog) {
        AlertDialog(
            onDismissRequest = { showAddUnitDialog = false },
            title = {
                Text("Add Unit", color = colors.textPrimary)
            },
            text = {
                TextField(
                    value = newUnitName,
                    onValueChange = { newUnitName = it },
                    placeholder = { Text("e.g. chapters", color = colors.textTertiary) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp)),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = colors.inputBackground,
                        unfocusedContainerColor = colors.inputBackground,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        cursorColor = colors.textPrimary,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                    ),
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newUnitName.isNotBlank()) {
                        val u = newUnitName.lowercase().trim()
                        onAddUnit(u)
                        unit = u
                        newUnitName = ""
                        showAddUnitDialog = false
                    }
                }) {
                    Text("Add", color = Emerald500)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    newUnitName = ""
                    showAddUnitDialog = false
                }) {
                    Text("Cancel", color = colors.textTertiary)
                }
            },
            containerColor = colors.elevatedSurface
        )
    }

    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = sheetState,
        containerColor = colors.elevatedSurface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            Box(
                modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 40.dp, height = 6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(colors.textTertiary.copy(alpha = 0.3f))
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEditing) "Edit Mission" else "Start a Mission",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(colors.tagBackground)
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = colors.textTertiary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Goal input
            FormLabel(text = "GOAL")
            TextField(
                value = title,
                onValueChange = { title = it },
                placeholder = {
                    Text("e.g. Learn React Native", color = colors.textTertiary)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp)),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = colors.inputBackground,
                    unfocusedContainerColor = colors.inputBackground,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary,
                    cursorColor = colors.textPrimary,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Category tags with add/delete
            FormLabel(text = "CATEGORY")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categories.forEach { t ->
                    val isSelected = tag == t
                    val isDefault = isDefaultCategory(t)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .then(
                                if (isSelected) {
                                    Modifier.background(colors.buttonPrimary)
                                } else {
                                    Modifier.border(
                                        1.dp, colors.border, RoundedCornerShape(8.dp)
                                    )
                                }
                            )
                            .clickable { tag = t }
                            .padding(start = 12.dp, end = if (!isDefault) 6.dp else 12.dp, top = 6.dp, bottom = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = t,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = 1.sp,
                                    fontSize = 10.sp
                                ),
                                color = if (isSelected) colors.buttonPrimaryContent else colors.tagText
                            )
                            // Delete button for custom categories
                            if (!isDefault) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Delete $t",
                                    tint = if (isSelected) colors.buttonPrimaryContent.copy(alpha = 0.7f)
                                    else colors.textTertiary,
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clickable {
                                            onDeleteCategory(t)
                                            if (tag == t) {
                                                tag = categories.firstOrNull() ?: "SKILL"
                                            }
                                        }
                                )
                            }
                        }
                    }
                }

                // Add category button
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, colors.border.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .clickable { showAddCategoryDialog = true }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add Category",
                        tint = colors.textTertiary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Target & Unit
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Target
                Column(modifier = Modifier.weight(1f)) {
                    FormLabel(text = "TARGET")
                    TextField(
                        value = target,
                        onValueChange = { target = it.filter { c -> c.isDigit() } },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp)),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = colors.inputBackground,
                            unfocusedContainerColor = colors.inputBackground,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary,
                            cursorColor = colors.textPrimary,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                        ),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }

                // Unit Dropdown
                Column(modifier = Modifier.weight(1f)) {
                    FormLabel(text = "UNIT")
                    Box {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.inputBackground)
                                .clickable { unitDropdownExpanded = true }
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = unit,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = colors.textPrimary
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "Select unit",
                                    tint = colors.textTertiary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = unitDropdownExpanded,
                            onDismissRequest = { unitDropdownExpanded = false },
                            modifier = Modifier.background(colors.dropdownBackground)
                        ) {
                            units.forEach { u ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = u,
                                            color = if (u == unit) colors.textPrimary
                                            else colors.textSecondary,
                                            fontWeight = if (u == unit) FontWeight.Bold
                                            else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        unit = u
                                        unitDropdownExpanded = false
                                    }
                                )
                            }
                            HorizontalDivider(color = colors.border)
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = null,
                                            tint = Emerald500,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Add Custom",
                                            color = Emerald500,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                },
                                onClick = {
                                    unitDropdownExpanded = false
                                    showAddUnitDialog = true
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Daily Minimum & Maximum (side-by-side)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Daily Minimum
                Column(modifier = Modifier.weight(1f)) {
                    FormLabel(text = "DAILY MINIMUM")
                    TextField(
                        value = dailyTarget,
                        onValueChange = { dailyTarget = it.filter { c -> c.isDigit() } },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp)),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = colors.inputBackground,
                            unfocusedContainerColor = colors.inputBackground,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary,
                            cursorColor = colors.textPrimary,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                        ),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }

                // Daily Maximum
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 6.dp, start = 2.dp)
                    ) {
                        Text(
                            text = "DAILY MAXIMUM",
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 1.5.sp,
                                fontSize = 10.sp
                            ),
                            color = Emerald500
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        // Zap icon using Canvas
                        Box(modifier = Modifier.size(10.dp)) {
                            androidx.compose.foundation.Canvas(modifier = Modifier.size(10.dp)) {
                                val w = size.width
                                val h = size.height
                                val path = androidx.compose.ui.graphics.Path().apply {
                                    moveTo(w * 0.55f, 0f)
                                    lineTo(w * 0.2f, h * 0.55f)
                                    lineTo(w * 0.5f, h * 0.55f)
                                    lineTo(w * 0.45f, h)
                                    lineTo(w * 0.8f, h * 0.4f)
                                    lineTo(w * 0.5f, h * 0.4f)
                                    close()
                                }
                                drawPath(
                                    path = path,
                                    color = Emerald500
                                )
                            }
                        }
                    }
                    TextField(
                        value = dailyMax,
                        onValueChange = { dailyMax = it.filter { c -> c.isDigit() } },
                        placeholder = {
                            Text("Optional", color = colors.textTertiary)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp)),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = colors.inputBackground,
                            unfocusedContainerColor = colors.inputBackground,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary,
                            cursorColor = colors.textPrimary,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                        ),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Submit button
            val isEnabled = title.isNotBlank()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isEnabled) colors.buttonPrimary
                        else colors.textTertiary.copy(alpha = 0.3f)
                    )
                    .then(
                        if (isEnabled) Modifier.clickable {
                            val journeyData = if (isEditing && initialData != null) {
                                // Editing: preserve id, progress, todayCompleted, userId, createdAt
                                initialData.copy(
                                    title = title,
                                    tag = tag,
                                    target = target.toIntOrNull() ?: initialData.target,
                                    dailyTarget = dailyTarget.toIntOrNull() ?: initialData.dailyTarget,
                                    dailyMax = dailyMax.toIntOrNull(),
                                    unit = unit.lowercase()
                                )
                            } else {
                                // Creating new
                                Journey(
                                    userId = userId,
                                    title = title,
                                    tag = tag,
                                    progress = 0,
                                    target = target.toIntOrNull() ?: 90,
                                    dailyTarget = dailyTarget.toIntOrNull() ?: 1,
                                    dailyMax = dailyMax.toIntOrNull(),
                                    unit = unit.lowercase()
                                )
                            }
                            onCreate(journeyData)
                        } else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isEditing) "Save Changes" else "Commit to Mission",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isEnabled) colors.buttonPrimaryContent
                    else colors.textTertiary
                )
            }
        }
    }
}

@Composable
private fun FormLabel(text: String) {
    val colors = UntilDoneTheme.colors
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            letterSpacing = 1.5.sp,
            fontSize = 10.sp
        ),
        color = colors.textTertiary,
        modifier = Modifier.padding(bottom = 6.dp, start = 2.dp)
    )
}
