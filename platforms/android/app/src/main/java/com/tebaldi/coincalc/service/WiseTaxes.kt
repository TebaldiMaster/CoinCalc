package com.tebaldi.coincalc.service

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

data class WiseTaxMeta(
    val acronym: String,
    val shortTag: String,
    val localName: String,
    val translatedName: String,
    val summary: String,
)

/** Only taxes that Wise itself says it charges from who sends the currency. Sources in the notes of stage 05.21. */
private val sourceTaxes = mapOf(
    "AED" to Triple(
        "VAT" to "Value Added Tax (United Arab Emirates)",
        mapOf(
            "pt_BR" to "Imposto sobre Valor Agregado (Emirados Árabes Unidos)",
            "en" to "",
            "es" to "Impuesto sobre el Valor Añadido (Emiratos Árabes Unidos)",
            "de" to "Mehrwertsteuer (Vereinigte Arabische Emirate)",
            "fr" to "Taxe sur la valeur ajoutée (Émirats arabes unis)",
            "ja" to "付加価値税（アラブ首長国連邦）",
        ),
        mapOf(
            "pt_BR" to "A Wise cobra VAT sobre a própria tarifa de quem mora nos Emirados e envia dirhams.",
            "en" to "Wise charges VAT on its own fee to UAE residents who send dirhams.",
            "es" to "Wise cobra VAT sobre su propia tarifa a los residentes de los Emiratos que envían dírhams.",
            "de" to "Wise berechnet Einwohnern der Emirate, die Dirham senden, VAT auf die eigene Gebühr.",
            "fr" to "Wise applique la VAT sur ses propres frais aux résidents des Émirats qui envoient des dirhams.",
            "ja" to "UAE居住者がディルハムを送金する場合、WiseはWise自身の手数料にVATを課します。",
        ),
    ),
    "INR" to Triple(
        "GST" to "Goods and Services Tax (India)",
        mapOf(
            "pt_BR" to "Imposto sobre Bens e Serviços (Índia)",
            "en" to "",
            "es" to "Impuesto sobre Bienes y Servicios (India)",
            "de" to "Waren- und Dienstleistungssteuer (Indien)",
            "fr" to "Taxe sur les biens et services (Inde)",
            "ja" to "物品サービス税（インド）",
        ),
        mapOf(
            "pt_BR" to "O GST é cobrado sobre a tarifa da Wise. Conforme o valor e a finalidade, a Índia também pode reter o TCS, um adiantamento de imposto de renda que não é tarifa da Wise.",
            "en" to "GST is charged on Wise's fee. Depending on the amount and purpose, India may also collect TCS, an advance income tax that is not a Wise fee.",
            "es" to "El GST se cobra sobre la tarifa de Wise. Según el importe y la finalidad, India también puede retener el TCS, un anticipo del impuesto sobre la renta que no es una tarifa de Wise.",
            "de" to "GST wird auf die Wise-Gebühr erhoben. Je nach Betrag und Zweck kann Indien auch TCS einbehalten, eine Vorauszahlung auf die Einkommensteuer, die keine Wise-Gebühr ist.",
            "fr" to "La GST s'applique aux frais de Wise. Selon le montant et le motif, l'Inde peut aussi prélever la TCS, un acompte d'impôt sur le revenu qui ne fait pas partie des frais de Wise.",
            "ja" to "GSTはWiseの手数料に課されます。金額と目的によっては、インドがTCSも徴収することがあります。TCSは所得税の前払いで、Wiseの手数料ではありません。",
        ),
    ),
    "MXN" to Triple(
        "IVA" to "Impuesto al Valor Agregado (México)",
        mapOf(
            "pt_BR" to "Imposto sobre Valor Agregado (México)",
            "en" to "Value Added Tax (Mexico)",
            "es" to "",
            "de" to "Mehrwertsteuer (Mexiko)",
            "fr" to "Taxe sur la valeur ajoutée (Mexique)",
            "ja" to "付加価値税（メキシコ）",
        ),
        mapOf(
            "pt_BR" to "O IVA é cobrado sobre a tarifa da Wise de quem envia pesos mexicanos.",
            "en" to "IVA is charged on Wise's fee when you send Mexican pesos.",
            "es" to "El IVA se cobra sobre la tarifa de Wise al enviar pesos mexicanos.",
            "de" to "Die IVA wird auf die Wise-Gebühr erhoben, wenn Sie mexikanische Pesos senden.",
            "fr" to "L'IVA s'applique aux frais de Wise lorsque vous envoyez des pesos mexicains.",
            "ja" to "メキシコペソを送金する場合、IVAはWiseの手数料に課されます。",
        ),
    ),
    "PHP" to Triple(
        "VAT" to "Value Added Tax (Philippines)",
        mapOf(
            "pt_BR" to "Imposto sobre Valor Agregado (Filipinas)",
            "en" to "",
            "es" to "Impuesto sobre el Valor Añadido (Filipinas)",
            "de" to "Mehrwertsteuer (Philippinen)",
            "fr" to "Taxe sur la valeur ajoutée (Philippines)",
            "ja" to "付加価値税（フィリピン）",
        ),
        mapOf(
            "pt_BR" to "A Wise cobra VAT sobre a própria tarifa de quem envia pesos filipinos.",
            "en" to "Wise charges VAT on its own fee when you send Philippine pesos.",
            "es" to "Wise cobra VAT sobre su propia tarifa al enviar pesos filipinos.",
            "de" to "Wise berechnet VAT auf die eigene Gebühr, wenn Sie philippinische Pesos senden.",
            "fr" to "Wise applique la VAT sur ses propres frais lorsque vous envoyez des pesos philippins.",
            "ja" to "フィリピンペソを送金する場合、WiseはWise自身の手数料にVATを課します。",
        ),
    ),
)

/** Add the tax that the quote of Wise leaves out. The Brazilian one is already in the quote. */
fun addFeeTax(base: String, fee: Double, received: Double, rate: Double): Pair<Double, Double> {
    val tax = fee * (Catalog.wiseFeeTax(base).toDoubleOrNull() ?: 0.0) / 100
    return fee + tax to (received - tax * rate).coerceAtLeast(0.0)
}

fun getWiseTaxMeta(base: String, target: String, lang: String): WiseTaxMeta {
    val l = lang
    val pair = setOf(base.uppercase(), target.uppercase())

    sourceTaxes[base.uppercase()]?.takeIf { Catalog.wiseFeeTax(base).isNotEmpty() }?.let { (name, translated, summary) ->
        return WiseTaxMeta(
            acronym = name.first,
            shortTag = "${tr(l, "wise_fees")} + ${name.first}",
            localName = name.second,
            translatedName = translated[l] ?: "",
            summary = summary[l] ?: summary.getValue("en"),
        )
    }

    if ("BRL" in pair) {
        val trNames = mapOf(
            "pt_BR" to "",
            "en" to "Tax on Financial Operations (Brazil)",
            "es" to "Impuesto sobre Operaciones Financieras (Brasil)",
            "de" to "Steuer auf Finanztransaktionen (Brasilien)",
            "fr" to "Taxe sur les opérations financières (Brésil)",
            "ja" to "金融取引税（ブラジル）",
        )
        val summaries = mapOf(
            "pt_BR" to "Tributo federal brasileiro cobrado sobre operações de câmbio e remessas internacionais. O valor exibido combina a tarifa da Wise com a alíquota de IOF estimada para o par.",
            "en" to "Brazilian federal tax levied on foreign exchange operations and international transfers. The displayed deduction combines Wise's transfer fee with the estimated IOF tax.",
            "es" to "Tributo federal brasileño aplicado a operaciones de cambio y envíos internacionales. La deducción combina la tarifa de Wise con el IOF estimado.",
            "de" to "Brasilianische Bundessteuer auf Devisengeschäfte und Auslandsüberweisungen. Der angezeigte Abzug kombiniert die Wise-Gebühr mit der geschätzten IOF-Steuer.",
            "fr" to "Taxe fédérale brésilienne appliquée aux opérations de change et transferts internationaux. La déduction combine les frais Wise et l'IOF estimé.",
            "ja" to "外国為替取引および国際送金に課されるブラジルの連邦税です。表示額にはWiseの手数料と概算IOFが含まれます。",
        )
        return WiseTaxMeta(
            acronym = "IOF",
            shortTag = "${tr(l, "wise_fees")} + IOF",
            localName = "Imposto sobre Operações Financeiras (Brasil)",
            translatedName = trNames[l] ?: "",
            summary = summaries[l] ?: summaries.getValue("en"),
        )
    }

    val generic = mapOf(
        "pt_BR" to Triple("Taxa Wise", "Tarifa de câmbio e envio (Wise)", "Inclui a tarifa de serviço da Wise e eventuais encargos/impostos locais cobrados na conversão deste par."),
        "en" to Triple("Wise Fee", "Wise transfer & FX fee", "Includes Wise's service fee and any applicable local transfer taxes included in the quote."),
        "es" to Triple("Tarifa Wise", "Comisión e impuestos locales (Wise)", "Incluye la tarifa de servicio de Wise y los posibles impuestos locales aplicados a este par."),
        "de" to Triple("Wise-Gebühr", "Wise-Überweisungs- und Wechselgebühr", "Enthält die Wise-Servicegebühr sowie etwaige lokale Transaktionssteuern für dieses Paar."),
        "fr" to Triple("Frais Wise", "Frais et taxes de change (Wise)", "Inclut les frais de service Wise ainsi que les éventuelles taxes locales applicables."),
        "ja" to Triple("Wise手数料", "Wise送金・両替手数料", "この通貨ペアの見積もりに含まれるWiseのサービス手数料および現地税額の概算です。"),
    )
    val g = generic[l] ?: generic.getValue("en")
    return WiseTaxMeta(
        acronym = g.first,
        shortTag = tr(l, "wise_fees"),
        localName = g.second,
        translatedName = "",
        summary = g.third,
    )
}

/** What Wise deducts in this direction: one line, and the explanation in Markdown. */
fun wiseCosts(base: String, code: String, amount: Double, rate: Double, info: WiseFeeInfo, lang: String, date: String,
    dateText: (String) -> String = { it }): Pair<String, String>? {
    fun t(key: String) = tr(lang, key)
    // The exact binary value, so that a tie is rounded as in the other apps.
    fun money(value: Double) = String.format(Locale.US, "%,.2f", BigDecimal(value).setScale(2, RoundingMode.HALF_EVEN))
    val sent = info.send // the quote was for this amount
    val reported = info.fee.takeIf { it > 0 && sent == amount }
    val fields = listOf(amount, sent, rate, reported ?: (sent * info.feePct / 100), sent * info.effectiveRate)
    val result = NativeCore.run(3, *fields.map { String.format(Locale.US, "%.12f", it) }.toTypedArray()) ?: return null
    val (received, fee, effective) = result.split("\n")
    val meta = getWiseTaxMeta(base, code, lang)
    val tax = Catalog.wiseTax(base)
    // CoinCalc added this tax to the fee, so only here the two parts are known.
    val own = fee.toDouble() / (1 + (tax?.percent?.toDouble() ?: 0.0) / 100)
    val deduction = "-${money(fee.toDouble())} $base / -${money(fee.toDouble() * rate)} $code (-${money(info.feePct)}%)"
    return "${meta.shortTag}: $deduction" to listOf(
        "## $base → $code",
        "${t("wise_sent")} · ${money(amount)} $base",
        "${t("wise_quote")} · 1 $base = ${shortRate(BigDecimal(rate).toPlainString())} $code", date,
        if (tax == null) "" else "${t("wise_fee")} · ${money(own)} $base",
        if (tax == null) "" else "${tax.code} · ${shortRate(tax.percent)}% ${t("cost_on_fee")} (${money(own)} $base) · ${money(fee.toDouble() - own)} $base · ${t("cost_catalog")}",
        "${meta.shortTag} · $deduction",
        "${t("wise_effective")} · 1 $base = ${shortRate(effective)} $code",
        "${t("cost_calculation")} · (${money(amount)} - ${money(fee.toDouble())}) $base × ${shortRate(BigDecimal(rate).toPlainString())} ≈ ${money(received.toDouble())} $code",
        "${t("wise_received")} · ${money(received.toDouble())} $code",
        if (sent == amount) t("wise_exact") else "${t("wise_scaled")} ${money(sent)} $base.",
        if (tax == null) t("wise_one_sum") else "${t("wise_tax_added")} ${shortRate(tax.percent)}%",
        tax?.let { taxSource(lang, it, dateText) }.orEmpty(),
        if (" + " in meta.shortTag) "**${meta.acronym}** · ${meta.localName}" else "",
        meta.translatedName, meta.summary,
    ).filter { it.isNotEmpty() }.joinToString("\n\n")
}
