package com.example.pizzeriaapp.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MemoryCacheSettings

internal object ConexionFirestore {

    val instancia: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance().apply {
            firestoreSettings =
                FirebaseFirestoreSettings
                    .Builder(firestoreSettings)
                    .setLocalCacheSettings(
                        MemoryCacheSettings.newBuilder().build()
                    )
                    .build()
        }
    }
}
