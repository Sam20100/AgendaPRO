package br.com.agendapro

import android.app.Application
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings

class AgendaProApp : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)

        // Persistência offline local ativada antes de qualquer operação no Firestore
        val firestore = FirebaseFirestore.getInstance()
        val settings = firestoreSettings {
            setLocalCacheSettings(
                persistentCacheSettings {
                    setSizeBytes(100L * 1024L * 1024L) // 100 MB de cache local
                }
            )
        }
        firestore.firestoreSettings = settings
    }
}
