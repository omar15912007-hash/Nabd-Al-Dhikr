package com.nabdaldhikr.app.viewmodel

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class TasbihDhikr(
    val id: String,
    val text: String,
    val target: Int, // 0 = عداد مفتوح (∞)
    val count: Int,
    val isCustom: Boolean = false,
    val rounds: Int = 0,
    val note: String? = null
)

private val Context.tasbihDataStore by preferencesDataStore(name = "tasbih_v2")

class TasbihViewModel(application: Application) : AndroidViewModel(application) {
    private val dataStore = application.tasbihDataStore
    private val gson = Gson()

    private val TASBIH_DATA_KEY = stringPreferencesKey("tasbih_items_json")
    private val SELECTED_INDEX_KEY = stringPreferencesKey("selected_index")

    private var persistJob: Job? = null
    private val PERSIST_DEBOUNCE_MS = 500L

    private val defaultDhikrs = listOf(
        TasbihDhikr("b1", "سبحان الله", 33, 0),
        TasbihDhikr("b2", "الحمد لله", 33, 0),
        TasbihDhikr("b3", "الله أكبر", 33, 0),
        TasbihDhikr("b4", "لا إله إلا الله", 33, 0),
        TasbihDhikr("b5", "أستغفر الله", 100, 0),
        TasbihDhikr("b6", "سبحان الله وبحمده", 100, 0)
    )

    private val _dhikrList = MutableStateFlow<List<TasbihDhikr>>(defaultDhikrs)
    val dhikrList: StateFlow<List<TasbihDhikr>> = _dhikrList.asStateFlow()

    private val _selectedIndex = MutableStateFlow(0)
    val selectedIndex: StateFlow<Int> = _selectedIndex.asStateFlow()

    init {
        viewModelScope.launch {
            val prefs = dataStore.data.first()
            val json = prefs[TASBIH_DATA_KEY]
            if (!json.isNullOrBlank()) {
                try {
                    val listType = object : TypeToken<List<TasbihDhikr>>() {}.type
                    val loaded: List<TasbihDhikr> = gson.fromJson(json, listType)
                    if (loaded.isNotEmpty()) {
                        _dhikrList.value = loaded
                    }
                } catch (_: Exception) {
                }
            }
            val savedIdx = prefs[SELECTED_INDEX_KEY]?.toIntOrNull() ?: 0
            _selectedIndex.value = savedIdx.coerceIn(0, maxOf(0, _dhikrList.value.lastIndex))
        }
    }

    /**
     * يزيد العداد بمقدار 1، ويعيد true إذا أتمّ المستخدم دورة كاملة عند بلوغ الهدف.
     * عند النقر بعد اكتمال الهدف تبدأ الدورة التالية تلقائياً من 1.
     */
    fun increment(): Boolean {
        val list = _dhikrList.value.toMutableList()
        if (list.isEmpty()) return false
        val idx = _selectedIndex.value.coerceIn(0, list.lastIndex)
        val item = list[idx]

        val (nextCount, nextRounds, completedRound) = when {
            item.target <= 0 -> Triple(item.count + 1, item.rounds, false)
            item.count >= item.target -> Triple(1, item.rounds, false)
            item.count + 1 == item.target -> Triple(item.target, item.rounds + 1, true)
            else -> Triple(item.count + 1, item.rounds, false)
        }

        list[idx] = item.copy(count = nextCount, rounds = nextRounds)
        _dhikrList.value = list
        debouncedPersist()
        return completedRound
    }

    fun updateCurrentTarget(newTarget: Int) {
        val list = _dhikrList.value.toMutableList()
        if (list.isEmpty()) return
        val idx = _selectedIndex.value.coerceIn(0, list.lastIndex)
        val item = list[idx]
        val clampedCount = if (newTarget > 0) item.count.coerceAtMost(newTarget) else item.count
        list[idx] = item.copy(target = newTarget.coerceAtLeast(0), count = clampedCount)
        _dhikrList.value = list
        persistNow()
    }

    fun reset() {
        val list = _dhikrList.value.toMutableList()
        if (list.isEmpty()) return
        val idx = _selectedIndex.value.coerceIn(0, list.lastIndex)
        list[idx] = list[idx].copy(count = 0, rounds = 0)
        _dhikrList.value = list
        persistNow()
    }

    fun selectDhikr(index: Int) {
        if (index in _dhikrList.value.indices) {
            _selectedIndex.value = index
            persistNow()
        }
    }

    fun addCustomDhikr(text: String, target: Int, note: String = "") {
        val cleanText = text.trim()
        if (cleanText.isBlank()) return
        val cleanNote = note.trim().ifBlank { null }

        val newDhikr = TasbihDhikr(
            id = "c_${System.currentTimeMillis()}",
            text = cleanText,
            target = target.coerceAtLeast(0),
            count = 0,
            isCustom = true,
            rounds = 0,
            note = cleanNote
        )
        val updated = _dhikrList.value + newDhikr
        _dhikrList.value = updated
        _selectedIndex.value = updated.lastIndex
        persistNow()
    }

    fun deleteCustomDhikr(id: String) {
        val current = _dhikrList.value
        val targetIndex = current.indexOfFirst { it.id == id && it.isCustom }
        if (targetIndex == -1) return
        val updated = current.filterNot { it.id == id }
        if (updated.isEmpty()) return
        _dhikrList.value = updated
        _selectedIndex.value = _selectedIndex.value.coerceIn(0, updated.lastIndex)
        persistNow()
    }

    private suspend fun saveState() {
        dataStore.edit { prefs ->
            prefs[TASBIH_DATA_KEY] = gson.toJson(_dhikrList.value)
            prefs[SELECTED_INDEX_KEY] = _selectedIndex.value.toString()
        }
    }

    private fun debouncedPersist() {
        persistJob?.cancel()
        persistJob = viewModelScope.launch {
            delay(PERSIST_DEBOUNCE_MS)
            saveState()
        }
    }

    private fun persistNow() {
        persistJob?.cancel()
        viewModelScope.launch { saveState() }
    }
}
