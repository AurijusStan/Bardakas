package com.project.bardakas.ui.pdf

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.project.bardakas.data.model.PdfField
import com.project.bardakas.data.model.PdfGroup
import com.project.bardakas.navigation.Screen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfFormScreen(
    partyId: String,
    documentId: String,
    navController: NavHostController,
    viewModel: PdfFormViewModel = viewModel(
        key = "$partyId-$documentId",
        factory = PdfFormViewModelFactory(partyId, documentId)
    )
) {
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val spellSlotMaxByLevel by viewModel.spellSlotMaxByLevel.collectAsStateWithLifecycle()
    val spellSlotSpentByLevel by viewModel.spellSlotSpentByLevel.collectAsStateWithLifecycle()
    val spellSlotHighestLevel by viewModel.spellSlotHighestLevel.collectAsStateWithLifecycle()
    val characterClass by viewModel.characterClass.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }

    val tabs = listOf(
        "General",
        "Abilities & Skills",
        "Combat",
        "Spells",
        "Equipment",
        "Features",
        "Companion",
        "Description",
        "Other"
    )

    var hasLoaded by remember { mutableStateOf(false) }

    LaunchedEffect(groups) {
        if (groups.isNotEmpty()) hasLoaded = true
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Character Sheet") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            navController.navigate(
                                Screen.FieldRemap.createRoute(partyId, documentId)
                            )
                        }
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = "Edit fields")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            ScrollableTabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title) }
                    )
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                if (!hasLoaded) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                } else if (groups.isEmpty()) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "No fields found in this PDF.",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Make sure the PDF has fillable form fields.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    when (selectedTab) {
                        0 -> GeneralTab(groups, characterClass, viewModel)
                        1 -> AbilitiesSkillsTab(groups, viewModel)
                        2 -> CombatTab(groups, spellSlotMaxByLevel, spellSlotSpentByLevel, spellSlotHighestLevel, viewModel)
                        3 -> SpellsTab(groups, spellSlotMaxByLevel, spellSlotSpentByLevel, spellSlotHighestLevel, viewModel)
                        4 -> EquipmentTab(groups, viewModel)
                        5 -> FeaturesTab(groups, viewModel)
                        6 -> CompanionTab(groups, viewModel)
                        7 -> DescriptionTab(groups, viewModel)
                        8 -> OtherTab(groups, viewModel)
                    }
                }

                error?.let {
                    Snackbar(
                        modifier = Modifier.align(Alignment.BottomCenter),
                        action = {
                            TextButton(onClick = { viewModel.clearError() }) {
                                Text("Dismiss")
                            }
                        }
                    ) {
                        Text(it)
                    }
                }
            }
        }
    }
}


fun PdfField.isPrimarySheetField(): Boolean =
    !id.endsWith("-Alt") &&
            !id.endsWith("-SK") &&
            type != "parent"

fun PdfField.isCheckboxLike(): Boolean {
    val lowerId = id.lowercase()
    val lowerLabel = label.lowercase()

    return type.equals("checkbox", ignoreCase = true) ||
            lowerId.contains("spell slot") ||
            lowerId.contains("success") ||
            lowerId.contains("fail") ||
            lowerId.contains("proficiency") ||
            lowerId.contains("expertise") ||
            lowerId.startsWith("front_save") ||
            lowerId.contains("armour") ||
            lowerId.contains("armor") ||
            lowerId.contains("shield") ||
            lowerLabel.contains("checkbox")
}

fun PdfField.isCheckedValue(): Boolean =
    value.equals("true", ignoreCase = true) ||
            value.equals("yes", ignoreCase = true) ||
            value.equals("/yes", ignoreCase = true) ||
            value.equals("on", ignoreCase = true) ||
            value == "1" ||
            value == "âœ“" ||
            value == "âœ”"

fun PdfField.checkboxUpdateValue(checked: Boolean): String {
    val oldValue = value.trim()

    return when {
        oldValue.equals("Yes", ignoreCase = true) ||
                oldValue.equals("/Yes", ignoreCase = true) ||
                oldValue.equals("Off", ignoreCase = true) ||
                oldValue.equals("/Off", ignoreCase = true) ->
            if (checked) "Yes" else "Off"

        oldValue.equals("On", ignoreCase = true) ->
            if (checked) "On" else "Off"

        else -> checked.toString()
    }
}

fun PdfField.cleanSheetLabel(): String =
    label
        .ifBlank { id }
        .removePrefix("Front_")
        .removePrefix("Back_")
        .removePrefix("Edit_")
        .removePrefix("SpellSheet1_")
        .removePrefix("SpellSheet 1_")
        .replace('_', ' ')
        .trim()

fun List<PdfGroup>.findPdfField(id: String): Pair<String, PdfField>? {
    forEach { group ->
        group.fields.find { it.id == id && it.isPrimarySheetField() }?.let {
            return group.id to it
        }
    }

    return null
}

fun List<PdfGroup>.findPdfFields(predicate: (PdfField) -> Boolean): List<Pair<String, PdfField>> =
    flatMap { group ->
        group.fields
            .filter { it.isPrimarySheetField() }
            .filter(predicate)
            .map { group.id to it }
    }

fun List<PdfGroup>.allPrimaryFields(): List<Pair<String, PdfField>> =
    findPdfFields { true }

data class SpellSlotField(
    val level: Int,
    val slotNumber: Int,
    val groupId: String,
    val field: PdfField
)

fun spellSlotLevelNumber(level: String): Int =
    when (level.lowercase()) {
        "1st" -> 1
        "2nd" -> 2
        "3rd" -> 3
        "4th" -> 4
        "5th" -> 5
        "6th" -> 6
        "7th" -> 7
        "8th" -> 8
        "9th" -> 9
        else -> 99
    }

fun List<PdfGroup>.spellSlotFieldsByLevel(): Map<Int, List<SpellSlotField>> {
    val slotRegex = Regex("""^(Front_|SpellSheet1_|SpellSheet 1_)Spell Slot (\d(?:st|nd|rd|th)) (\d+)$""")

    return allPrimaryFields()
        .mapNotNull { (groupId, field) ->
            val match = slotRegex.find(field.id) ?: return@mapNotNull null
            SpellSlotField(
                level = spellSlotLevelNumber(match.groupValues[2]),
                slotNumber = match.groupValues[3].toIntOrNull() ?: 0,
                groupId = groupId,
                field = field
            )
        }
        .filter { it.level in 1..9 }
        .sortedWith(compareBy({ it.level }, { it.slotNumber }, { it.field.id }))
        .groupBy { it.level }
}

fun List<PdfGroup>.fieldsByIds(ids: List<String>): List<Pair<String, PdfField>> =
    ids.mapNotNull { findPdfField(it) }

fun List<PdfGroup>.findFirstPdfField(ids: List<String>): Pair<String, PdfField>? =
    ids.firstNotNullOfOrNull { findPdfField(it) }

fun inferCharacterClass(groups: List<PdfGroup>): String {
    val allIdsAndValues = groups.allPrimaryFields()
        .joinToString(" ") { (_, field) -> "${field.id} ${field.value}" }
        .lowercase()

    fun hasTerm(term: String): Boolean =
        Regex("""(^|[^a-z])${Regex.escape(term.lowercase())}([^a-z]|$)""")
            .containsMatchIn(allIdsAndValues)

    return when {
        hasTerm("barbarian") || hasTerm("rage") -> "Barbarian"
        hasTerm("bard") || hasTerm("bardic inspiration") -> "Bard"
        hasTerm("cleric") || hasTerm("destroy undead") -> "Cleric"
        hasTerm("druid") || hasTerm("wild shape") -> "Druid"
        hasTerm("fighter") || hasTerm("action surge") -> "Fighter"
        hasTerm("paladin") || hasTerm("lay on hands") || hasTerm("sacred oath") -> "Paladin"
        hasTerm("ranger") || hasTerm("favored enemy") -> "Ranger"
        hasTerm("rogue") || hasTerm("sneak attack") -> "Rogue"
        hasTerm("sorcerer") || hasTerm("sorcery points") -> "Sorcerer"
        hasTerm("warlock") || hasTerm("pact boon") -> "Warlock"
        hasTerm("wizard") || hasTerm("arcane recovery") -> "Wizard"
        hasTerm("artificer") || hasTerm("infusion") -> "Artificer"
        hasTerm("monk") || hasTerm("ki") || hasTerm("monastic") -> "Monk"
        else -> ""
    }
}

fun classHitDie(className: String): String =
    when (className.lowercase()) {
        "barbarian" -> "d12"
        "fighter", "paladin", "ranger" -> "d10"
        "artificer", "bard", "cleric", "druid", "monk", "rogue", "warlock" -> "d8"
        "sorcerer", "wizard" -> "d6"
        else -> ""
    }

fun normalizeFieldName(text: String): String =
    text
        .removePrefix("Front_")
        .removePrefix("Back_")
        .removePrefix("Edit_")
        .removePrefix("SpellSheet1_")
        .removePrefix("SpellSheet 1_")
        .replace('_', ' ')
        .trim()


@Composable
fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(vertical = 8.dp)
    )
}

@Composable
fun SheetTextField(
    field: PdfField,
    groupId: String,
    viewModel: PdfFormViewModel,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    label: String = field.cleanSheetLabel()
) {
    OutlinedTextField(
        value = field.value,
        onValueChange = { viewModel.updateField(groupId, field.id, it) },
        label = { Text(label) },
        modifier = modifier,
        singleLine = singleLine,
        minLines = minLines
    )
}

@Composable
fun SheetCheckbox(
    field: PdfField,
    groupId: String,
    viewModel: PdfFormViewModel,
    label: String = field.cleanSheetLabel()
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(
            checked = field.isCheckedValue(),
            onCheckedChange = {
                viewModel.updateField(
                    groupId,
                    field.id,
                    field.checkboxUpdateValue(it)
                )
            }
        )
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun AutoField(
    field: PdfField,
    groupId: String,
    viewModel: PdfFormViewModel,
    modifier: Modifier = Modifier,
    label: String = field.cleanSheetLabel(),
    singleLine: Boolean = true,
    minLines: Int = 1
) {
    if (field.isCheckboxLike()) {
        SheetCheckbox(
            field = field,
            groupId = groupId,
            viewModel = viewModel,
            label = label
        )
    } else {
        SheetTextField(
            field = field,
            groupId = groupId,
            viewModel = viewModel,
            modifier = modifier,
            label = label,
            singleLine = singleLine,
            minLines = minLines
        )
    }
}


@Composable
fun CompactSpellSlots(
    spellSlotFields: Map<Int, List<SpellSlotField>>,
    spellSlotMaxByLevel: Map<Int, Int>,
    spellSlotSpentByLevel: Map<Int, Int>,
    spellSlotHighestLevel: Int?,
    viewModel: PdfFormViewModel
) {
    if (spellSlotFields.isEmpty()) return

    val availableLevels = spellSlotFields.keys.sorted()
    val lowestAvailableLevel = availableLevels.first()
    val highestAvailableLevel = availableLevels.last()
    val visibleHighestLevel = (spellSlotHighestLevel ?: highestAvailableLevel)
        .coerceIn(lowestAvailableLevel, highestAvailableLevel)
    val visibleLevels = availableLevels.filter { it <= visibleHighestLevel }

    SectionHeader("Spell Slots")

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            visibleLevels.forEach { level ->
                val slots = spellSlotFields[level].orEmpty()
                if (slots.isEmpty()) return@forEach

                val defaultMaxSlots = slots.size
                val maxSlots = (spellSlotMaxByLevel[level] ?: defaultMaxSlots).coerceIn(0, 99)
                val defaultSpentSlots = slots
                    .take(maxSlots.coerceAtMost(defaultMaxSlots))
                    .count { it.field.isCheckedValue() }
                val spentSlots = (spellSlotSpentByLevel[level] ?: defaultSpentSlots)
                    .coerceIn(0, maxSlots)
                val availableSlots = maxSlots - spentSlots
                val slotPairs = slots.map { it.groupId to it.field }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "L$level",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.width(28.dp)
                    )

                    SlotStepper(
                        label = "Max",
                        value = maxSlots,
                        minValue = 0,
                        maxValue = 99,
                        onValueChange = { newMax ->
                            viewModel.updateSpellSlotLevel(
                                level = level,
                                maxSlots = newMax,
                                spentSlots = spentSlots.coerceAtMost(newMax),
                                slotFields = slotPairs
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )

                    SlotStepper(
                        label = "Spent",
                        value = spentSlots,
                        minValue = 0,
                        maxValue = maxSlots,
                        onValueChange = { newSpent ->
                            viewModel.updateSpellSlotLevel(
                                level = level,
                                maxSlots = maxSlots,
                                spentSlots = newSpent,
                                slotFields = slotPairs
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )

                    Text(
                        "$availableSlots/$maxSlots",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(44.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        viewModel.updateSpellSlotHighestLevel(
                            (visibleHighestLevel + 1).coerceAtMost(highestAvailableLevel)
                        )
                    },
                    enabled = visibleHighestLevel < highestAvailableLevel,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Add Level")
                }

                OutlinedButton(
                    onClick = {
                        viewModel.updateSpellSlotHighestLevel(
                            (visibleHighestLevel - 1).coerceAtLeast(lowestAvailableLevel)
                        )
                    },
                    enabled = visibleHighestLevel > lowestAvailableLevel,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Remove, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Remove Level")
                }
            }
        }
    }
}

@Composable
fun SlotStepper(
    label: String,
    value: Int,
    minValue: Int,
    maxValue: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { onValueChange((value - 1).coerceAtLeast(minValue)) },
                enabled = value > minValue,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.Default.Remove, contentDescription = "Decrease $label")
            }

            Text(
                value.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(24.dp)
            )

            IconButton(
                onClick = { onValueChange((value + 1).coerceAtMost(maxValue)) },
                enabled = value < maxValue,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Increase $label")
            }
        }
    }
}

@Composable
fun GeneralTab(
    groups: List<PdfGroup>,
    characterClass: String,
    viewModel: PdfFormViewModel
) {
    fun find(id: String) = groups.findPdfField(id)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item { SectionHeader("Character Info") }
        item {
            find("Front_Character Name")?.let { (gId, field) ->
                SheetTextField(field, gId, viewModel, Modifier.fillMaxWidth())
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                find("Front_Race")?.let { (gId, field) ->
                    SheetTextField(field, gId, viewModel, Modifier.weight(1f))
                }
                find("Front_Background")?.let { (gId, field) ->
                    SheetTextField(field, gId, viewModel, Modifier.weight(1f))
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                find("Front_Level")?.let { (gId, field) ->
                    SheetTextField(field, gId, viewModel, Modifier.weight(1f))
                }
                find("Front_Alignment")?.let { (gId, field) ->
                    SheetTextField(field, gId, viewModel, Modifier.weight(1f))
                }
                find("Front_XP")?.let { (gId, field) ->
                    SheetTextField(field, gId, viewModel, Modifier.weight(1f))
                }
            }
        }
        item {
            val sheetClass = characterClass.ifBlank { inferCharacterClass(groups) }
            val hitDieValue = classHitDie(sheetClass)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                find("Front_Proficiency")?.let { (gId, field) ->
                    SheetTextField(
                        field = field,
                        groupId = gId,
                        viewModel = viewModel,
                        modifier = Modifier.weight(1f),
                        label = "Proficiency"
                    )
                }

                OutlinedTextField(
                    value = hitDieValue,
                    onValueChange = {},
                    label = { Text("Hit Die${if (sheetClass.isNotBlank()) " ($sheetClass)" else ""}") },
                    placeholder = { Text("Unknown") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    readOnly = true
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { viewModel.shortRest() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Short Rest")
                }

                Button(
                    onClick = { viewModel.longRest() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Long Rest")
                }
            }
        }
        item {
            find("Front_Languages")?.let { (gId, field) ->
                SheetTextField(field, gId, viewModel, Modifier.fillMaxWidth())
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                find("Front_Archetype")?.let { (gId, field) ->
                    SheetTextField(field, gId, viewModel, Modifier.weight(1f))
                }
                find("Front_Tools")?.let { (gId, field) ->
                    SheetTextField(field, gId, viewModel, Modifier.weight(1f))
                }
            }
        }

        item { SectionHeader("Vitals") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                find("Front_AC")?.let { (gId, field) ->
                    SheetTextField(field, gId, viewModel, Modifier.weight(1f))
                }
                find("Front_Initiative")?.let { (gId, field) ->
                    SheetTextField(field, gId, viewModel, Modifier.weight(1f))
                }
                find("Front_Speed")?.let { (gId, field) ->
                    SheetTextField(field, gId, viewModel, Modifier.weight(1f))
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                find("Front_Max HP")?.let { (gId, field) ->
                    SheetTextField(field, gId, viewModel, Modifier.weight(1f))
                }
                find("Front_Current HP")?.let { (gId, field) ->
                    SheetTextField(field, gId, viewModel, Modifier.weight(1f))
                }
                find("Front_Temp HP")?.let { (gId, field) ->
                    SheetTextField(field, gId, viewModel, Modifier.weight(1f))
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                find("Front_Used Hit Dice")?.let { (gId, field) ->
                    SheetTextField(field, gId, viewModel, Modifier.weight(1f))
                }
                find("Front_Total Hit Dice")?.let { (gId, field) ->
                    SheetTextField(field, gId, viewModel, Modifier.weight(1f))
                }
                find("Front_Spell Save")?.let { (gId, field) ->
                    SheetTextField(field, gId, viewModel, Modifier.weight(1f))
                }
            }
        }

        item { SectionHeader("Armour Proficiencies") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "Front_Light Armour",
                    "Front_Medium Armour",
                    "Front_Heavy Armour",
                    "Front_Shields"
                ).forEach { id ->
                    find(id)?.let { (gId, field) ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Checkbox(
                                checked = field.isCheckedValue(),
                                onCheckedChange = {
                                    viewModel.updateField(gId, field.id,
                                        field.checkboxUpdateValue(it))
                                }
                            )
                            Text(
                                field.cleanSheetLabel(),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }

        item { SectionHeader("Appearance") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Back_Age", "Back_Height", "Back_Weight").forEach { id ->
                    find(id)?.let { (gId, field) ->
                        SheetTextField(field, gId, viewModel, Modifier.weight(1f))
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Back_Eyes", "Back_Skin", "Back_Hair", "Back_Scars").forEach { id ->
                    find(id)?.let { (gId, field) ->
                        SheetTextField(field, gId, viewModel, Modifier.weight(1f))
                    }
                }
            }
        }
        find("Back_Distinguishing Marks")?.let { (gId, field) ->
            item {
                SheetTextField(field, gId, viewModel, Modifier.fillMaxWidth())
            }
        }
    }
}


@Composable
fun AbilitiesSkillsTab(groups: List<PdfGroup>, viewModel: PdfFormViewModel) {
    val abilities = listOf(
        Triple("Strength", "Front_Str Score", "Front_Str Mod"),
        Triple("Dexterity", "Front_Dex Score", "Front_Dex Mod"),
        Triple("Constitution", "Front_Con Score", "Front_Con Mod"),
        Triple("Intelligence", "Front_Int Score", "Front_Int Mod"),
        Triple("Wisdom", "Front_Wis Score", "Front_Wis Mod"),
        Triple("Charisma", "Front_Cha Score", "Front_Cha Mod")
    )

    val savingThrows = listOf(
        Triple("Strength", "Front_Save Str", "Front_Str Save Throw"),
        Triple("Dexterity", "Front_Save Dex", "Front_Dex Save Throw"),
        Triple("Constitution", "Front_Save Con", "Front_Con Save Throw"),
        Triple("Intelligence", "Front_Save Int", "Front_Int Save Throw"),
        Triple("Wisdom", "Front_Save Wis", "Front_Wis Save Throw"),
        Triple("Charisma", "Front_Save Cha", "Front_Cha Save Throw")
    )

    val skillsByAbility = listOf(
        "Strength" to listOf("Athletics"),
        "Dexterity" to listOf("Acrobatics", "Sleight of Hand", "Stealth"),
        "Intelligence" to listOf("Arcana", "History", "Investigation", "Nature", "Religion"),
        "Wisdom" to listOf("Animal Handling", "Insight", "Medicine", "Perception", "Survival"),
        "Charisma" to listOf("Deception", "Intimidation", "Performance", "Persuasion")
    )

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item { SectionHeader("Abilities") }
            abilities.forEach { (name, scoreId, modId) ->
                item {
                    val score = groups.findPdfField(scoreId)
                    val mod = groups.findPdfField(modId)
                    if (score != null || mod != null) {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    name.take(3).uppercase(),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.width(36.dp)
                                )
                                score?.let { (gId, field) ->
                                    SheetTextField(field, gId, viewModel,
                                        Modifier.weight(1f), label = "Score")
                                }
                                mod?.let { (gId, field) ->
                                    SheetTextField(field, gId, viewModel,
                                        Modifier.weight(1f), label = "Mod")
                                }
                            }
                        }
                    }
                }
            }

            item { SectionHeader("Saving Throws") }
            savingThrows.forEach { (name, profId, valueId) ->
                item {
                    val prof = groups.findPdfField(profId)
                    val value = groups.findPdfField(valueId)
                    if (prof != null || value != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            prof?.let { (gId, field) ->
                                Checkbox(
                                    checked = field.isCheckedValue(),
                                    onCheckedChange = {
                                        viewModel.updateField(gId, field.id,
                                            field.checkboxUpdateValue(it))
                                    },
                                    modifier = Modifier.size(24.dp)
                                )
                            } ?: Spacer(Modifier.size(24.dp))
                            value?.let { (gId, field) ->
                                OutlinedTextField(
                                    value = field.value,
                                    onValueChange = { viewModel.updateField(gId, field.id, it) },
                                    modifier = Modifier.width(56.dp),
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodySmall,
                                    label = {}
                                )
                            }
                            Text(name, style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            item { SectionHeader("Skills") }

            item {
                val passivePerc = groups.findPdfField("Front_Passive Perception")
                val passiveIns = groups.findPdfField("Front_Passive Insight")
                if (passivePerc != null || passiveIns != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        passivePerc?.let { (gId, field) ->
                            SheetTextField(field, gId, viewModel, Modifier.weight(1f))
                        }
                        passiveIns?.let { (gId, field) ->
                            SheetTextField(field, gId, viewModel, Modifier.weight(1f))
                        }
                    }
                }
            }

            skillsByAbility.forEach { (abilityName, skills) ->
                item {
                    Text(
                        abilityName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                    )
                }
                skills.forEach { skillName ->
                    item {
                        val expertise = groups.findPdfField("Front_Expertise $skillName")
                        val prof = groups.findPdfField("Front_Proficiency $skillName")
                        val value = groups.findPdfField("Front_Skill $skillName")
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            expertise?.let { (gId, field) ->
                                Checkbox(
                                    checked = field.isCheckedValue(),
                                    onCheckedChange = {
                                        viewModel.updateField(gId, field.id,
                                            field.checkboxUpdateValue(it))
                                    },
                                    modifier = Modifier.size(20.dp)
                                )
                            } ?: Spacer(Modifier.size(20.dp))
                            prof?.let { (gId, field) ->
                                Checkbox(
                                    checked = field.isCheckedValue(),
                                    onCheckedChange = {
                                        viewModel.updateField(gId, field.id,
                                            field.checkboxUpdateValue(it))
                                    },
                                    modifier = Modifier.size(20.dp)
                                )
                            } ?: Spacer(Modifier.size(20.dp))
                            value?.let { (gId, field) ->
                                OutlinedTextField(
                                    value = field.value,
                                    onValueChange = { viewModel.updateField(gId, field.id, it) },
                                    modifier = Modifier.width(52.dp),
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodySmall,
                                    label = {}
                                )
                            }
                            Text(
                                skillName,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}


@Composable
fun CombatTab(
    groups: List<PdfGroup>,
    spellSlotMaxByLevel: Map<Int, Int>,
    spellSlotSpentByLevel: Map<Int, Int>,
    spellSlotHighestLevel: Int?,
    viewModel: PdfFormViewModel
) {
    fun findField(id: String): Pair<String, PdfField>? = groups.findPdfField(id)

    val allPrimaryFields = groups.allPrimaryFields()

    val spellAtk = findField("Front_Spell Atk")
    val spellSaveOrDc = findField("Front_Spell Save") ?: findField("Front_Spell DC")

    val resourcePairs = allPrimaryFields.filter { (_, field) ->
        field.id.matches(Regex("""^Front_.* (Used|Total)$""")) &&
                !field.id.contains("Hit Dice", ignoreCase = true) &&
                !field.id.contains("Spell Slot", ignoreCase = true)
    }

    val resourceNames = resourcePairs
        .map { (_, field) ->
            field.id
                .removePrefix("Front_")
                .removeSuffix(" Used")
                .removeSuffix(" Total")
        }
        .distinct()
        .sorted()

    val resourceGridRows = (0..20).mapNotNull { row ->
        val used = allPrimaryFields
            .filter { (_, field) -> field.id.startsWith("Front_Resource Used.$row.") }
            .sortedBy { (_, field) -> field.id }

        val total = allPrimaryFields
            .filter { (_, field) -> field.id.startsWith("Front_Resource Total.$row.") }
            .sortedBy { (_, field) -> field.id }

        if (used.isNotEmpty() || total.isNotEmpty()) {
            Triple(row, used, total)
        } else {
            null
        }
    }

    val spellSlotFields = groups.spellSlotFieldsByLevel()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SectionHeader("Weapons") }

        (1..8).forEach { i ->
            val nameField = findField("Front_Weapon Name $i")
            val atkField = findField("Front_Weapon Atk Bonus $i")
            val dmgField = findField("Front_Weapon Damage $i")

            if (nameField != null || atkField != null || dmgField != null) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "Weapon $i",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                nameField?.let { (groupId, field) ->
                                    SheetTextField(
                                        field = field,
                                        groupId = groupId,
                                        viewModel = viewModel,
                                        modifier = Modifier.weight(2f),
                                        label = "Name"
                                    )
                                }

                                atkField?.let { (groupId, field) ->
                                    SheetTextField(
                                        field = field,
                                        groupId = groupId,
                                        viewModel = viewModel,
                                        modifier = Modifier.weight(1f),
                                        label = "Attack"
                                    )
                                }
                            }

                            dmgField?.let { (groupId, field) ->
                                SheetTextField(
                                    field = field,
                                    groupId = groupId,
                                    viewModel = viewModel,
                                    modifier = Modifier.fillMaxWidth(),
                                    label = "Damage / Type"
                                )
                            }
                        }
                    }
                }
            }
        }

        if (spellAtk != null || spellSaveOrDc != null) {
            item { SectionHeader("Spellcasting") }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    spellAtk?.let { (groupId, field) ->
                        SheetTextField(
                            field = field,
                            groupId = groupId,
                            viewModel = viewModel,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    spellSaveOrDc?.let { (groupId, field) ->
                        SheetTextField(
                            field = field,
                            groupId = groupId,
                            viewModel = viewModel,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (spellSlotFields.isNotEmpty()) {
            item {
                CompactSpellSlots(
                    spellSlotFields = spellSlotFields,
                    spellSlotMaxByLevel = spellSlotMaxByLevel,
                    spellSlotSpentByLevel = spellSlotSpentByLevel,
                    spellSlotHighestLevel = spellSlotHighestLevel,
                    viewModel = viewModel
                )
            }
        }

        if (resourceNames.isNotEmpty() || resourceGridRows.isNotEmpty()) {
            item { SectionHeader("Class Resources") }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        resourceNames.forEach { name ->
                            val used = resourcePairs.find { (_, field) ->
                                field.id == "Front_${name} Used"
                            }

                            val total = resourcePairs.find { (_, field) ->
                                field.id == "Front_${name} Total"
                            }

                            if (used != null || total != null) {
                                Text(
                                    name,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    used?.let { (groupId, field) ->
                                        SheetTextField(
                                            field = field,
                                            groupId = groupId,
                                            viewModel = viewModel,
                                            modifier = Modifier.weight(1f),
                                            label = "Used"
                                        )
                                    }

                                    total?.let { (groupId, field) ->
                                        SheetTextField(
                                            field = field,
                                            groupId = groupId,
                                            viewModel = viewModel,
                                            modifier = Modifier.weight(1f),
                                            label = "Total"
                                        )
                                    }
                                }
                            }
                        }

                        resourceGridRows.forEach { (rowIndex, usedFields, totalFields) ->
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        "Resource ${rowIndex + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )

                                    if (usedFields.isNotEmpty()) {
                                        Text(
                                            "Used",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )

                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            usedFields.forEach { (groupId, field) ->
                                                SheetTextField(
                                                    field = field,
                                                    groupId = groupId,
                                                    viewModel = viewModel,
                                                    modifier = Modifier.weight(1f),
                                                    label = ""
                                                )
                                            }
                                        }
                                    }

                                    if (totalFields.isNotEmpty()) {
                                        Text(
                                            "Total",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )

                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            totalFields.forEach { (groupId, field) ->
                                                SheetTextField(
                                                    field = field,
                                                    groupId = groupId,
                                                    viewModel = viewModel,
                                                    modifier = Modifier.weight(1f),
                                                    label = ""
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


@Composable
fun SpellsTab(
    groups: List<PdfGroup>,
    spellSlotMaxByLevel: Map<Int, Int>,
    spellSlotSpentByLevel: Map<Int, Int>,
    spellSlotHighestLevel: Int?,
    viewModel: PdfFormViewModel
) {
    data class SpellFieldSet(
        val index: Int,
        val name: Pair<String, PdfField>?,
        val level: Pair<String, PdfField>?,
        val prepared: Pair<String, PdfField>?,
        val school: Pair<String, PdfField>?,
        val range: Pair<String, PdfField>?,
        val casting: Pair<String, PdfField>?,
        val duration: Pair<String, PdfField>?,
        val effect: Pair<String, PdfField>?
    )

    val allPrimaryFields = groups.allPrimaryFields()

    fun exact(id: String): Pair<String, PdfField>? =
        allPrimaryFields.find { (_, field) -> field.id == id }

    fun padded(index: Int): String =
        index.toString().padStart(2, '0')

    val spellAtk = groups.findFirstPdfField(
        listOf(
            "Front_Spell Atk",
            "SpellSheet1_Spell Atk",
            "SpellSheet 1_Spell Atk"
        )
    )

    val spellSaveOrDc = groups.findFirstPdfField(
        listOf(
            "Front_Spell DC",
            "Front_Spell Save",
            "SpellSheet1_Spell DC",
            "SpellSheet1_Spell Save",
            "SpellSheet 1_Spell DC",
            "SpellSheet 1_Spell Save"
        )
    )

    val spellSlotFields = groups.spellSlotFieldsByLevel()

    val frontIndexes = allPrimaryFields
        .mapNotNull { (_, field) ->
            Regex("""^Front_Spell Name (\d+)$""")
                .find(field.id)
                ?.groupValues
                ?.get(1)
                ?.toIntOrNull()
        }
        .distinct()

    val gridIndexes = allPrimaryFields
        .mapNotNull { (_, field) ->
            Regex("""^SpellSheet1_Spell Name(?:\.(\d+)\.(\d+)| (\d+))$""")
                .find(field.id)
                ?.let { match ->
                    if (match.groupValues[3].isNotBlank()) {
                        match.groupValues[3].toIntOrNull()
                    } else {
                        val row = match.groupValues[1].toIntOrNull() ?: return@let null
                        val col = match.groupValues[2].toIntOrNull() ?: return@let null
                        row * 3 + col + 1
                    }
                }
        }
        .distinct()

    val preparedIndexes = allPrimaryFields
        .mapNotNull { (_, field) ->
            Regex("""^(Front_Prepared|Front_Spell Prepared|SpellSheet1_Prepared|SpellSheet 1_Prepared) (\d+)$""")
                .find(field.id)
                ?.groupValues
                ?.get(2)
                ?.toIntOrNull()
        }
        .distinct()

    val allIndexes = (frontIndexes + gridIndexes + preparedIndexes)
        .distinct()
        .sorted()

    val spells = allIndexes.mapNotNull { index ->
        val row = (index - 1) / 3
        val col = (index - 1) % 3
        val indexPadded = padded(index)

        val name = exact("Front_Spell Name $index")
            ?: exact("SpellSheet1_Spell Name.$row.$col")
            ?: exact("SpellSheet1_Spell Name $index")
            ?: exact("SpellSheet1_Spell Name $indexPadded")

        val level = exact("Front_Spell Level $index")
            ?: exact("SpellSheet 1_Spells Level.$row.$col")
            ?: exact("SpellSheet 1_Spells Level $index")
            ?: exact("SpellSheet 1_Spells Level $indexPadded")
            ?: exact("SpellSheet1_Spells Level.$row.$col")
            ?: exact("SpellSheet1_Spells Level $index")
            ?: exact("SpellSheet1_Spells Level $indexPadded")

        val prepared = exact("Front_Prepared $index")
            ?: exact("Front_Spell Prepared $index")
            ?: exact("SpellSheet1_Prepared $index")
            ?: exact("SpellSheet1_Prepared $indexPadded")
            ?: exact("SpellSheet 1_Prepared $index")
            ?: exact("SpellSheet 1_Prepared $indexPadded")

        val school = exact("SpellSheet1_Spell School.$row.$col")
            ?: exact("SpellSheet1_Spell School $index")
            ?: exact("SpellSheet1_Spell School $indexPadded")

        val range = exact("SpellSheet1_Range.$row.$col")
            ?: exact("SpellSheet1_Range $index")
            ?: exact("SpellSheet1_Range $indexPadded")

        val casting = exact("SpellSheet1_Casting Time.$row.$col")
            ?: exact("SpellSheet1_Casting Time $index")
            ?: exact("SpellSheet1_Casting Time $indexPadded")

        val duration = exact("SpellSheet1_Duration.$row.$col")
            ?: exact("SpellSheet1_Duration $index")
            ?: exact("SpellSheet1_Duration $indexPadded")

        val effect = exact("SpellSheet1_Spell Effect.$row.$col")
            ?: exact("SpellSheet1_Spell Effect $index")
            ?: exact("SpellSheet1_Spell Effect $indexPadded")

        if (
            name != null ||
            level != null ||
            prepared != null ||
            school != null ||
            range != null ||
            casting != null ||
            duration != null ||
            effect != null
        ) {
            SpellFieldSet(
                index = index,
                name = name,
                level = level,
                prepared = prepared,
                school = school,
                range = range,
                casting = casting,
                duration = duration,
                effect = effect
            )
        } else {
            null
        }
    }

    val orphanSpellFields = allPrimaryFields
        .filter { (_, field) ->
            field.id.contains("Spell", ignoreCase = true) &&
                    !field.id.contains("Spell Slot", ignoreCase = true) &&
                    field.id != spellAtk?.second?.id &&
                    field.id != spellSaveOrDc?.second?.id &&
                    spells.none { spell ->
                        listOf(
                            spell.name,
                            spell.level,
                            spell.prepared,
                            spell.school,
                            spell.range,
                            spell.casting,
                            spell.duration,
                            spell.effect
                        ).any { it?.second?.id == field.id }
                    }
        }
        .sortedBy { (_, field) -> field.id }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (spellAtk != null || spellSaveOrDc != null) {
            item { SectionHeader("Spellcasting") }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        spellAtk?.let { (groupId, field) ->
                            SheetTextField(
                                field = field,
                                groupId = groupId,
                                viewModel = viewModel,
                                modifier = Modifier.weight(1f),
                                label = "Spell Attack Bonus"
                            )
                        }

                        spellSaveOrDc?.let { (groupId, field) ->
                            SheetTextField(
                                field = field,
                                groupId = groupId,
                                viewModel = viewModel,
                                modifier = Modifier.weight(1f),
                                label = "Spell Save DC"
                            )
                        }
                    }
                }
            }
        }

        if (spellSlotFields.isNotEmpty()) {
            item {
                CompactSpellSlots(
                    spellSlotFields = spellSlotFields,
                    spellSlotMaxByLevel = spellSlotMaxByLevel,
                    spellSlotSpentByLevel = spellSlotSpentByLevel,
                    spellSlotHighestLevel = spellSlotHighestLevel,
                    viewModel = viewModel
                )
            }
        }

        item { SectionHeader("Prepared Spells") }

        if (spells.isEmpty()) {
            item {
                Text(
                    "No prepared spell list fields found.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        items(spells) { spell ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Spell ${spell.index}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        spell.prepared?.let { (groupId, field) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Checkbox(
                                    checked = field.isCheckedValue(),
                                    onCheckedChange = {
                                        viewModel.updateField(
                                            groupId,
                                            field.id,
                                            field.checkboxUpdateValue(it)
                                        )
                                    }
                                )

                                Text(
                                    "Prepared",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }

                        spell.name?.let { (groupId, field) ->
                            SheetTextField(
                                field = field,
                                groupId = groupId,
                                viewModel = viewModel,
                                modifier = Modifier.weight(2f),
                                label = "Name"
                            )
                        }

                        spell.level?.let { (groupId, field) ->
                            SheetTextField(
                                field = field,
                                groupId = groupId,
                                viewModel = viewModel,
                                modifier = Modifier.weight(1f),
                                label = "Level"
                            )
                        }
                    }

                    val details = listOf(
                        "School" to spell.school,
                        "Range" to spell.range,
                        "Cast Time" to spell.casting,
                        "Duration" to spell.duration
                    ).filter { it.second != null }

                    if (details.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            details.forEach { (label, pair) ->
                                pair?.let { (groupId, field) ->
                                    SheetTextField(
                                        field = field,
                                        groupId = groupId,
                                        viewModel = viewModel,
                                        modifier = Modifier.weight(1f),
                                        label = label
                                    )
                                }
                            }
                        }
                    }

                    spell.effect?.let { (groupId, field) ->
                        SheetTextField(
                            field = field,
                            groupId = groupId,
                            viewModel = viewModel,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 80.dp),
                            singleLine = false,
                            minLines = 3,
                            label = "Effect"
                        )
                    }
                }
            }
        }

        if (orphanSpellFields.isNotEmpty()) {
            item { SectionHeader("Other Spell Fields") }

            items(orphanSpellFields) { (groupId, field) ->
                AutoField(
                    field = field,
                    groupId = groupId,
                    viewModel = viewModel,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = false,
                    minLines = 2
                )
            }
        }
    }
}


@Composable
fun EquipmentTab(groups: List<PdfGroup>, viewModel: PdfFormViewModel) {
    val equipmentFields = groups.allPrimaryFields()
        .filter { (_, field) ->
            val id = field.id
            id.startsWith("Back_Equipment") ||
                    id.startsWith("Back_Backpack") ||
                    id.startsWith("Back_Storage") ||
                    id.startsWith("Back_Magic") ||
                    id.startsWith("Back_CP") ||
                    id.startsWith("Back_SP") ||
                    id.startsWith("Back_EP") ||
                    id.startsWith("Back_GP") ||
                    id.startsWith("Back_PP") ||
                    id.contains("Equipment", ignoreCase = true) ||
                    id.contains("Backpack", ignoreCase = true) ||
                    id.contains("Storage", ignoreCase = true) ||
                    id.contains("Magic Item", ignoreCase = true) ||
                    id.contains("Attun", ignoreCase = true)
        }
        .sortedBy { (_, field) -> field.id }

    val proficiencyFields = groups.fieldsByIds(
        listOf(
            "Front_Light Armour",
            "Front_Medium Armour",
            "Front_Heavy Armour",
            "Front_Shields",
            "Front_Simple Weapons",
            "Front_Martial Weapons",
            "Front_Tools"
        )
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (proficiencyFields.isNotEmpty()) {
            item { SectionHeader("Proficiencies") }

            items(proficiencyFields) { (groupId, field) ->
                AutoField(
                    field = field,
                    groupId = groupId,
                    viewModel = viewModel,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item { SectionHeader("Equipment") }

        if (equipmentFields.isEmpty()) {
            item {
                Text(
                    "No equipment fields found.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        items(equipmentFields) { (groupId, field) ->
            AutoField(
                field = field,
                groupId = groupId,
                viewModel = viewModel,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp),
                singleLine = false,
                minLines = 2
            )
        }
    }
}


@Composable
fun FeaturesTab(groups: List<PdfGroup>, viewModel: PdfFormViewModel) {
    val allPrimaryFields = groups.allPrimaryFields()

    fun featureSortKey(field: PdfField): Int =
        Regex("""(\d+)""")
            .find(field.id)
            ?.groupValues
            ?.get(1)
            ?.toIntOrNull() ?: 999

    fun isDeathSaveField(field: PdfField): Boolean =
        field.id.contains("Success", ignoreCase = true) ||
                field.id.contains("Fail", ignoreCase = true)

    fun isClassFeatureField(field: PdfField): Boolean {
        val id = field.id

        if (!id.startsWith("Front_")) return false

        val ignored = listOf(
            "Spell Slot",
            "Spell Name",
            "Spell Level",
            "Weapon",
            "Skill",
            "Save Throw",
            "Resource",
            "Used",
            "Total",
            "Hit Dice",
            "Character Name",
            "Race",
            "Background",
            "Alignment",
            "Level",
            "XP",
            "AC",
            "Speed",
            "Initiative",
            "HP",
            "Passive",
            "Proficiency Acrobatics",
            "Proficiency Athletics",
            "Proficiency Arcana",
            "Proficiency History",
            "Proficiency Investigation",
            "Proficiency Nature",
            "Proficiency Religion",
            "Proficiency Animal",
            "Proficiency Insight",
            "Proficiency Medicine",
            "Proficiency Perception",
            "Proficiency Survival",
            "Proficiency Deception",
            "Proficiency Intimidation",
            "Proficiency Performance",
            "Proficiency Persuasion",
            "Languages",
            "Tools"
        )

        if (ignored.any { id.contains(it, ignoreCase = true) }) return false

        val keywords = listOf(
            "Feature",
            "Tradition",
            "Oath",
            "Fighting Style",
            "Racial Traits",
            "Archetype",
            "Rage",
            "Sneak Attack",
            "Wild Shape",
            "Channel Divinity",
            "Eldritch",
            "Invocation",
            "Infusion",
            "Metamagic",
            "Pact Boon",
            "Favored",
            "Natural Explorer",
            "Divine Smite",
            "Divine Health",
            "Aura",
            "Cleansing Touch",
            "Unarmoured",
            "Unarmored",
            "Martial Arts",
            "Ki",
            "Deflect",
            "Slow Fall",
            "Extra Attack",
            "Evasion",
            "Stillness",
            "Purity",
            "Tongue",
            "Timeless",
            "Lay on Hands",
            "Divine Sense",
            "Second Wind",
            "Action Surge",
            "Bardic Inspiration",
            "Font of Magic",
            "Sorcery",
            "Arcane Recovery",
            "Roguish",
            "Primal",
            "Hunter",
            "Feral",
            "Reckless",
            "Brutal",
            "Indomitable",
            "Destroy Undead",
            "Divine Intervention"
        )

        return keywords.any { id.contains(it, ignoreCase = true) }
    }

    val deathSuccessFields = allPrimaryFields
        .filter { (_, field) -> field.id.contains("Success", ignoreCase = true) }
        .sortedBy { (_, field) -> field.id }

    val deathFailFields = allPrimaryFields
        .filter { (_, field) -> field.id.contains("Fail", ignoreCase = true) }
        .sortedBy { (_, field) -> field.id }

    val generalFields = groups.fieldsByIds(
        listOf(
            "Front_Proficiency",
            "Front_Inspiration",
            "Front_Racial Traits",
            "Front_Archetype",
            "Front_Fighting Style"
        )
    )

    val classFeatureFields = allPrimaryFields
        .filter { (_, field) ->
            isClassFeatureField(field) && !isDeathSaveField(field)
        }
        .distinctBy { (_, field) -> field.id }
        .sortedWith(
            compareBy(
                { (_, field) -> featureSortKey(field) },
                { (_, field) -> field.cleanSheetLabel() }
            )
        )

    val backAdditional = groups.findPdfField("Back_Additional Features & Traits")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (deathSuccessFields.isNotEmpty() || deathFailFields.isNotEmpty()) {
            item { SectionHeader("Death Saves") }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Successes", style = MaterialTheme.typography.labelSmall)

                        Row {
                            deathSuccessFields.forEach { (groupId, field) ->
                                Checkbox(
                                    checked = field.isCheckedValue(),
                                    onCheckedChange = {
                                        viewModel.updateField(
                                            groupId,
                                            field.id,
                                            field.checkboxUpdateValue(it)
                                        )
                                    }
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text("Failures", style = MaterialTheme.typography.labelSmall)

                        Row {
                            deathFailFields.forEach { (groupId, field) ->
                                Checkbox(
                                    checked = field.isCheckedValue(),
                                    onCheckedChange = {
                                        viewModel.updateField(
                                            groupId,
                                            field.id,
                                            field.checkboxUpdateValue(it)
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (generalFields.isNotEmpty()) {
            item { SectionHeader("General") }

            items(generalFields) { (groupId, field) ->
                AutoField(
                    field = field,
                    groupId = groupId,
                    viewModel = viewModel,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = false,
                    minLines = 2
                )
            }
        }

        item { SectionHeader("Class Features") }

        if (classFeatureFields.isEmpty()) {
            item {
                Text(
                    "No class feature fields found.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        items(classFeatureFields) { (groupId, field) ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        field.cleanSheetLabel(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )

                    AutoField(
                        field = field,
                        groupId = groupId,
                        viewModel = viewModel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 70.dp),
                        singleLine = false,
                        minLines = 3,
                        label = ""
                    )
                }
            }
        }

        if (backAdditional != null) {
            item { SectionHeader("Additional Features & Feats") }

            item {
                val (groupId, field) = backAdditional

                SheetTextField(
                    field = field,
                    groupId = groupId,
                    viewModel = viewModel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp),
                    singleLine = false,
                    minLines = 5,
                    label = "Additional Features & Feats"
                )
            }
        }
    }
}


@Composable
fun CompanionTab(groups: List<PdfGroup>, viewModel: PdfFormViewModel) {
    val companionFields = groups.allPrimaryFields()
        .filter { (_, field) ->
            field.id.contains("Companion", ignoreCase = true) ||
                    field.id.contains("Sidekick", ignoreCase = true) ||
                    field.label.contains("Companion", ignoreCase = true) ||
                    field.label.contains("Sidekick", ignoreCase = true)
        }
        .sortedBy { (_, field) -> field.id }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item { SectionHeader("Companion") }

        if (companionFields.isEmpty()) {
            item {
                Text(
                    "No companion fields found.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        items(companionFields) { (groupId, field) ->
            AutoField(
                field = field,
                groupId = groupId,
                viewModel = viewModel,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp),
                singleLine = false,
                minLines = 2
            )
        }
    }
}


@Composable
fun DescriptionTab(groups: List<PdfGroup>, viewModel: PdfFormViewModel) {
    val descriptionFields = groups.fieldsByIds(
        listOf(
            "Back_Personality Traits",
            "Back_Ideals",
            "Back_Bonds",
            "Back_Flaws",
            "Back_Background",
            "Back_Allies",
            "Back_Enemies",
            "Back_Character Appearance"
        )
    )

    val additionalDescriptionFields = groups.allPrimaryFields()
        .filter { (_, field) ->
            field.id.startsWith("Back_") &&
                    descriptionFields.none { it.second.id == field.id } &&
                    (
                            field.id.contains("Personality", ignoreCase = true) ||
                                    field.id.contains("Ideals", ignoreCase = true) ||
                                    field.id.contains("Bonds", ignoreCase = true) ||
                                    field.id.contains("Flaws", ignoreCase = true) ||
                                    field.id.contains("Background", ignoreCase = true) ||
                                    field.id.contains("Allies", ignoreCase = true) ||
                                    field.id.contains("Enemies", ignoreCase = true) ||
                                    field.id.contains("Appearance", ignoreCase = true)
                            )
        }
        .sortedBy { (_, field) -> field.id }

    val allDescriptionFields = (descriptionFields + additionalDescriptionFields)
        .distinctBy { it.second.id }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item { SectionHeader("Description") }

        if (allDescriptionFields.isEmpty()) {
            item {
                Text(
                    "No description fields found.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        items(allDescriptionFields) { (groupId, field) ->
            SheetTextField(
                field = field,
                groupId = groupId,
                viewModel = viewModel,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 90.dp),
                singleLine = false,
                minLines = 3
            )
        }
    }
}


@Composable
fun OtherTab(groups: List<PdfGroup>, viewModel: PdfFormViewModel) {
    val knownPrefixes = listOf(
        "Front_Character Name",
        "Back_Character Name",
        "Front_Race",
        "Front_Background",
        "Front_Alignment",
        "Front_Level",
        "Front_XP",
        "Front_AC",
        "Front_Initiative",
        "Front_Speed",
        "Front_Max HP",
        "Front_Current HP",
        "Front_Temp HP",
        "Front_Used Hit Dice",
        "Front_Total Hit Dice",
        "Front_Str",
        "Front_Dex",
        "Front_Con",
        "Front_Int",
        "Front_Wis",
        "Front_Cha",
        "Front_Save",
        "Front_Skill",
        "Front_Proficiency",
        "Front_Expertise",
        "Front_Weapon",
        "Front_Spell",
        "SpellSheet1_",
        "SpellSheet 1_",
        "Back_Age",
        "Back_Height",
        "Back_Weight",
        "Back_Distinguishing",
        "Back_Eyes",
        "Back_Skin",
        "Back_Hair",
        "Back_Scars",
        "Back_Personality",
        "Back_Ideals",
        "Back_Bonds",
        "Back_Flaws",
        "Back_Background",
        "Back_Allies",
        "Back_Enemies",
        "Back_Additional",
        "Back_Equipment",
        "Back_Backpack",
        "Back_Storage",
        "Back_Magic"
    )

    val otherFields = groups.allPrimaryFields()
        .filter { (_, field) ->
            knownPrefixes.none { prefix -> field.id.startsWith(prefix) } &&
                    !field.id.contains("Companion", ignoreCase = true) &&
                    !field.id.contains("Sidekick", ignoreCase = true)
        }
        .sortedBy { (_, field) -> field.id }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item { SectionHeader("Other Fields") }

        if (otherFields.isEmpty()) {
            item {
                Text(
                    "No extra fields found.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        items(otherFields) { (groupId, field) ->
            AutoField(
                field = field,
                groupId = groupId,
                viewModel = viewModel,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp),
                singleLine = false,
                minLines = 2
            )
        }
    }
}
