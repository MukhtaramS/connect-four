import androidx.compose.runtime.renderComposable
import org.w3c.dom.HTMLElement
import kotlinx.browser.document

fun main() {
    val root = document.getElementById("root") as? HTMLElement
        ?: error("No element with id 'root' found")
    renderComposable(root) {
        App()
    }
}
