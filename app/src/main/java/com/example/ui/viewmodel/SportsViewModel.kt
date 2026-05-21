package com.example.ui.viewmodel

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.AppConfigEntity
import com.example.data.model.MatchEntity
import com.example.data.model.NoticeEntity
import com.example.data.model.SecurityLogEntity
import com.example.data.repository.SportsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

class SportsViewModel(private val repository: SportsRepository) : ViewModel() {

    // Matches
    val allMatches: StateFlow<List<MatchEntity>> = repository.allMatches
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Scroll Notice
    val notice: StateFlow<NoticeEntity?> = repository.notice
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    // System Configurations
    val appConfig: StateFlow<AppConfigEntity?> = repository.appConfig
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    // Threat Assessment & Authorization Audits
    val securityLogs: StateFlow<List<SecurityLogEntity>> = repository.securityLogs
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Navigation and Admin state trackers
    private val _currentTab = MutableStateFlow("home") // "home", "livetv", "security"
    val currentTab = _currentTab.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All") // "All", "Cricket", "Football"
    val selectedCategory = _selectedCategory.asStateFlow()

    private val _isAdminModeEnabled = MutableStateFlow(false)
    val isAdminModeEnabled = _isAdminModeEnabled.asStateFlow()

    private val _isStealthDialogShown = MutableStateFlow(false)
    val isStealthDialogShown = _isStealthDialogShown.asStateFlow()

    private val _adRedirectionTriggered = MutableStateFlow(false)
    val adRedirectionTriggered = _adRedirectionTriggered.asStateFlow()

    // Temporary alert/notifications in UI
    private val _uiToastMessage = MutableStateFlow<String?>(null)
    val uiToastMessage = _uiToastMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.initializeDefaults()
            // Log secured state initialization
            repository.insertSecurityLog(
                actionType = "SECURITY_CORE_INITIALIZED",
                details = "SportsX Security Shields online. Database loaded successfully.",
                status = "SUCCESS"
            )
            // Seeds some initial mock live coordinates if database is completely empty for immediate beautiful view!
            repository.allMatches.collect { list ->
                if (list.isEmpty()) {
                    seedDefaultMatches()
                }
            }
        }
    }

    fun setTab(tab: String) {
        _currentTab.value = tab
    }

    fun setCategory(category: String) {
        _selectedCategory.value = category
    }

    fun showStealthDialog(show: Boolean) {
        _isStealthDialogShown.value = show
        if (show) {
            viewModelScope.launch {
                repository.insertSecurityLog(
                    actionType = "SECRET_ZONE_ACCESSED",
                    details = "User triggered the 4-second invisible long-press stealth gateway.",
                    status = "ALERT"
                )
            }
        }
    }

    fun submitMasterKey(enteredKey: String): Boolean {
        var isSuccess = false
        viewModelScope.launch {
            val config = repository.getAppConfigDirect() ?: AppConfigEntity()
            if (enteredKey == config.masterKey) {
                _isAdminModeEnabled.value = true
                _isStealthDialogShown.value = false
                repository.insertSecurityLog(
                    actionType = "CORRECT_KEY_ENTERED",
                    details = "Validated core security key. Elevated to elevated Administrative credentials successfully.",
                    status = "SUCCESS"
                )
                showToast("Admin Mode Unlock Successful!")
                isSuccess = true
            } else {
                repository.insertSecurityLog(
                    actionType = "INCORRECT_KEY_ATTEMPT",
                    details = "Unauthorized key attempt blocked! Input key text: '$enteredKey'",
                    status = "BLOCKED"
                )
                showToast("Access Denied! Intrusion event logged.")
            }
        }
        return isSuccess
    }

    fun exitAdminMode() {
        _isAdminModeEnabled.value = false
        viewModelScope.launch {
            repository.insertSecurityLog(
                actionType = "ADMIN_SESSION_TERMINATED",
                details = "Administrative mode logged out voluntarily.",
                status = "SUCCESS"
            )
            showToast("Admin Session Closed.")
        }
    }

    // Dynamic Match Actions (XSS Sanitized)
    fun addMatch(
        teamA: String,
        teamB: String,
        teamACode: String,
        teamBCode: String,
        category: String,
        league: String,
        streamUrl: String,
        status: String,
        score: String
    ) {
        viewModelScope.launch {
            val match = MatchEntity(
                teamA = teamA,
                teamB = teamB,
                teamACountryCode = teamACode,
                teamBCountryCode = teamBCode,
                category = category,
                leagueName = league,
                streamUrl = streamUrl,
                status = status,
                scoreState = score
            )
            val success = repository.insertMatch(match)
            if (success) {
                showToast("Match stream coordinates published globally!")
                repository.insertSecurityLog(
                    actionType = "MATCH_PUBLISHED",
                    details = "Published new Match: $teamA vs $teamB ($league)",
                    status = "SUCCESS"
                )
            } else {
                showToast("Threat blocked! Input code was rejected by XSS shields.")
            }
        }
    }

    fun saveMatchEdits(match: MatchEntity) {
        viewModelScope.launch {
            val success = repository.updateMatch(match)
            if (success) {
                showToast("Match updates saved globally!")
                repository.insertSecurityLog(
                    actionType = "MATCH_UPDATED",
                    details = "Updated Match ID ${match.id}: ${match.teamA} vs ${match.teamB}",
                    status = "SUCCESS"
                )
            } else {
                showToast("Threat blocked! Injection markup detected.")
            }
        }
    }

    fun removeMatch(matchId: Int) {
        viewModelScope.launch {
            repository.deleteMatch(matchId)
            showToast("Match removed successfully.")
            repository.insertSecurityLog(
                actionType = "MATCH_DELETED",
                details = "Deleted Match Coordinate ID: $matchId",
                status = "ALERT"
            )
        }
    }

    // Config Actions
    fun saveNotice(text: String) {
        viewModelScope.launch {
            val success = repository.updateNotice(text)
            if (success) {
                showToast("Global live notification system updated!")
                repository.insertSecurityLog(
                    actionType = "NOTICE_UPDATED",
                    details = "Modified scrolling notice text: '$text'",
                    status = "SUCCESS"
                )
            } else {
                showToast("Threat blocked! Dynamic HTML tags are unauthorized.")
            }
        }
    }

    fun saveAdMonetizationSettings(adUrl: String, masterKey: String, isEnabled: Boolean) {
        viewModelScope.launch {
            val current = repository.getAppConfigDirect() ?: AppConfigEntity()
            val updated = current.copy(
                adUrl = adUrl,
                masterKey = masterKey,
                isAdEnabled = isEnabled
            )
            val success = repository.updateAppConfig(updated)
            if (success) {
                showToast("System configurations committed successfully!")
                repository.insertSecurityLog(
                    actionType = "SYSTEM_CONFIGS_MUTATED",
                    details = "Updated System Settings. Redirect URL: '$adUrl'",
                    status = "SUCCESS"
                )
            } else {
                showToast("Integrity check failed! Dangerous parameters blocked.")
            }
        }
    }

    fun triggerMonetizationOpen(context: Context) {
        if (_adRedirectionTriggered.value) return // Trigger once per launcher cycle
        _adRedirectionTriggered.value = true

        viewModelScope.launch {
            val current = repository.getAppConfigDirect() ?: AppConfigEntity()
            if (current.isAdEnabled && current.adUrl.isNotEmpty()) {
                try {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(current.adUrl)).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    context.startActivity(intent)

                    // Increment monetization hits
                    val updated = current.copy(
                        forceOpensCount = current.forceOpensCount + 1
                    )
                    repository.updateAppConfig(updated)

                    repository.insertSecurityLog(
                        actionType = "AD_FORCE_REDIRECTED",
                        details = "SportsX Forced monetization successfully routed client to: '${current.adUrl}'",
                        status = "SUCCESS"
                    )
                } catch (e: Exception) {
                    repository.insertSecurityLog(
                        actionType = "AD_REDIRECT_FAILED",
                        details = "Failed to auto-route user to: '${current.adUrl}'. Reason: ${e.message}",
                        status = "ALERT"
                    )
                }
            }
        }
    }

    fun recordAdClick() {
        viewModelScope.launch {
            val current = repository.getAppConfigDirect() ?: AppConfigEntity()
            val updated = current.copy(
                totalAdClicks = current.totalAdClicks + 1
            )
            repository.updateAppConfig(updated)
            repository.insertSecurityLog(
                actionType = "AD_BANNER_CLICKED",
                details = "User tapped ad banner safely routing external link.",
                status = "SUCCESS"
            )
        }
    }

    fun wipeAttackLogs() {
        viewModelScope.launch {
            repository.clearSecurityLogs()
            repository.insertSecurityLog(
                actionType = "SECURITY_LOGS_PURGED",
                details = "Security event log records flushed with administrative level authority.",
                status = "ALERT"
            )
            showToast("Security Event Logs cleared.")
        }
    }

    // Automatic Flag Engine conversion BD -> 🇧🇩
    fun getCountryFlagEmoji(countryCode: String): String {
        val code = countryCode.uppercase(Locale.ROOT).trim()
        if (code.length != 2) return "⚽"
        return try {
            val firstLetter = code.codePointAt(0) - 0x41 + 0x1F1E6
            val secondLetter = code.codePointAt(1) - 0x41 + 0x1F1E6
            String(Character.toChars(firstLetter)) + String(Character.toChars(secondLetter))
        } catch (e: Exception) {
            "🏁"
        }
    }

    fun showToast(msg: String) {
        _uiToastMessage.value = msg
    }

    fun clearToast() {
        _uiToastMessage.value = null
    }

    private suspend fun seedDefaultMatches() {
        // Adding beautiful high-scanning template coordinates for SportsX streaming experience
        val match1 = MatchEntity(
            teamA = "Bangladesh",
            teamB = "India",
            teamACountryCode = "BD",
            teamBCountryCode = "IN",
            category = "Cricket",
            leagueName = "T20 Asia Cup Live",
            streamUrl = "https://test-streams.mux.dev/x36xhqq/x36xhqq.m3u8",
            status = "LIVE",
            scoreState = "182/4 (18.3 Overs)"
        )
        val match2 = MatchEntity(
            teamA = "Argentina",
            teamB = "Brazil",
            teamACountryCode = "AR",
            teamBCountryCode = "BR",
            category = "Football",
            leagueName = "FIFA World Cup Qualifiers",
            streamUrl = "https://test-streams.mux.dev/x36xhqq/x36xhqq.m3u8",
            status = "LIVE",
            scoreState = "2 - 1 (68 Min)"
        )
        val match3 = MatchEntity(
            teamA = "England",
            teamB = "Australia",
            teamACountryCode = "GB",
            teamBCountryCode = "AU",
            category = "Cricket",
            leagueName = "CWC Masters Group A",
            streamUrl = "https://test-streams.mux.dev/x36xhqq/x36xhqq.m3u8",
            status = "UPCOMING",
            scoreState = "Starts at 8:30 PM"
        )
        val match4 = MatchEntity(
            teamA = "USA",
            teamB = "Germany",
            teamACountryCode = "US",
            teamBCountryCode = "DE",
            category = "Football",
            leagueName = "Friendly Exhibition Match",
            streamUrl = "https://test-streams.mux.dev/x36xhqq/x36xhqq.m3u8",
            status = "FINISHED",
            scoreState = "1 - 3 (FT)"
        )
        
        repository.insertMatch(match1)
        repository.insertMatch(match2)
        repository.insertMatch(match3)
        repository.insertMatch(match4)

        repository.updateNotice("🇧🇩 matches live today! Tap any match link to start professional low-latency streaming instantly. SportsX stealth security shields are now live.")
    }
}

class SportsViewModelFactory(private val repository: SportsRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SportsViewModel::class.java)) {
            return SportsViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
