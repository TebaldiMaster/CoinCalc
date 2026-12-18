package com.tebaldi.coincalc.service

data class WiseTaxMeta(
    val acronym: String,
    val shortTag: String,
    val localName: String,
    val translatedName: String,
    val summary: String,
)

private val TAX_WORD = mapOf(
    "pt_BR" to "imposto",
    "en" to "tax",
    "es" to "impuesto",
    "de" to "Steuer",
    "fr" to "taxe",
    "ja" to "税",
)

fun getWiseTaxMeta(base: String, target: String, lang: String): WiseTaxMeta {
    val l = if (lang in TAX_WORD) lang else "en"
    val tw = TAX_WORD[l] ?: "tax"
    val pair = setOf(base.uppercase(), target.uppercase())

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
            shortTag = "IOF ($tw)",
            localName = "Imposto sobre Operações Financeiras (Brasil)",
            translatedName = trNames[l] ?: "",
            summary = summaries[l] ?: summaries.getValue("en"),
        )
    }

    if ("INR" in pair) {
        val trNames = mapOf(
            "pt_BR" to "Imposto sobre Bens e Serviços / Retido na Fonte (Índia)",
            "en" to "",
            "es" to "Impuesto sobre Bienes y Servicios / Retención en Origen (India)",
            "de" to "Waren- und Dienstleistungssteuer / Quellensteuer (Indien)",
            "fr" to "Taxe sur les biens et services / retenue à la source (Inde)",
            "ja" to "物品サービス税・源泉徴収税（インド）",
        )
        val summaries = mapOf(
            "pt_BR" to "Impostos indianos incidentes sobre conversão de moeda e remessas internacionais, somados à tarifa da Wise.",
            "en" to "Indian taxes applied to currency conversion and cross-border remittances, combined with Wise's transfer fee.",
            "es" to "Impuestos de India aplicados al cambio de divisas y remesas internacionales junto con la tarifa de Wise.",
            "de" to "Indische Steuern auf Währungsumrechnung und Auslandsüberweisungen kombiniert mit der Wise-Gebühr.",
            "fr" to "Taxes indiennes appliquées au change et aux transferts internationaux avec les frais Wise.",
            "ja" to "インドの通貨換算および海外送金に課される税金とWise手数料の概算合計です。",
        )
        return WiseTaxMeta(
            acronym = "GST / TCS",
            shortTag = "GST / TCS ($tw)",
            localName = "Goods and Services Tax / Tax Collected at Source (India)",
            translatedName = trNames[l] ?: "",
            summary = summaries[l] ?: summaries.getValue("en"),
        )
    }

    if ("TRY" in pair) {
        val trNames = mapOf(
            "pt_BR" to "Imposto sobre Transações Bancárias e de Câmbio (Turquia)",
            "en" to "Banking and Insurance Transactions Tax (Turkey)",
            "es" to "Impuesto sobre Transacciones Bancarias y Cambiarias (Turquía)",
            "de" to "Bank- und Versicherungstransaktionssteuer (Türkei)",
            "fr" to "Taxe sur les transactions bancaires et de change (Turquie)",
            "ja" to "銀行・保険取引税（トルコ）",
        )
        val summaries = mapOf(
            "pt_BR" to "Tributo turco sobre compra de moeda estrangeira somado à tarifa da Wise.",
            "en" to "Turkish foreign exchange levy applied to currency purchases, combined with Wise's fee estimate.",
            "es" to "Tributo turco sobre operaciones cambiarias combinado con la tarifa de Wise.",
            "de" to "Türkische Devisentransaktionssteuer kombiniert mit der geschätzten Wise-Gebühr.",
            "fr" to "Taxe turque sur les opérations de change combinée aux frais Wise.",
            "ja" to "トルコの外貨購入に課される取引税とWise手数料の概算合計です。",
        )
        return WiseTaxMeta(
            acronym = "BSMV",
            shortTag = "BSMV ($tw)",
            localName = "Banka ve Sigorta Muameleleri Vergisi (Türkiye)",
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
        shortTag = "${g.first} ($tw)",
        localName = g.second,
        translatedName = "",
        summary = g.third,
    )
}
