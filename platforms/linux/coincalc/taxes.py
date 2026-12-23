"""Dynamic currency-pair Wise tax/fee acronyms and localized explanations."""

from dataclasses import dataclass

from .catalog import catalog
from .i18n import tr
from .native_core import run
from .payments import short_rate, tax_source


@dataclass(frozen=True)
class TaxInfo:
    acronym: str
    short_tag: str      # e.g. "Taxas da Wise + IOF"
    local_name: str     # e.g. "Imposto sobre Operações Financeiras (Brasil)"
    translated_name: str
    summary: str


# Only taxes that Wise itself says it charges. Sources in the notes of stage 05.21.
_CURRENCY_TAX_META: dict[str, dict[str, dict[str, str]]] = {
    "BRL": {
        "acronym": {"all": "IOF"},
        "local_name": {"all": "Imposto sobre Operações Financeiras (Brasil)"},
        "translated_name": {
            "pt_BR": "",
            "en": "Tax on Financial Operations (Brazil)",
            "es": "Impuesto sobre Operaciones Financieras (Brasil)",
            "de": "Steuer auf Finanztransaktionen (Brasilien)",
            "fr": "Taxe sur les opérations financières (Brésil)",
            "ja": "金融取引税（ブラジル）",
        },
        "summary": {
            "pt_BR": "Tributo federal brasileiro cobrado sobre operações de câmbio e remessas internacionais. O valor exibido combina a tarifa da Wise com a alíquota de IOF estimada para o par.",
            "en": "Brazilian federal tax levied on foreign exchange operations and international transfers. The displayed deduction combines Wise's transfer fee with the estimated IOF tax.",
            "es": "Tributo federal brasileño aplicado a operaciones de cambio y envíos internacionales. La deducción combina la tarifa de Wise con el IOF estimado.",
            "de": "Brasilianische Bundessteuer auf Devisengeschäfte und Auslandsüberweisungen. Der angezeigte Abzug kombiniert die Wise-Gebühr mit der geschätzten IOF-Steuer.",
            "fr": "Taxe fédérale brésilienne appliquée aux opérations de change et transferts internationaux. La déduction combine les frais Wise et l'IOF estimé.",
            "ja": "外国為替取引および国際送金に課されるブラジルの連邦税です。表示額にはWiseの手数料と概算IOFが含まれます。",
        },
    },
    "AED": {
        "acronym": {"all": "VAT"},
        "local_name": {"all": "Value Added Tax (United Arab Emirates)"},
        "translated_name": {
            "pt_BR": "Imposto sobre Valor Agregado (Emirados Árabes Unidos)",
            "en": "",
            "es": "Impuesto sobre el Valor Añadido (Emiratos Árabes Unidos)",
            "de": "Mehrwertsteuer (Vereinigte Arabische Emirate)",
            "fr": "Taxe sur la valeur ajoutée (Émirats arabes unis)",
            "ja": "付加価値税（アラブ首長国連邦）",
        },
        "summary": {
            "pt_BR": "A Wise cobra VAT sobre a própria tarifa de quem mora nos Emirados e envia dirhams.",
            "en": "Wise charges VAT on its own fee to UAE residents who send dirhams.",
            "es": "Wise cobra VAT sobre su propia tarifa a los residentes de los Emiratos que envían dírhams.",
            "de": "Wise berechnet Einwohnern der Emirate, die Dirham senden, VAT auf die eigene Gebühr.",
            "fr": "Wise applique la VAT sur ses propres frais aux résidents des Émirats qui envoient des dirhams.",
            "ja": "UAE居住者がディルハムを送金する場合、WiseはWise自身の手数料にVATを課します。",
        },
    },
    "INR": {
        "acronym": {"all": "GST"},
        "local_name": {"all": "Goods and Services Tax (India)"},
        "translated_name": {
            "pt_BR": "Imposto sobre Bens e Serviços (Índia)",
            "en": "",
            "es": "Impuesto sobre Bienes y Servicios (India)",
            "de": "Waren- und Dienstleistungssteuer (Indien)",
            "fr": "Taxe sur les biens et services (Inde)",
            "ja": "物品サービス税（インド）",
        },
        "summary": {
            "pt_BR": "O GST é cobrado sobre a tarifa da Wise. Conforme o valor e a finalidade, a Índia também pode reter o TCS, um adiantamento de imposto de renda que não é tarifa da Wise.",
            "en": "GST is charged on Wise's fee. Depending on the amount and purpose, India may also collect TCS, an advance income tax that is not a Wise fee.",
            "es": "El GST se cobra sobre la tarifa de Wise. Según el importe y la finalidad, India también puede retener el TCS, un anticipo del impuesto sobre la renta que no es una tarifa de Wise.",
            "de": "GST wird auf die Wise-Gebühr erhoben. Je nach Betrag und Zweck kann Indien auch TCS einbehalten, eine Vorauszahlung auf die Einkommensteuer, die keine Wise-Gebühr ist.",
            "fr": "La GST s'applique aux frais de Wise. Selon le montant et le motif, l'Inde peut aussi prélever la TCS, un acompte d'impôt sur le revenu qui ne fait pas partie des frais de Wise.",
            "ja": "GSTはWiseの手数料に課されます。金額と目的によっては、インドがTCSも徴収することがあります。TCSは所得税の前払いで、Wiseの手数料ではありません。",
        },
    },
    "MXN": {
        "acronym": {"all": "IVA"},
        "local_name": {"all": "Impuesto al Valor Agregado (México)"},
        "translated_name": {
            "pt_BR": "Imposto sobre Valor Agregado (México)",
            "en": "Value Added Tax (Mexico)",
            "es": "",
            "de": "Mehrwertsteuer (Mexiko)",
            "fr": "Taxe sur la valeur ajoutée (Mexique)",
            "ja": "付加価値税（メキシコ）",
        },
        "summary": {
            "pt_BR": "O IVA é cobrado sobre a tarifa da Wise de quem envia pesos mexicanos.",
            "en": "IVA is charged on Wise's fee when you send Mexican pesos.",
            "es": "El IVA se cobra sobre la tarifa de Wise al enviar pesos mexicanos.",
            "de": "Die IVA wird auf die Wise-Gebühr erhoben, wenn Sie mexikanische Pesos senden.",
            "fr": "L'IVA s'applique aux frais de Wise lorsque vous envoyez des pesos mexicains.",
            "ja": "メキシコペソを送金する場合、IVAはWiseの手数料に課されます。",
        },
    },
    "PHP": {
        "acronym": {"all": "VAT"},
        "local_name": {"all": "Value Added Tax (Philippines)"},
        "translated_name": {
            "pt_BR": "Imposto sobre Valor Agregado (Filipinas)",
            "en": "",
            "es": "Impuesto sobre el Valor Añadido (Filipinas)",
            "de": "Mehrwertsteuer (Philippinen)",
            "fr": "Taxe sur la valeur ajoutée (Philippines)",
            "ja": "付加価値税（フィリピン）",
        },
        "summary": {
            "pt_BR": "A Wise cobra VAT sobre a própria tarifa de quem envia pesos filipinos.",
            "en": "Wise charges VAT on its own fee when you send Philippine pesos.",
            "es": "Wise cobra VAT sobre su propia tarifa al enviar pesos filipinos.",
            "de": "Wise berechnet VAT auf die eigene Gebühr, wenn Sie philippinische Pesos senden.",
            "fr": "Wise applique la VAT sur ses propres frais lorsque vous envoyez des pesos philippins.",
            "ja": "フィリピンペソを送金する場合、WiseはWise自身の手数料にVATを課します。",
        },
    },
}

_GENERIC_FEE_META = {
    "pt_BR": (
        "Taxa Wise",
        "Tarifa de câmbio e envio (Wise)",
        "Inclui a tarifa de serviço da Wise e eventuais encargos/impostos locais cobrados na conversão deste par de moedas.",
    ),
    "en": (
        "Wise Fee",
        "Wise transfer & FX fee",
        "Includes Wise's service fee and any applicable local transfer taxes included in the quote for this currency pair.",
    ),
    "es": (
        "Tarifa Wise",
        "Comisión e impuestos locales (Wise)",
        "Incluye la tarifa de servicio de Wise y los posibles impuestos locales aplicados a este par de divisas.",
    ),
    "de": (
        "Wise-Gebühr",
        "Wise-Überweisungs- und Wechselgebühr",
        "Enthält die Wise-Servicegebühr sowie etwaige lokale Transaktionssteuern für dieses Währungspaar.",
    ),
    "fr": (
        "Frais Wise",
        "Frais et taxes de change (Wise)",
        "Inclut les frais de service Wise ainsi que les éventuelles taxes locales applicables à cette paire de devises.",
    ),
    "ja": (
        "Wise手数料",
        "Wise送金・両替手数料",
        "この通貨ペアの見積もりに含まれるWiseのサービス手数料および適用可能な現地税額の合計概算です。",
    ),
}


def add_fee_tax(base: str, fee: float, received: float, rate: float) -> tuple[float, float]:
    """Add the tax that the quote of Wise leaves out. The Brazilian one is already in the quote."""
    tax = fee * float(catalog().wise_fee_tax(base) or 0) / 100
    return fee + tax, max(0.0, received - tax * rate)


def get_wise_tax_info(base: str, target: str, lang: str) -> TaxInfo:
    """Return dynamic tax acronym, tag and localized explanation for a Wise pair."""
    l = lang if lang in _GENERIC_FEE_META else "en"
    for code in (base.upper(), target.upper()):
        # The Brazilian tax is charged in both directions. The others only from who sends, while the catalog has them in force.
        if code == "BRL" or (code == base.upper() and code in _CURRENCY_TAX_META and catalog().wise_fee_tax(code)):
            meta = _CURRENCY_TAX_META[code]
            acr = meta["acronym"]["all"]
            local_name = meta["local_name"]["all"]
            translated = meta["translated_name"].get(l, meta["translated_name"].get("en", ""))
            summary = meta["summary"].get(l, meta["summary"]["en"])
            return TaxInfo(
                acronym=acr,
                short_tag=f"{tr(l, 'wise_fees')} + {acr}",
                local_name=local_name,
                translated_name=translated,
                summary=summary,
            )

    tag, local, summ = _GENERIC_FEE_META.get(l, _GENERIC_FEE_META["en"])
    return TaxInfo(
        acronym=tag,
        short_tag=tr(l, "wise_fees"),
        local_name=local,
        translated_name="",
        summary=summ,
    )


def wise_costs(base, code, amount, rate, info, lang, date, date_text=str) -> tuple[str, str]:
    """What Wise deducts in this direction: one line, and the explanation in Markdown."""
    t = lambda key: tr(lang, key)
    sent, percent = float(info["send"]), float(info["fee_pct"])
    reported = float(info.get("fee") or 0) if sent == amount else 0
    fields = (amount, sent, rate, reported or sent * percent / 100, sent * float(info["effective_rate"]))
    result = run(3, *(f"{value:.12f}" for value in fields))  # the quote was for the amount in `sent`
    if not result:
        return "", ""
    received, fee, effective = map(float, result.split("\n"))
    meta = get_wise_tax_info(base, code, lang)
    tax = catalog().wise_tax(base)
    split = ()
    if tax:  # CoinCalc added this tax to the fee, so only here the two parts are known
        percent_text = short_rate(tax["rate_pct"])
        own = fee / (1 + float(tax["rate_pct"]) / 100)
        split = (f"{t('wise_fee')} · {own:,.2f} {base}",
                 f"{tax['tax_code']} · {percent_text}% {t('cost_on_fee')} ({own:,.2f} {base}) · {fee - own:,.2f} {base} · {t('cost_catalog')}")
    deduction = f"-{fee:,.2f} {base} / -{fee * rate:,.2f} {code} (-{percent:.2f}%)"
    named = [f"**{meta.short_tag.split(' + ')[1]}** · {meta.local_name}", meta.translated_name] if " + " in meta.short_tag else []
    return f"{meta.short_tag}: {deduction}", "\n\n".join(filter(None, (
        f"# {base} → {code}",
        f"{t('wise_sent')} · {amount:,.2f} {base}",
        f"{t('wise_quote')} · 1 {base} = {short_rate(rate)} {code}", date,
        *split,
        f"{meta.short_tag} · {deduction}",
        f"{t('wise_effective')} · 1 {base} = {short_rate(effective)} {code}",
        f"{t('cost_calculation')} · ({amount:,.2f} - {fee:,.2f}) {base} × {short_rate(rate)} ≈ {received:,.2f} {code}",
        f"{t('wise_received')} · {received:,.2f} {code}",
        t("wise_exact") if sent == amount else f"{t('wise_scaled')} {sent:,.2f} {base}.",
        f"{t('wise_tax_added')} {percent_text}%" if tax else t("wise_one_sum"),
        tax and tax_source(lang, tax["tax_code"], catalog().tax_origin(tax), date_text), *named, meta.summary)))
