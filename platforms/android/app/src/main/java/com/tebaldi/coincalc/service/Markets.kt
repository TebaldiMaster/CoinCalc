package com.tebaldi.coincalc.service

// Countries of each currency and the most used issuers, which come first in the list. The catalog decides which ones are shown. CLDR names. See docs/issuers.md.
val markets = mapOf(
    "BRL" to linkedMapOf(
        "BR" to listOf("Itaú", "Nubank", "Bradesco", "Banco do Brasil", "Santander", "Inter"),
    ),
    "USD" to linkedMapOf(
        "US" to listOf("Chase", "American Express", "Capital One", "Citi", "Bank of America", "Wells Fargo"),
        "EC" to listOf("Diners Club", "Banco del Pacífico", "Banco Pichincha", "Banco Guayaquil", "Produbanco"),
        "SV" to listOf("Banco Agrícola", "Banco Cuscatlán", "BAC", "Davivienda", "Promerica"),
        "PA" to listOf("BAC", "Banco General", "Banistmo", "Global Bank", "Banesco"),
    ),
    "GBP" to linkedMapOf(
        "GB" to listOf("Barclaycard", "Lloyds", "HSBC", "NatWest", "Capital One", "NewDay"),
    ),
    "JPY" to linkedMapOf(
        "JP" to listOf("Rakuten Card", "NTT Docomo (d Card)", "PayPay Card", "AEON", "Sumitomo Mitsui Card"),
    ),
    "CHF" to linkedMapOf(
        "CH" to listOf("Viseca", "UBS", "Swisscard", "Cembra", "Cornèrcard"),
        "LI" to listOf("LLB (Cornèr Europe)", "VP Bank"),
    ),
    "CAD" to linkedMapOf(
        "CA" to listOf("RBC", "TD", "CIBC", "BMO", "Desjardins", "Scotiabank"),
    ),
    "AUD" to linkedMapOf(
        "AU" to listOf("CommBank", "NAB", "ANZ", "Westpac", "American Express"),
    ),
    "CNY" to linkedMapOf(
        "CN" to listOf("ICBC", "China Construction Bank", "Bank of China", "China Merchants Bank", "CITIC"),
    ),
    "ARS" to linkedMapOf(
        "AR" to listOf("BBVA", "Galicia", "Banco Nación", "Banco Provincia", "Macro", "Santander"),
    ),
    "CLP" to linkedMapOf(
        "CL" to listOf("Banco Falabella", "Banco de Chile", "Bci", "Santander", "BancoEstado"),
    ),
    "UYU" to linkedMapOf(
        "UY" to listOf("OCA", "BROU", "Itaú", "Santander", "BBVA", "Scotiabank"),
    ),
    "PYG" to linkedMapOf(
        "PY" to listOf("Continental", "Itaú", "GNB", "Sudameris", "Familiar"),
    ),
    "COP" to linkedMapOf(
        "CO" to listOf("Nu", "Banco Falabella", "Bancolombia", "Davivienda", "Banco de Bogotá", "Davibank"),
    ),
    "MXN" to linkedMapOf(
        "MX" to listOf("BBVA", "Banamex", "Nu", "Plata", "Santander", "Banorte", "BanCoppel"),
    ),
    "PEN" to linkedMapOf(
        "PE" to listOf("BCP", "Interbank", "BBVA", "Scotiabank", "Banco Falabella", "Banco Ripley"),
    ),
    "KRW" to linkedMapOf(
        "KR" to listOf("Shinhan Card", "Hyundai Card", "Samsung Card", "KB Kookmin Card", "Lotte Card"),
    ),
    "INR" to linkedMapOf(
        "IN" to listOf("HDFC Bank", "SBI Card", "ICICI Bank", "Axis Bank", "IDFC FIRST Bank", "Kotak Mahindra"),
    ),
    "RUB" to linkedMapOf(
        "RU" to listOf("Sber", "T-Bank (Tinkoff)", "Alfa-Bank", "VTB", "Sovcombank"),
    ),
    "TRY" to linkedMapOf(
        "TR" to listOf("Garanti BBVA", "İş Bankası", "Yapı Kredi", "Ziraat", "Akbank", "QNB"),
    ),
    "ZAR" to linkedMapOf(
        "ZA" to listOf("Standard Bank", "Absa", "FNB (FirstRand)", "Capitec", "Nedbank"),
    ),
    "NZD" to linkedMapOf(
        "NZ" to listOf("ANZ", "ASB", "BNZ", "Westpac", "Kiwibank"),
    ),
    "SEK" to linkedMapOf(
        "SE" to listOf("Swedbank", "SEB", "Nordea", "Handelsbanken", "Bank Norwegian", "American Express"),
    ),
    "NOK" to linkedMapOf(
        "NO" to listOf("DNB", "Nordea", "Bank Norwegian", "SpareBank 1", "Morrow Bank"),
    ),
    "DKK" to linkedMapOf(
        "DK" to listOf("Danske Bank", "Nordea", "Jyske Bank", "Nykredit", "Sydbank"),
    ),
    "PLN" to linkedMapOf(
        "PL" to listOf("PKO BP", "Bank Pekao", "Erste Bank Polska", "Bank Millennium", "ING Bank Śląski"),
    ),
    "CZK" to linkedMapOf(
        "CZ" to listOf("Česká spořitelna", "ČSOB", "Komerční banka", "MONETA", "Raiffeisenbank", "mBank"),
    ),
    "HUF" to linkedMapOf(
        "HU" to listOf("MBH Bank", "OTP Bank", "Erste", "K&H", "Raiffeisen", "CIB"),
    ),
    "ILS" to linkedMapOf(
        "IL" to listOf("Isracard", "MAX", "CAL"),
    ),
    "AED" to linkedMapOf(
        "AE" to listOf("Emirates NBD", "Mashreq", "ADCB", "FAB", "HSBC", "RAKBANK"),
    ),
    "SAR" to linkedMapOf(
        "SA" to listOf("SAB", "Al Rajhi", "SNB", "Riyad Bank", "Arab National Bank"),
    ),
    "SGD" to linkedMapOf(
        "SG" to listOf("DBS/POSB", "OCBC", "UOB", "Citi", "Standard Chartered", "HSBC"),
    ),
    "HKD" to linkedMapOf(
        "HK" to listOf("HSBC", "Hang Seng", "Standard Chartered", "Bank of China (Hong Kong)", "Citi"),
    ),
    "TWD" to linkedMapOf(
        "TW" to listOf("CTBC", "Cathay United", "E.SUN", "Taipei Fubon", "Taishin"),
    ),
    "THB" to linkedMapOf(
        "TH" to listOf("KTC", "Kasikornbank", "Bangkok Bank", "UOB", "CardX", "Krungsri"),
    ),
    "IDR" to linkedMapOf(
        "ID" to listOf("BCA", "BRI", "BNI", "Mandiri", "CIMB Niaga", "Bank Mega"),
    ),
    "MYR" to linkedMapOf(
        "MY" to listOf("Maybank", "CIMB", "Hong Leong Bank", "Public Bank", "RHB"),
    ),
    "PHP" to linkedMapOf(
        "PH" to listOf("BDO", "BPI", "Metrobank", "RCBC", "UnionBank"),
    ),
    "EUR" to linkedMapOf(
        "DE" to listOf("Hanseatic Bank", "Advanzia", "TF Bank", "Bank Norwegian", "easybank"),
        "AT" to listOf("card complete", "PayLife (BAWAG)", "Raiffeisen CardService", "American Express", "Advanzia"),
        "BE" to listOf("KBC", "ING", "Belfius", "BNP Paribas Fortis", "Beobank"),
        "BG" to listOf("DSK", "UniCredit Bulbank", "UBB", "Postbank", "Fibank"),
        "CY" to listOf("Bank of Cyprus", "Alpha Bank Cyprus", "Eurobank"),
        "HR" to listOf("PBZ", "Erste", "Zagrebačka banka", "OTP", "HPB", "RBA"),
        "SK" to listOf("ČSOB", "mBank", "Slovenská sporiteľňa", "Tatra banka", "VÚB"),
        "SI" to listOf("NLB", "OTP", "Intesa Sanpaolo", "Sparkasse", "Delavska hranilnica"),
        "ES" to listOf("CaixaBank", "BBVA", "Santander", "Sabadell", "Bankinter", "ING"),
        "EE" to listOf("Swedbank", "SEB", "LHV", "Coop Pank", "Luminor"),
        "FI" to listOf("Nordea", "OP", "S-Pankki", "Danske Bank", "Aktia"),
        "FR" to listOf("BNP Paribas", "Crédit Agricole", "Crédit Mutuel", "Banque Populaire", "Carrefour Banque", "Cetelem"),
        "GR" to listOf("National Bank of Greece", "Eurobank", "Alpha Bank", "Piraeus", "CrediaBank"),
        "IE" to listOf("AIB", "Bank of Ireland", "PTSB", "Avant Money", "Revolut"),
        "IT" to listOf("Nexi", "Intesa Sanpaolo", "UniCredit", "Banco BPM", "American Express", "BNL"),
        "LV" to listOf("Swedbank", "SEB", "Citadele", "Luminor", "BluOr Bank"),
        "LT" to listOf("Swedbank", "SEB", "Citadele", "Luminor", "Artea"),
        "LU" to listOf("Spuerkeess", "BIL", "BGL BNP Paribas", "Raiffeisen", "POST Luxembourg"),
        "MT" to listOf("Bank of Valletta", "HSBC Malta", "APS Bank", "BNF Bank", "Lombard Bank Malta"),
        "NL" to listOf("ICS (inclusive ABN AMRO)", "ING", "Rabobank", "American Express"),
        "PT" to listOf("Cetelem", "Caixa Geral de Depósitos", "Millennium bcp", "Santander", "BPI", "WiZink", "Unibanco"),
    ),
)
