# CoinCalc · Emissores para o modo Pagar

**Pesquisa para a v0.5.2.1 · 17 de dezembro de 2026**
**38 moedas fiduciárias · 62 combinações de moeda e mercado · 7 bandeiras previstas**

## Como interpretar a seleção

Em **Pagar**, cada caixinha de pagamento segue a ordem **Moeda → Valor → Bandeira → País de emissão → Emissor**. A primeira caixinha contém somente a referência da compra, sem controles de cartão. As tabelas orientam a escolha de emissores para cada alternativa, filtrados pela bandeira, pelo país do cartão e pela moeda da fatura. Uma compra em USD com cartão brasileiro faturado em BRL usa o perfil do Brasil.

- **Ordem de seleção.** Priorizar cartões ativos ou compras quando há números locais comparáveis. Outros mercados têm dados de saldos, pesquisas de uso, listas setoriais ou comparadores. A última coluna identifica esse critério. A ordem dos nomes é indicativa. Os mercados sem dados de participação permanecem com uma lista de candidatos sem classificação por popularidade.
- **Validação.** Conferir o nome que o consumidor reconhece, o emissor contratual, a bandeira, o produto e o tarifário oficial antes de oferecer o cálculo automático. Uma marca comercial pode corresponder a um cartão emitido por um parceiro. As fontes de mercado não comprovam todas as combinações ou seus encargos.
- **Tamanho do menu.** Priorizar de cinco a dez opções por mercado antes do filtro por bandeira. Mostrar menos quando a rede tem poucos emissores, o mercado é concentrado ou faltam opções confirmadas. Disponibilizar “Outro emissor” e “Não sei”. Produtos indisponíveis ou sem cobertura internacional não recebem uma taxa automática.
- **Moedas compartilhadas.** Os mercados abaixo são uma seleção inicial. A pessoa pode mudar o país de emissão e informar outra combinação. A língua, o endereço e a moeda da loja não definem o país do banco.

## Exemplos de regras por banco e produto

| Mercado | Produto ou emissor | O que verificar ao calcular |
| --- | --- | --- |
| Brasil · BRL | [Nubank comum](https://nubank.com.br/contratos) e [Inter](https://ajuda.inter.co/cartao/o-cartao-que-o-inter-oferece-e-internacional) | O primeiro usa PTAX de venda mais 4%. O segundo divulga a conversão Mastercard mais 4,99% para o cartão descrito. Conferir IOF e benefícios em separado. |
| Estados Unidos · USD | [Chase](https://creditcards.chase.com/rewards-credit-cards/sapphire/preferred) Sapphire Preferred | O produto informa isenção de tarifa de transação estrangeira. Isso é específico do produto. |
| Japão · JPY | [Rakuten Card](https://www.rakuten-card.co.jp/overseas/payment/) | A tabela informa taxa administrativa de 3,63% a partir de março de 2025 para Visa, Mastercard, JCB e American Express. |
| Austrália · AUD | [CommBank](https://www.commbank.com.au/credit-cards/card-fees-charges.html) | A tabela prevê 3,50% em transações internacionais elegíveis Visa e Mastercard e 0% para Ultimate, Neo e Interest-free Low Fee. O produto muda o resultado. |
| Singapura · SGD | [Citi Singapura](https://www.citibank.com.sg/content/cgcpc/sg/prelogin/www-citibank-com-sg/fees-and-rates.html) | O tarifário prevê até 3,25% em operações abrangidas da Visa ou Mastercard. Um teto não equivale ao percentual de todo cartão. |

Esses exemplos documentam decisões de cálculo. Antes de publicar o catálogo, conferir vigência, base de incidência, tarifas já embutidas, exceções e eventuais alterações de produto. O levantamento de emissores cobre todas as moedas do aplicativo. A validação de tarifas para cada produto ainda faz parte da implementação.

## Moedas e mercados de referência

A tabela reúne 37 moedas. O euro tem uma seção própria por país.

| Fatura | País ou mercado | Nomes candidatos ao menu | Critério e fontes |
| --- | --- | --- | --- |
| **BRL** | Brasil | Itaú, Nubank, Bradesco, Banco do Brasil, Santander, Inter | Volume de compras e presença no mercado. [finsidersbrasil.com.br](https://finsidersbrasil.com.br/pagamentos/cartoes/nubank-cresce-o-dobro-do-mercado-de-cartoes-e-os-bancoes-assistem-a-festa-pela-janela/) · [cartoesmilhaseviagens.com.br](https://www.cartoesmilhaseviagens.com.br/cartoes/ranking-os-14-maiores-emissores-de-cartoes-de-credito-do-brasil-em-2026/) |
| **USD** | Estados Unidos | Chase, American Express, Capital One, Citi, Bank of America, Wells Fargo | Volume de compras em 2025. [Capital One](https://ir-capitalone.gcs-web.com/static-files/889c4a84-bb6a-4857-86bf-ed4a75c80e30#page=6) |
| **GBP** | Reino Unido | Barclaycard, Lloyds, HSBC, NatWest, Capital One, NewDay | Participação na carteira e presença. [euromonitor.com](https://www.euromonitor.com/credit-cards-in-the-united-kingdom/report) |
| **JPY** | Japão | Rakuten Card, NTT Docomo (d Card), PayPay Card, AEON, Sumitomo Mitsui Card | Pesquisas de uso e posse. [Mynavi](https://news.mynavi.jp/article/20260123-4018817/) · [MMD](https://release.nikkei.co.jp/attach/694407/01_202507241027.pdf#page=1) |
| **CHF** | Suíça | Viseca, UBS, Swisscard, Cembra, Cornèrcard | Oferta de cartões em estudo de 2026. [moneyland.ch](https://www.moneyland.ch/en/swiss-credit-card-study-2026) |
| **CAD** | Canadá | RBC, TD, CIBC, BMO, Desjardins, Scotiabank | Saldos no 3º trimestre de 2025. [wowa.ca](https://wowa.ca/static/pdfs/Canadian_Lenders_Report_Q3_2025_Wowa_Data_Labs_Redacted_Version-2.pdf#page=82) |
| **AUD** | Austrália | CommBank, NAB, ANZ, Westpac, American Express | Saldos agregados e oferta. [rba.gov.au](https://www.rba.gov.au/payments-and-infrastructure/regulatory-reviews/review-of-payments-system-regulation-2026/2026-06/submissions/pdf/fintech-australia-2-annexure-b-the-initiatives-group-white-paper.pdf#page=5) · [canstar.com.au](https://www.canstar.com.au/providers/credit-cards/) |
| **CNY** | China continental | ICBC, China Construction Bank, Bank of China, China Merchants Bank, CITIC | Relatórios de emissão e circulação com critérios distintos. [finance.sina.cn](https://finance.sina.cn/2026-04-07/detail-inhtsvwv7023041.d.html) · [Deloitte](https://pdf.dfcfw.com/pdf/H3_AP202610131830418477_1.pdf?1791969527000.pdf=#page=80) |
| **ARS** | Argentina | BBVA, Galicia, Banco Nación, Banco Provincia, Macro, Santander | Emissão e financiamento em 2024. [rankingslatam.com](https://rankingslatam.com/blogs/industry-news/credit-and-debit-cards-market-in-argentina-december-2024-rankings) |
| **CLP** | Chile | Banco Falabella, Banco de Chile, Bci, Santander, BancoEstado | Cartões vigentes e oferta. [Banco Falabella](https://downloads.ctfassets.net/p6eyia4djstu/5l0FQj0mRcZ6Aes6XRkvr7/3f3ec0e641e75dafc247714d925ec4cd/Memoria_Anual_2025.pdf#page=112) · [pautafinanciera.cl](https://pautafinanciera.cl/noticias/mejores-tarjetas-de-credito-chile-2026-comparativa-por-banco) |
| **UYU** | Uruguai | OCA, BROU, Itaú, Santander, BBVA, Scotiabank | Cadastro de emissores e ofertas. [BCU](https://www.bcu.gub.uy/Servicios-Financieros-SSF/Tasas-Medias/eras09dme.pdf#page=1) · [tarjetasdecredito.com.uy](https://www.tarjetasdecredito.com.uy/atencion-al-cliente) · [cambio-uruguay.com](https://cambio-uruguay.com/descuentos-con-tarjeta-uruguay) |
| **PYG** | Paraguai | Continental, Itaú, GNB, Sudameris, Familiar | Quantidade em setembro de 2026, recorte sem Ueno. [ratioparaguay.com.py](https://www.ratioparaguay.com.py/que-bancos-pasan-a-liderar-el-negocio-de-las-tarjetas-de-credito-en-paraguay-tras-la-salida-de-ueno-bank/) |
| **COP** | Colômbia | Nu, Banco Falabella, Bancolombia, Davivienda, Banco de Bogotá, Davibank | Quantidades por bandeira. [paymentmedia.com](https://www.paymentmedia.com/news-8207-mastercard-concentra-el--de-las-tarjetas-de-crdito-en-colombia.html) |
| **MXN** | México | BBVA, Banamex, Nu, Plata, Santander, Banorte, BanCoppel | Contratos em setembro de 2026. [El Economista](https://www.eleconomista.com.mx/sectorfinanciero/entrada-nuevos-jugadores-impulsa-numero-tarjetas-credito-hay-20-millones-ano-20261125-845847.html) |
| **PEN** | Peru | BCP, Interbank, BBVA, Scotiabank, Banco Falabella, Banco Ripley | Estatística de cartões e relatório de 2025. [INEI](https://www.inei.gob.pe/media/MenuRecursivo/publicaciones_digitales/Est/Lib2025/libro.pdf#page=178) · [Banco Falabella](https://assets.ctfassets.net/jsyhqx93uo07/16zphgR7ISyAUDTRRYcQcZ/74d0c3c2731cff0c58c39c6d9413475d/Memoria_Anual_2025.pdf#page=16) |
| **KRW** | Coreia do Sul | Shinhan Card, Hyundai Card, Samsung Card, KB Kookmin Card, Lotte Card | Valor de compras em 2025. [KRX](https://kind.krx.co.kr/external/2026/06/04/000640/20260604001692/10603.htm) |
| **INR** | Índia | HDFC Bank, SBI Card, ICICI Bank, Axis Bank, IDFC FIRST Bank, Kotak Mahindra | Cartões em circulação em agosto de 2026. [RBI](https://www.rbi.org.in/Scripts/ATMView.aspx) · [caakhilesh.in](https://caakhilesh.in/lab/credit-card-finder/popular/) |
| **RUB** | Rússia | Sber, T-Bank (Tinkoff), Alfa-Bank, VTB, Sovcombank | Referência histórica, sem ativação internacional automática. [kommersant.ru](https://www.kommersant.ru/doc/5157119) · [Mastercard](https://www.mastercard.com/sea/en/news-and-trends/press/2022/march/mastercard-statement-on-suspension-of-russian-operations.html) · [Visa](https://usa.visa.com/about-visa/newsroom/press-releases.releaseid.18871.html) |
| **TRY** | Turquia | Garanti BBVA, İş Bankası, Yapı Kredi, Ziraat, Akbank, QNB | Volume de pagamentos à vista. [Decisão concorrencial](https://www.kfd.com.tr/kararlar/ziraat-bankasi-vakif-katilim-arasinda-akdedilen-25-43-1042-625) |
| **ZAR** | África do Sul | Standard Bank, Absa, FNB (FirstRand), Capitec, Nedbank | Participação e concorrência. [euromonitor.com](https://www.euromonitor.com/credit-cards-in-south-africa/report) · [citizen.co.za](https://www.citizen.co.za/business/discovery-and-tymebank-take-market-share-who-is-losing/) |
| **NZD** | Nova Zelândia | ANZ, ASB, BNZ, Westpac, Kiwibank | Oferta e presença bancária. [canstar.co.nz](https://www.canstar.co.nz/star-rating-reports/credit-cards-award-2026/) · [Commerce Commission](https://www.comcom.govt.nz/__data/assets/pdf_file/0018/362034/Executive-summary-Final-report-Personal-banking-services-market-study-20-August-2024.pdf#page=3) |
| **SEK** | Suécia | Swedbank, SEB, Nordea, Handelsbanken, Bank Norwegian, American Express | Oferta e destaque do setor. [kreditio.se](https://kreditio.se/alla-kreditkort/) · [euromonitor.com](https://www.euromonitor.com/credit-cards-in-sweden/report) |
| **NOK** | Noruega | DNB, Nordea, Bank Norwegian, SpareBank 1, Morrow Bank | Liderança e oferta. [euromonitor.com](https://www.euromonitor.com/credit-cards-in-norway/report) · [loansinnorway.no](https://loansinnorway.no/credit-cards/) |
| **DKK** | Dinamarca | Danske Bank, Nordea, Jyske Bank, Nykredit, Sydbank | Oferta publicada, rever nomes após fusões. [kreditkortene.dk](https://kreditkortene.dk/udbydere/) · [sydbank.dk](https://www.sydbank.dk/privat/daglig-oekonomi/kort/mastercard) |
| **PLN** | Polônia | PKO BP, Bank Pekao, Erste Bank Polska, Bank Millennium, ING Bank Śląski | Carteiras e evolução no 3º trimestre de 2026. [Puls Biznesu](https://www.pb.pl/raport-liczba-kart-kredytowych-iii-kwartal-2026-r-1271099) |
| **CZK** | Tchéquia | Česká spořitelna, ČSOB, Komerční banka, MONETA, Raiffeisenbank, mBank | Comparação de produtos. [moneyzin.cz](https://www.moneyzin.cz/srovnani-kreditnich-karet/) |
| **HUF** | Hungria | MBH Bank, OTP Bank, Erste, K&H, Raiffeisen, CIB | Liderança e comparação de produtos. [euromonitor.com](https://www.euromonitor.com/credit-cards-in-hungary/report) · [wise.com](https://wise.com/hu/blog/mi-az-a-hitelkartya) |
| **ILS** | Israel | Isracard, MAX, CAL | Três empresas de cartões identificadas pelo regulador, conferir banco parceiro. [Banco de Israel](https://www.boi.org.il/media/ms2bdzvf/israels-banking-system-annual-survey-2024.pdf#page=135) · [duns100.co.il](https://www.duns100.co.il/en/rating/Gradings/Credit_cards/2025) |
| **AED** | Emirados Árabes Unidos | Emirates NBD, Mashreq, ADCB, FAB, HSBC, RAKBANK | Pesquisa com 500 residentes. [userq.com](https://userq.com/blog-uae-credit-card-usage-habits/) |
| **SAR** | Arábia Saudita | SAB, Al Rajhi, SNB, Riyad Bank, Arab National Bank | Gastos e cartões reportados, amostra parcial. [darbpay.com](https://darbpay.com/resources/blog/who-is-saudi-arabias-biggest-card-issuer) |
| **SGD** | Singapura | DBS/POSB, OCBC, UOB, Citi, Standard Chartered, HSBC | Pesquisa de usuários e oferta. [SMU](https://www.smu.edu.sg/sites/default/files/archives/ise/ise.smu.edu.sg/sites/ise.smu.edu.sg/files/pastresultdownoads/CSISG2022_Q4_Media%20Deck_FINAL_v110423%20%281%29.pdf#page=63) · [moneysmart.sg](https://www.moneysmart.sg/credit-cards) |
| **HKD** | Hong Kong | HSBC, Hang Seng, Standard Chartered, Bank of China (Hong Kong), Citi | Participantes relevantes e oferta. [kenresearch.com](https://www.kenresearch.com/hong-kong-credit-cards-market) · [paylo.hk](https://www.paylo.hk/en/issuers) |
| **TWD** | Taiwan | CTBC, Cathay United, E.SUN, Taipei Fubon, Taishin | Valor das compras em 2024. [cmmedia.com.tw](https://www.cmmedia.com.tw/home/articles/51970) |
| **THB** | Tailândia | KTC, Kasikornbank, Bangkok Bank, UOB, CardX, Krungsri | Estrutura setorial e dados da KTC. [krungsri.com](https://www.krungsri.com/en/research/industry/industry-outlook/financial-services/credit-card/io/credit-card-2024-2026) · [SEC Tailândia](https://market.sec.or.th/public/idisc/Download?FILEID=dat%2Fnews%2F202604%2F0689NWS170420261751246220E.pdf#page=3) |
| **IDR** | Indonésia | BCA, BRI, BNI, Mandiri, CIMB Niaga, Bank Mega | Índice de marcas de crédito, não mede volume de compras. [marketing.co.id](https://marketing.co.id/wp-content/uploads/2026/01/MM_FEB-26_Tabel-TBI-2026.pdf#page=12) |
| **MYR** | Malásia | Maybank, CIMB, Hong Leong Bank, Public Bank, RHB | Participação e oferta. [TA Research](https://cdn1.i3investor.com/my/files/dfgs88n/2025/12/31/1591816600--556478252.pdf#page=7) · [ringgitplus.com](https://ringgitplus.com/en/credit-card/) |
| **PHP** | Filipinas | BDO, BPI, Metrobank, RCBC, UnionBank | Carteira e associação de emissores. [CCAP](https://www.ccap.net.ph/credit-card-basics/ccap-members-table-of-fees-and-charges/) · [pmlc.net](https://pmlc.net/en/philippines-industry-share/) |

**Rússia.** As comunicações de [Mastercard](https://www.mastercard.com/sea/en/news-and-trends/press/2022/march/mastercard-statement-on-suspension-of-russian-operations.html) e [Visa](https://usa.visa.com/about-visa/newsroom/press-releases.releaseid.18871.html) indicam restrições de uso internacional. A lista histórica de bancos não comprova disponibilidade. Exigir confirmação atual da rede e do emissor para a operação.

## Outros mercados com fatura em USD ou CHF

| Fatura | País ou mercado | Nomes candidatos ao menu | Critério e fontes |
| --- | --- | --- | --- |
| **USD** | Equador | Diners Club, Banco del Pacífico, Banco Pichincha, Banco Guayaquil, Produbanco | Estudo de emissores. [rankingslatam.com](https://rankingslatam.com/es-la/products/credit-card-market-in-ecuador-industry-statistics-and-issuers-ranking) |
| **USD** | El Salvador | Banco Agrícola, Banco Cuscatlán, BAC, Davivienda, Promerica | Oferta e presença bancária. [masmoni.com](https://masmoni.com/el-salvador/bancos) · [abansa.net](https://abansa.net/wp-content/uploads/2026/02/Ranking-Bancario-diciembre-2025.pdf#page=36) |
| **USD** | Panamá | BAC, Banco General, Banistmo, Global Bank, Banesco | Comparação do órgão de defesa do consumidor. [Acodeco](https://www.acodeco.gob.pa/inicio/wp-content/uploads/2025/02/TarjetaCredito_Feb2025.pdf#page=3) |
| **CHF** | Liechtenstein | LLB (Cornèr Europe), VP Bank | Oferta local confirmada nesta pesquisa, lista parcial. [snb.ch](https://www.snb.ch/public/asset/en/www-snb-ch/publications/communication/annual-report/annrep_2025_komplett/publications0_en/annrep_2025_komplett.en.pdf#page=124) · [LLB](https://llb.li/de/die-llb/ueber-uns/unsere-struktur/newsroom/2023/finanzielle-flexibilitaet) · [vpbank.com](https://www.vpbank.com/sites/default/files/VPBLI_Bro_Dienstleistungen%20und%20Konditionen%20Basis_DE.pdf#page=12) |

## Euro por país de emissão

A relação de países segue os 21 membros da área do euro na União Europeia segundo o [Conselho da UE](https://www.consilium.europa.eu/en/policies/the-euro-facts-and-figures/). A pessoa escolhe o país de emissão em vez de percorrer uma única lista europeia.

| Fatura | País ou mercado | Nomes candidatos ao menu | Critério e fontes |
| --- | --- | --- | --- |
| **EUR** | Alemanha | Hanseatic Bank, Advanzia, TF Bank, Bank Norwegian, easybank | Oferta de cartões sem anuidade. [guide-germany.com](https://www.guide-germany.com/de/finance/card-issuers) |
| **EUR** | Áustria | card complete, PayLife (BAWAG), Raiffeisen CardService, American Express, Advanzia | Emissores e programas comerciais. [how-to-austria.com](https://www.how-to-austria.com/de/banking/card-issuers) · [americanexpress.com](https://www.americanexpress.com/at/kundenservice/faq.welche-karten-bietet-mir-american-express-in-osterreich.html) · [advanzia.com](https://advanzia.com/de/privatkunden) |
| **EUR** | Bélgica | KBC, ING, Belfius, BNP Paribas Fortis, Beobank | Oferta. [mes-finances.be](https://www.mes-finances.be/carte-de-credit/) |
| **EUR** | Bulgária | DSK, UniCredit Bulbank, UBB, Postbank, Fibank | Lista de emissores. [creditcard.bg](https://creditcard.bg/banki) |
| **EUR** | Chipre | Bank of Cyprus, Alpha Bank Cyprus, Eurobank | Oferta identificada. [gov.cy](https://www.gov.cy/mof/comparefees/pistotikes-kartes/parochi-pistotikis-kartas/) · [bankofcyprus.com](https://www.bankofcyprus.com/en-gb/Personal/cards/Personal/Credit/visa-credit/) |
| **EUR** | Croácia | PBZ, Erste, Zagrebačka banka, OTP, HPB, RBA | Comparação de produtos. [top7.hr](https://www.top7.hr/financije/najbolje-kreditne-kartice-hrvatska) |
| **EUR** | Eslováquia | ČSOB, mBank, Slovenská sporiteľňa, Tatra banka, VÚB | Comparação e tarifário. [banky.sk](https://banky.sk/20750-sk/porovnanie-kreditnych-kariet/) · [vub.sk](https://www.vub.sk/ludia/informacny-servis/urokove-sadzby/urokove-sadzby-pre-kreditne-karty.html) |
| **EUR** | Eslovênia | NLB, OTP, Intesa Sanpaolo, Sparkasse, Delavska hranilnica | Confirmar modalidade de pagamento diferido. [bsi.si](https://www.bsi.si/sl/fizicne-osebe/pregled-in-analiza-nadomestil) · [zps.si](https://www.zps.si/aktualne-vsebine/trzni-pregledi/december-cas-druzenja-ali-zapravljanja-402) |
| **EUR** | Espanha | CaixaBank, BBVA, Santander, Sabadell, Bankinter, ING | Comparador de consumidores. [ocu.org](https://www.ocu.org/dinero/tarjetas/entidades-tarjetas) |
| **EUR** | Estônia | Swedbank, SEB, LHV, Coop Pank, Luminor | Oferta e cadastro de instituições. [scope.ee](https://scope.ee/et/service/laenude-kodulaenude-liisingu-ja-faktooringu-vahendus/krediitkaardi-valimine-ja-vordlus) · [fi.ee](https://fi.ee/et/print/view/pdf/subjects/page_subjects#page=1) |
| **EUR** | Finlândia | Nordea, OP, S-Pankki, Danske Bank, Aktia | Oferta. [korttivertailu.fi](https://korttivertailu.fi/) |
| **EUR** | França | BNP Paribas, Crédit Agricole, Crédit Mutuel, Banque Populaire, Carrefour Banque, Cetelem | Verificar a modalidade de compra à vista de cada produto. [Tarifs bancaires](https://www.tarifs-bancaires.gouv.fr/pdf/resultats/field_cotis_carte_d_bit_diff#page=1) · [taux.com](https://www.taux.com/credit-consommation/credit-renouvelable/) |
| **EUR** | Grécia | National Bank of Greece, Eurobank, Alpha Bank, Piraeus, CrediaBank | Oferta. [simplymoney.gr](https://simplymoney.gr/sygkrisi-pistotikon-karton/) |
| **EUR** | Irlanda | AIB, Bank of Ireland, PTSB, Avant Money, Revolut | Comparação de produtos. [ccpc.ie](https://www.ccpc.ie/manage-your-money/borrowing-money/compare-credit-cards/credit-cards-comparison-tool) · [switcher.ie](https://switcher.ie/credit-cards/providers/) |
| **EUR** | Itália | Nexi, Intesa Sanpaolo, UniCredit, Banco BPM, American Express, BNL | Oferta e programas parceiros. [migliorecartadicredito.com](https://www.migliorecartadicredito.com/metodologia-ricerca-carte-di-credito/) |
| **EUR** | Letônia | Swedbank, SEB, Citadele, Luminor, BluOr Bank | Oferta e tarifário. [naudas.lv](https://naudas.lv/labakas-kreditkartes-latvija) · [bluorbank.lv](https://www.bluorbank.lv/api/file/29824#page=18) |
| **EUR** | Lituânia | Swedbank, SEB, Citadele, Luminor, Artea | Oferta. [visiprocentai.lt](https://visiprocentai.lt/kredito-korteles/) |
| **EUR** | Luxemburgo | Spuerkeess, BIL, BGL BNP Paribas, Raiffeisen, POST Luxembourg | Oferta, confirmar modalidade de cada produto. [giraffy.com](https://giraffy.com/lu/fr/banking/credit-cards) · [post.lu](https://www.post.lu/fr/particuliers/finance/nos-cartes/visa-classic) |
| **EUR** | Malta | Bank of Valletta, HSBC Malta, APS Bank, BNF Bank, Lombard Bank Malta | Instituições com cartões, confirmar produtos de crédito. [thepaymentsassociation.eu](https://www.thepaymentsassociation.eu/sites/default/files/content-files/PAEU_KeyPlayers_2025.pdf#page=153) |
| **EUR** | Países Baixos | ICS (inclusive ABN AMRO), ING, Rabobank, American Express | Emissores e produtos parceiros. [consumentenbond.nl](https://www.consumentenbond.nl/betaalrekening/creditcards) |
| **EUR** | Portugal | Cetelem, Caixa Geral de Depósitos, Millennium bcp, Santander, BPI, WiZink, Unibanco | Liderança e oferta. [euromonitor.com](https://www.euromonitor.com/credit-cards-in-portugal/report) · [how-to-portugal.com](https://www.how-to-portugal.com/pt/finance/card-issuers) |

## Critérios para colocar um emissor em produção

1. Registrar país, moeda de fatura, nome comercial, instituição responsável, produto, bandeiras elegíveis e disponibilidade de compras internacionais à vista.
2. Guardar a fonte e a data da cotação, a regra de conversão, os custos adicionais, a base de cálculo de cada tributo, as isenções e a data de vigência. Distinguir a taxa já embutida de um encargo adicional.
3. Verificar uma compra comum, uma cotação com acréscimo embutido, uma seleção incompatível e a falta de dados. Marcar qualquer estimativa parcial e explicar no botão de ajuda o que ficou de fora.
4. Revisar os dados antes de cada versão e retirar regras vencidas. Manter o ajuste manual e preservar as escolhas válidas do usuário sem coletar dados sigilosos do cartão.
