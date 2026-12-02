package fr.appli.repas

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import fr.appli.repas.alerts.PromoCheckWorker
import fr.appli.repas.ui.AppRoot

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        PromoCheckWorker.schedule(this)
        // Une notification de promo ouvre directement l'onglet Promos.
        val startTab = intent?.getStringExtra("onglet") ?: "menu"
        setContent { AppRoot(startTab = startTab) }
    }
}
