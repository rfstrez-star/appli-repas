package fr.appli.repas.data

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.tasks.await

/** Une ligne de prospectus où un prix a été repéré. */
data class DetectedOffer(val label: String, val price: Double, val perKg: Boolean)

/**
 * Lit le texte d'une photo de prospectus directement sur le téléphone (ML Kit, sans envoi
 * sur internet), puis repère les lignes qui contiennent un prix.
 */
object ProspectusReader {

    private val priceRegex = Regex("""(\d{1,3})\s?[,.€]\s?(\d{2})\s*€?""")
    private val perKgRegex = Regex("""(le|/)\s?kg""", RegexOption.IGNORE_CASE)
    /** Mentions d'unité ou de prix qui ne sont pas un nom de produit (« le kg », « soit », « prix »...). */
    private val unitWords = Regex("""(?i)\b(le|la|les|soit|prix|au|par)\b|\b\d*\s?(kg|g|l|cl|ml)\b""")

    suspend fun read(context: Context, uri: Uri): List<DetectedOffer> {
        val image = InputImage.fromFilePath(context, uri)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val text = try { recognizer.process(image).await() } finally { recognizer.close() }
        val lines = text.textBlocks.flatMap { block -> block.lines.map { it.text.trim() } }.filter { it.isNotBlank() }
        return parse(lines)
    }

    /** Associe chaque prix à la ligne de texte qui le précède (le nom du produit). */
    fun parse(lines: List<String>): List<DetectedOffer> {
        val offers = mutableListOf<DetectedOffer>()
        var lastLabel: String? = null
        for (line in lines) {
            val match = priceRegex.find(line)
            val textPart = line.replace(priceRegex, "").trim(' ', '-', ':', '€')
            val isLabel = textPart.replace(unitWords, "").count { it.isLetter() } >= 4
            if (match != null) {
                val price = "${match.groupValues[1]}.${match.groupValues[2]}".toDoubleOrNull() ?: continue
                val label = if (isLabel) textPart else lastLabel
                if (label != null && price in 0.1..200.0) {
                    offers += DetectedOffer(label, price, perKgRegex.containsMatchIn(line))
                }
            } else if (isLabel) {
                lastLabel = line
            }
        }
        return offers.distinctBy { it.label.lowercase() to it.price }
    }
}
