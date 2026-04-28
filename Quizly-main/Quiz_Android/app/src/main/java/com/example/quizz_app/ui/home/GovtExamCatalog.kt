package com.example.quizz_app.ui.home

import android.content.Context
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class GovtExamCatalog(
    val examCards: List<GovtExamCard>
)

data class GovtExamCard(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val fields: List<GovtExamField>
)

data class GovtExamField(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val topics: List<GovtExamTopic>
)

data class GovtExamTopic(
    val id: String,
    val title: String,
    val categoryPrompt: String
)

object GovtExamCatalogRepository {
    private const val FILE_NAME = "govt_exam_catalog.json"

    @Volatile
    private var cached: GovtExamCatalog? = null

    /** Parsed once on first use; avoids repeated JSON parse when opening exam screens. */
    fun load(context: Context): GovtExamCatalog {
        cached?.let { return it }
        synchronized(this) {
            cached?.let { return it }
            val json = context.applicationContext.assets.open(FILE_NAME).bufferedReader().use { it.readText() }
            val catalog = Gson().fromJson(json, GovtExamCatalog::class.java)
            cached = catalog
            return catalog
        }
    }

    /**
     * Prefer this from UI code: first load does disk + Gson on a background thread (helps slow emulators).
     * Cached path is still fast on the main thread.
     */
    suspend fun loadSuspend(context: Context): GovtExamCatalog = withContext(Dispatchers.IO) {
        load(context)
    }
}
