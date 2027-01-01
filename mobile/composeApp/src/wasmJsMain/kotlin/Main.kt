import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import com.epopeya.padel.App
import kotlinx.browser.document
import kotlinx.browser.window

@OptIn(ExperimentalComposeUiApi::class)
private fun mountComposeApp() {
    val container = document.getElementById("composeApplication") ?: document.body ?: return
    ComposeViewport(container) {
        App()
    }
    document.getElementById("loading-splash")?.remove()
}

fun main() {
    if (document.body != null) {
        mountComposeApp()
    } else {
        window.addEventListener("DOMContentLoaded", { mountComposeApp() })
    }
}
