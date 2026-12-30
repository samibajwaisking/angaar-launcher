package com.samioutic.angaar.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.ds by preferencesDataStore("angaar")

class Store(private val c: Context) {
    val flow = c.ds.data.map { p -> p.asMap().entries.associate { it.key.name to it.value.toString() } }
    suspend fun set(k: String, v: String) { c.ds.edit { it[stringPreferencesKey(k)] = v } }
}
