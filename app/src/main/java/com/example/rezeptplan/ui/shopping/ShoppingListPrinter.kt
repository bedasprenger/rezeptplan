package com.example.rezeptplan.ui.shopping

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.rezeptplan.domain.model.WeeklyPlan
import com.example.rezeptplan.ui.format.Formatters

/**
 * Druckt die Einkaufsliste über das Android-Drucksystem (Drucker oder «Als PDF speichern»).
 * Die Liste wird als schlichtes HTML in einer unsichtbaren WebView gerendert – funktioniert ab Android 4.4.
 * Eine Instanz pro Bildschirm (via `remember`), damit keine Activity statisch festgehalten wird.
 */
class ShoppingListPrinter {

    /** Hält die WebView, bis das Drucksystem das Dokument übernommen hat (sonst räumt der GC sie ab). */
    private var pendingWebView: WebView? = null

    fun print(context: Context, plan: WeeklyPlan, includeChecked: Boolean) {
        val webView = WebView(context)
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = true

            override fun onPageFinished(view: WebView, url: String?) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                if (printManager != null) {
                    val jobName = "Einkaufsliste ${plan.title}"
                    printManager.print(
                        jobName,
                        view.createPrintDocumentAdapter(jobName),
                        PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build(),
                    )
                }
                pendingWebView = null
            }
        }
        pendingWebView = webView
        webView.loadDataWithBaseURL(null, buildHtml(plan, includeChecked), "text/html", "UTF-8", null)
    }

    companion object {
        /** Druckvorlage: Kategorien zweispaltig, jede Zeile mit Kästchen zum Abhaken auf Papier. */
        fun buildHtml(plan: WeeklyPlan, includeChecked: Boolean): String = buildString {
            append(
                """
                <!DOCTYPE html><html lang="de"><head><meta charset="utf-8">
                <style>
                  @page { margin: 14mm; }
                  body { font-family: sans-serif; font-size: 11pt; color: #111; }
                  h1 { font-size: 17pt; margin: 0 0 2mm; }
                  .sub { color: #555; margin: 0 0 6mm; }
                  .cols { column-count: 2; column-gap: 10mm; }
                  section { break-inside: avoid; margin-bottom: 5mm; }
                  h2 { font-size: 12pt; border-bottom: 1px solid #999; padding-bottom: 1mm; margin: 0 0 2mm; }
                  ul { list-style: none; padding: 0; margin: 0; }
                  li { padding: 1mm 0; }
                  .box { display: inline-block; width: 3.5mm; height: 3.5mm; border: 1px solid #333; margin-right: 2.5mm; vertical-align: -0.5mm; }
                  .amount { display: inline-block; min-width: 20mm; font-weight: bold; }
                  .done { color: #888; text-decoration: line-through; }
                </style></head><body>
                """.trimIndent(),
            )
            append("<h1>Einkaufsliste</h1>")
            append("<p class=\"sub\">${escape(plan.title)} · für 2 Personen</p>")
            append("<div class=\"cols\">")
            plan.shoppingList.forEach { category ->
                val items = category.items.filter { includeChecked || !it.isChecked }
                if (items.isEmpty()) return@forEach
                append("<section><h2>${escape(category.type.displayName)}</h2><ul>")
                items.sortedBy { it.isChecked }.forEach { item ->
                    val css = if (item.isChecked) " class=\"done\"" else ""
                    append("<li$css><span class=\"box\"></span>")
                    append("<span class=\"amount\">${escape(Formatters.amount(item.totalAmount, item.unit))}</span>")
                    append(escape(item.name))
                    append("</li>")
                }
                append("</ul></section>")
            }
            append("</div></body></html>")
        }

        private fun escape(text: String): String = text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
    }
}
