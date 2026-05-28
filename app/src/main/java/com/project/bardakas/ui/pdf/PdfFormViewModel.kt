package com.project.bardakas.ui.pdf

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.project.bardakas.data.model.PdfField
import com.project.bardakas.data.model.PdfGroup
import com.project.bardakas.data.repository.PdfRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class PdfFormViewModel(
    private val partyId: String,
    private val documentId: String,
    private val repo: PdfRepository = PdfRepository()
) : ViewModel() {

    private val _groups = MutableStateFlow<List<PdfGroup>>(emptyList())
    val groups: StateFlow<List<PdfGroup>> = _groups

    private val _spellSlotMaxByLevel = MutableStateFlow<Map<Int, Int>>(emptyMap())
    val spellSlotMaxByLevel: StateFlow<Map<Int, Int>> = _spellSlotMaxByLevel

    private val _spellSlotSpentByLevel = MutableStateFlow<Map<Int, Int>>(emptyMap())
    val spellSlotSpentByLevel: StateFlow<Map<Int, Int>> = _spellSlotSpentByLevel

    private val _spellSlotHighestLevel = MutableStateFlow<Int?>(null)
    val spellSlotHighestLevel: StateFlow<Int?> = _spellSlotHighestLevel

    private val _characterClass = MutableStateFlow("")
    val characterClass: StateFlow<String> = _characterClass

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    init {
        viewModelScope.launch {
            repo.getPdfGroups(partyId, documentId)
                .catch { _error.value = it.message }
                .collect { _groups.value = it }
        }

        viewModelScope.launch {
            repo.watchSpellSlotMaxByLevel(partyId, documentId)
                .catch { _error.value = it.message }
                .collect { _spellSlotMaxByLevel.value = it }
        }

        viewModelScope.launch {
            repo.watchSpellSlotSpentByLevel(partyId, documentId)
                .catch { _error.value = it.message }
                .collect { _spellSlotSpentByLevel.value = it }
        }

        viewModelScope.launch {
            repo.watchSpellSlotHighestLevel(partyId, documentId)
                .catch { _error.value = it.message }
                .collect { _spellSlotHighestLevel.value = it }
        }

        viewModelScope.launch {
            repo.watchCharacterClass(partyId, documentId)
                .catch { _error.value = it.message }
                .collect { _characterClass.value = it }
        }
    }

    fun updateField(groupId: String, fieldId: String, value: String) {
        viewModelScope.launch {
            repo.updateFieldValue(partyId, documentId, groupId, fieldId, value, _groups.value)
                .onFailure { _error.value = it.message }
        }
    }

    fun updateSpellSlotLevel(
        level: Int,
        maxSlots: Int,
        spentSlots: Int,
        slotFields: List<Pair<String, PdfField>>
    ) {
        viewModelScope.launch {
            val slotIds = slotFields.map { it.second.id }.toSet()
            val spentIds = slotFields
                .take(maxSlots)
                .take(spentSlots)
                .map { it.second.id }
                .toSet()

            val updatedGroups = _groups.value.map { group ->
                group.copy(
                    fields = group.fields.map { field ->
                        if (field.id in slotIds) {
                            field.copy(value = field.checkboxUpdateValue(field.id in spentIds))
                        } else {
                            field
                        }
                    }
                )
            }

            repo.updateSpellSlotLevel(
                partyId = partyId,
                documentId = documentId,
                level = level,
                maxSlots = maxSlots,
                spentSlots = spentSlots,
                groups = updatedGroups
            ).onFailure { _error.value = it.message }
        }
    }

    fun updateSpellSlotHighestLevel(highestLevel: Int) {
        viewModelScope.launch {
            repo.updateSpellSlotHighestLevel(partyId, documentId, highestLevel)
                .onFailure { _error.value = it.message }
        }
    }

    fun shortRest() {
        viewModelScope.launch {
            val isWarlock = _characterClass.value.equals("Warlock", ignoreCase = true)
            val updatedGroups = restUpdatedGroups(longRest = false, resetSpellSlots = isWarlock)
            val spentByLevel = if (isWarlock) {
                (_spellSlotMaxByLevel.value.keys + _spellSlotSpentByLevel.value.keys)
                    .associateWith { 0 }
            } else {
                _spellSlotSpentByLevel.value
            }

            repo.updateRestState(partyId, documentId, updatedGroups, spentByLevel)
                .onFailure { _error.value = it.message }
        }
    }

    fun longRest() {
        viewModelScope.launch {
            val updatedGroups = restUpdatedGroups(longRest = true, resetSpellSlots = true)
            val spentByLevel = (_spellSlotMaxByLevel.value.keys + _spellSlotSpentByLevel.value.keys)
                .associateWith { 0 }

            repo.updateRestState(partyId, documentId, updatedGroups, spentByLevel)
                .onFailure { _error.value = it.message }
        }
    }

    private fun restUpdatedGroups(longRest: Boolean, resetSpellSlots: Boolean): List<PdfGroup> {
        val maxHp = _groups.value
            .flatMap { it.fields }
            .firstOrNull { it.id.equals("Front_Max HP", ignoreCase = true) }
            ?.value
            .orEmpty()

        return _groups.value.map { group ->
            group.copy(
                fields = group.fields.map { field ->
                    val id = field.id.lowercase()

                    when {
                        resetSpellSlots && id.contains("spell slot") ->
                            field.copy(value = field.checkboxUpdateValue(false))

                        longRest && (id.contains("success") || id.contains("fail")) ->
                            field.copy(value = field.checkboxUpdateValue(false))

                        longRest && field.id.equals("Front_Current HP", ignoreCase = true) && maxHp.isNotBlank() ->
                            field.copy(value = maxHp)

                        longRest && field.id.equals("Front_Temp HP", ignoreCase = true) ->
                            field.copy(value = "0")

                        isUsedResourceField(field.id) && (longRest || isShortRestResource(field.id)) ->
                            field.copy(value = "0")

                        else -> field
                    }
                }
            )
        }
    }

    private fun isUsedResourceField(id: String): Boolean =
        id.equals("Front_Used Hit Dice", ignoreCase = true) ||
                id.matches(Regex("""^Front_.* Used$""")) ||
                id.startsWith("Front_Resource Used.")

    private fun isShortRestResource(id: String): Boolean {
        val lower = id.lowercase()
        return lower.contains("ki") ||
                lower.contains("channel divinity") ||
                lower.contains("wild shape") ||
                lower.contains("action surge") ||
                lower.contains("second wind") ||
                lower.contains("pact magic")
    }

    fun clearError() { _error.value = null }
}

class PdfFormViewModelFactory(
    private val partyId: String,
    private val documentId: String
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return PdfFormViewModel(partyId, documentId) as T
    }
}
