"""Dynamic currency-pair Wise tax/fee acronyms and localized explanations."""

from dataclasses import dataclass

from .i18n import tr
from .native_core import run
from .payments import short_rate


@dataclass(frozen=True)
class TaxInfo:
    acronym: str
    short_tag: str      # e.g. "Taxas da Wise + IOF"
    local_name: str     # e.g. "Imposto sobre Operações Financeiras (Brasil)"
    translated_name: str
    summary: str


# Currency-linked FX transaction taxes commonly surfaced on Wise transfers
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
    "INR": {
        "acronym": {"all": "GST / TCS"},
        "local_name": {"all": "Goods and Services Tax / Tax Collected at Source (India)"},
        "translated_name": {
            "pt_BR": "Imposto sobre Bens e Serviços / Retido na Fonte (Índia)",
            "en": "",
            "es": "Impuesto sobre Bienes y Servicios / Retención en Origen (India)",
            "de": "Waren- und Dienstleistungssteuer / Quellensteuer (Indien)",
            "fr": "Taxe sur les biens et services / retenue à la source (Inde)",
            "ja": "物品サービス税・源泉徴収税（インド）",
        },
        "summary": {
            "pt_BR": "Impostos indianos incidentes sobre conversão de moeda e remessas internacionais (LRS). A estimativa soma a tarifa da Wise aos encargos tributários aplicáveis.",
            "en": "Indian taxes applied to currency conversion and cross-border remittances. The estimate combines Wise's fee with applicable GST/TCS charges.",
            "es": "Impuestos de la India aplicados al cambio de divisas y remesas internacionales. La estimación suma la tarifa de Wise y los tributos locales.",
            "de": "Indische Steuern auf Währungsumrechnung und Auslandsüberweisungen, kombiniert mit der regulären Wise-Gebühr.",
            "fr": "Taxes indiennes appliquées au change et aux transferts internationaux, combinées aux frais Wise.",
            "ja": "インドの通貨換算および海外送金に課される税金とWise手数料の合計概算です。",
        },
    },
    "TRY": {
        "acronym": {"all": "BSMV"},
        "local_name": {"all": "Banka ve Sigorta Muameleleri Vergisi (Türkiye)"},
        "translated_name": {
            "pt_BR": "Imposto sobre Transações Bancárias e de Câmbio (Turquia)",
            "en": "Banking and Insurance Transactions Tax (Turkey)",
            "es": "Impuesto sobre Transacciones Bancarias y Cambiarias (Turquía)",
            "de": "Bank- und Versicherungstransaktionssteuer (Türkei)",
            "fr": "Taxe sur les transactions bancaires et de change (Turquie)",
            "ja": "銀行・保険取引税（トルコ）",
        },
        "summary": {
            "pt_BR": "Tributo turco sobre compra de moeda estrangeira (kambiyo). O valor exibido soma a tarifa da Wise ao imposto cambial aplicável.",
            "en": "Turkish foreign exchange transaction levy applied to currency purchases, combined here with Wise's transfer fee estimate.",
            "es": "Tributo turco sobre operaciones cambiarias combinado aquí con la tarifa estimada de Wise.",
            "de": "Türkische Devisentransaktionssteuer kombiniert mit der geschätzten Wise-Überweisungsgebühr.",
            "fr": "Taxe turque sur les opérations de change combinée ici aux frais Wise estimés.",
            "ja": "トルコの外貨購入に課される取引税とWise手数料の概算合計です。",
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


def get_wise_tax_info(base: str, target: str, lang: str) -> TaxInfo:
    """Return dynamic tax acronym, tag and localized explanation for a Wise pair."""
    l = lang if lang in _GENERIC_FEE_META else "en"
    for code in (base.upper(), target.upper()):
        # The Turkish tax is only for who buys another currency with liras.
        if code in _CURRENCY_TAX_META and (code != "TRY" or code == base.upper()):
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


def wise_costs(base, code, amount, rate, info, lang, date) -> tuple[str, str]:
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
    deduction = f"-{fee:,.2f} {base} / -{fee * rate:,.2f} {code} (-{percent:.2f}%)"
    named = [f"**{meta.short_tag.split(' + ')[1]}** · {meta.local_name}", meta.translated_name] if " + " in meta.short_tag else []
    return f"{meta.short_tag}: {deduction}", "\n\n".join(filter(None, (
        f"# {base} → {code}",
        f"{t('wise_sent')} · {amount:,.2f} {base}",
        f"{t('wise_quote')} · 1 {base} = {short_rate(rate)} {code}", date,
        f"{meta.short_tag} · {deduction}",
        f"{t('wise_effective')} · 1 {base} = {short_rate(effective)} {code}",
        f"{t('wise_received')} · {received:,.2f} {code}",
        t("wise_exact") if sent == amount else f"{t('wise_scaled')} {sent:,.2f} {base}.",
        t("wise_one_sum"), *named, meta.summary)))
