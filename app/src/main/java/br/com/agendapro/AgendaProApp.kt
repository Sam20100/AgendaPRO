package br.com.agendapro

import android.app.Application
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings

class AgendaProApp : Application() {

    companion object {
        const val FIRESTORE_DATABASE_ID = "ai-studio-android-agendapr-3291342f-025f-4b75-aef5-7c752006ce7c"
    }

    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)

        val settings = FirebaseFirestoreSettings.Builder()
            .setLocalCacheSettings(
                PersistentCacheSettings.newBuilder()
                    .setSizeBytes(100L * 1024L * 1024L) // 100 MB de cache offline
                    .build()
            )
            .build()

        FirebaseFirestore.getInstance(FIRESTORE_DATABASE_ID).firestoreSettings = settings
    }
}
