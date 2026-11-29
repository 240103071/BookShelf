package kz.mitu.bookshelf.data.settings

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kz.mitu.bookshelf.data.model.SortOption

class FakeSettingsRepository(
    darkTheme: Boolean? = null,
    sortOption: SortOption = SortOption.RECENTLY_ADDED,
    reminderEnabled: Boolean = false
) : SettingsRepository {
    private val _darkTheme = MutableStateFlow(darkTheme)
    private val _sortOption = MutableStateFlow(sortOption)
    private val _reminderEnabled = MutableStateFlow(reminderEnabled)

    override val darkTheme: Flow<Boolean?> = _darkTheme
    override val sortOption: Flow<SortOption> = _sortOption
    override val reminderEnabled: Flow<Boolean> = _reminderEnabled

    val currentDarkTheme: Boolean? get() = _darkTheme.value
    val currentSortOption: SortOption get() = _sortOption.value
    val currentReminderEnabled: Boolean get() = _reminderEnabled.value

    override suspend fun setDarkTheme(darkTheme: Boolean?) {
        _darkTheme.value = darkTheme
    }

    override suspend fun setSortOption(sortOption: SortOption) {
        _sortOption.value = sortOption
    }

    override suspend fun setReminderEnabled(enabled: Boolean) {
        _reminderEnabled.value = enabled
    }

    override suspend fun resetSettings() {
        _darkTheme.value = null
        _reminderEnabled.value = false
        _sortOption.value = SortOption.RECENTLY_ADDED
    }
}
