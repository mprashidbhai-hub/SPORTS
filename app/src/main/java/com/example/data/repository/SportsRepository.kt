package com.example.data.repository

import com.example.data.dao.SportsDao
import com.example.data.model.AppConfigEntity
import com.example.data.model.MatchEntity
import com.example.data.model.NoticeEntity
import com.example.data.model.SecurityLogEntity
import kotlinx.coroutines.flow.Flow
import java.util.Locale

class SportsRepository(private val sportsDao: SportsDao) {

    val allMatches: Flow<List<MatchEntity>> = sportsDao.getAllMatches()
    val notice: Flow<NoticeEntity?> = sportsDao.getNoticeFlow()
    val appConfig: Flow<AppConfigEntity?> = sportsDao.getAppConfigFlow()
    val securityLogs: Flow<List<SecurityLogEntity>> = sportsDao.getSecurityLogs()

    // Helper functions to check for SQL Injection and XSS Attacks
    private fun isMalicious(text: String): Boolean {
        val lowercaseText = text.lowercase(Locale.ROOT)
        val maliciousPatterns = listOf(
            "<script>", "</script>", "javascript:", "onload=", "onerror=", 
            "union select", "select * from", "or 1=1", "drop table", "alter table",
            "src=", "href="
        )
        return maliciousPatterns.any { pattern -> lowercaseText.contains(pattern) }
    }

    private fun sanitize(text: String): String {
        var clean = text
        val keywordsToStrip = listOf(
            "<script>", "</script>", "javascript:", "onload=", "onerror="
        )
        for (keyword in keywordsToStrip) {
            clean = clean.replace(keyword, "", ignoreCase = true)
        }
        return clean
    }

    suspend fun insertMatch(match: MatchEntity): Boolean {
        // SQL injection / XSS checking
        if (isMalicious(match.teamA) || isMalicious(match.teamB) || 
            isMalicious(match.leagueName) || isMalicious(match.streamUrl) || 
            isMalicious(match.scoreState)) {
            
            val log = SecurityLogEntity(
                actionType = "XSS_ATTACK_PREVENTED",
                details = "Blocked malicious input in matches. TeamA: '${match.teamA}', TeamB: '${match.teamB}', URL: '${match.streamUrl}'",
                status = "BLOCKED"
            )
            sportsDao.insertSecurityLog(log)
            return false // Block insert
        }

        val sanitizedMatch = match.copy(
            teamA = sanitize(match.teamA).trim(),
            teamB = sanitize(match.teamB).trim(),
            leagueName = sanitize(match.leagueName).trim(),
            streamUrl = sanitize(match.streamUrl).trim(),
            scoreState = sanitize(match.scoreState).trim()
        )
        sportsDao.insertMatch(sanitizedMatch)
        return true
    }

    suspend fun updateMatch(match: MatchEntity): Boolean {
        if (isMalicious(match.teamA) || isMalicious(match.teamB) || 
            isMalicious(match.leagueName) || isMalicious(match.streamUrl) || 
            isMalicious(match.scoreState)) {
            
            val log = SecurityLogEntity(
                actionType = "XSS_ATTACK_PREVENTED",
                details = "Blocked malicious update in matches. TeamA: '${match.teamA}', TeamB: '${match.teamB}', URL: '${match.streamUrl}'",
                status = "BLOCKED"
            )
            sportsDao.insertSecurityLog(log)
            return false // Block update
        }

        val sanitizedMatch = match.copy(
            teamA = sanitize(match.teamA).trim(),
            teamB = sanitize(match.teamB).trim(),
            leagueName = sanitize(match.leagueName).trim(),
            streamUrl = sanitize(match.streamUrl).trim(),
            scoreState = sanitize(match.scoreState).trim()
        )
        sportsDao.updateMatch(sanitizedMatch)
        return true
    }

    suspend fun deleteMatch(id: Int) {
        sportsDao.deleteMatchById(id)
    }

    suspend fun updateNotice(text: String): Boolean {
        if (isMalicious(text)) {
            val log = SecurityLogEntity(
                actionType = "XSS_ATTACK_PREVENTED",
                details = "Blocked XSS script in notice text: '$text'",
                status = "BLOCKED"
            )
            sportsDao.insertSecurityLog(log)
            return false
        }
        
        val sanitizedText = sanitize(text).trim()
        sportsDao.insertOrUpdateNotice(NoticeEntity(id = 1, noticeText = sanitizedText, isActive = true))
        return true
    }

    suspend fun updateAppConfig(config: AppConfigEntity): Boolean {
        if (isMalicious(config.adUrl) || isMalicious(config.masterKey)) {
            val log = SecurityLogEntity(
                actionType = "XSS_ATTACK_PREVENTED",
                details = "Blocked malicious config update. Key: '${config.masterKey}', AdUrl: '${config.adUrl}'",
                status = "BLOCKED"
            )
            sportsDao.insertSecurityLog(log)
            return false
        }

        val sanitizedConfig = config.copy(
            masterKey = sanitize(config.masterKey).trim(),
            adUrl = sanitize(config.adUrl).trim()
        )
        sportsDao.insertOrUpdateConfig(sanitizedConfig)
        return true
    }

    suspend fun getAppConfigDirect(): AppConfigEntity? {
        return sportsDao.getAppConfigDirect()
    }

    suspend fun insertSecurityLog(actionType: String, details: String, status: String = "BLOCKED") {
        sportsDao.insertSecurityLog(
            SecurityLogEntity(
                actionType = actionType,
                details = details,
                status = status
            )
        )
    }

    suspend fun clearSecurityLogs() {
        sportsDao.clearSecurityLogs()
    }

    // Initialize database default settings if empty
    suspend fun initializeDefaults() {
        val config = sportsDao.getAppConfigDirect()
        if (config == null) {
            sportsDao.insertOrUpdateConfig(AppConfigEntity())
        }
    }
}
