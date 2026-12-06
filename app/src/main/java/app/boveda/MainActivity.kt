package app.boveda

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableIntStateOf
import app.boveda.store.VaultStore
import app.boveda.ui.BovedaApp
import app.boveda.ui.BovedaTheme

/**
 * Actividad unica de Boveda.
 *
 * Seguridad:
 * - FLAG_SECURE impide capturas de pantalla y que el contenido aparezca en
 *   la vista de aplicaciones recientes.
 * - Autobloqueo: cuando la actividad pasa a segundo plano (onStop), la
 *   boveda se bloquea y hay que introducir de nuevo la contrasena maestra.
 */
class MainActivity : ComponentActivity() {

    private lateinit var store: VaultStore

    /** Se incrementa al bloquear desde fuera de Compose para forzar la UI de desbloqueo. */
    private val lockSignal = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        store = VaultStore(applicationContext)
        setContent {
            BovedaTheme {
                BovedaApp(store = store, lockSignal = lockSignal)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (::store.isInitialized && store.isUnlocked) {
            store.lock()
            lockSignal.intValue++
        }
    }
}
