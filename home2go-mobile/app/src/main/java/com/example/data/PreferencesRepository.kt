package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AgentConfig
import com.example.model.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.home2GoDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "home2go_preferences"
)

data class StoredPreferences(
    val language: AppLanguage,
    val agentConfig: AgentConfig,
    val autoReconnect: Boolean
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("h2g_lang")
        val AGENT_URL = stringPreferencesKey("h2g_agent_url")
        val PAIRING_CODE = stringPreferencesKey("h2g_pairing_code")
        val IS_PAIRED = booleanPreferencesKey("h2g_is_paired")
        val NODE_ID = stringPreferencesKey("h2g_node_id")
        val AUTO_RECONNECT = booleanPreferencesKey("h2g_auto_reconnect")
    }

    val preferencesFlow: Flow<StoredPreferences> = context.home2GoDataStore.data.map { prefs ->
        val lang = AppLanguage.fromCode(prefs[Keys.LANGUAGE])
        val baseUrl = prefs[Keys.AGENT_URL].orEmpty()
        val pairingCode = prefs[Keys.PAIRING_CODE].orEmpty()
        val isPaired = prefs[Keys.IS_PAIRED] ?: false
        val nodeId = prefs[Keys.NODE_ID]?.takeIf { it.isNotBlank() }
        val autoReconnect = prefs[Keys.AUTO_RECONNECT] ?: true
        StoredPreferences(
            language = lang,
            agentConfig = AgentConfig(
                baseUrl = baseUrl,
                pairingCode = pairingCode,
                isPaired = isPaired,
                nodeId = nodeId
            ),
            autoReconnect = autoReconnect
        )
    }

    suspend fun saveLanguage(language: AppLanguage) {
        context.home2GoDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.code
        }
    }

    suspend fun saveAgentConfig(config: AgentConfig) {
        context.home2GoDataStore.edit { prefs ->
            prefs[Keys.AGENT_URL] = config.baseUrl
            prefs[Keys.PAIRING_CODE] = config.pairingCode
            prefs[Keys.IS_PAIRED] = config.isPaired
            if (config.nodeId.isNullOrBlank()) {
                prefs.remove(Keys.NODE_ID)
            } else {
                prefs[Keys.NODE_ID] = config.nodeId
            }
        }
    }

    suspend fun saveAutoReconnect(enabled: Boolean) {
        context.home2GoDataStore.edit { prefs ->
            prefs[Keys.AUTO_RECONNECT] = enabled
        }
    }

    suspend fun clearPairing() {
        context.home2GoDataStore.edit { prefs ->
            prefs.remove(Keys.AGENT_URL)
            prefs.remove(Keys.PAIRING_CODE)
            prefs.remove(Keys.NODE_ID)
            prefs[Keys.IS_PAIRED] = false
        }
    }
}
