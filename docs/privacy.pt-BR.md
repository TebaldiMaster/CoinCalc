# Política de privacidade do CoinCalc

Vale para os apps CoinCalc 0.5.3. Atualizada em 22/12/2026. [English](privacy.md)

O CoinCalc não tem conta, anúncios nem rastreamento de uso. Ele nunca precisa do número do seu cartão. Não digite esse número em nenhum lugar do app.

## O que fica no seu aparelho

- Preferências, moedas selecionadas e o último valor digitado.
- Escolhas de cartão em Pagar (país, bandeira, emissor e produto) e os custos que você digitou.
- As últimas cotações e o catálogo de tarifas de cartões, com as cópias anteriores.
- Um registro da sessão atual e, depois de uma falha, um resumo do erro. Os registros só são mantidos entre sessões se você ativar essa opção. Nesse caso são apagados após 7 dias, a menos que você desligue a exclusão.

Para remover esses dados, limpe os dados do app ou apague a pasta de dados dele.

## O que o app envia

Cada serviço abaixo recebe o seu endereço IP, como em qualquer conexão à internet, e a maioria dos pedidos inclui o nome e a versão do app.

| Serviço | Quando | O que recebe |
| --- | --- | --- |
| Fontes de cotação e gráficos (Yahoo Finance, AwesomeAPI, Frankfurter, Banco Central do Brasil, Bank of Canada, ExchangeRate-API, CoinGecko, Binance, Kraken) | Ao atualizar cotações ou gráficos | Moedas e datas ou período |
| Wise | Só quando você seleciona a Wise | Moedas e um valor: 1.000, ou o valor digitado no caso descrito abaixo |
| GitHub | Ao procurar atualizações do app ou um novo catálogo de tarifas | O arquivo pedido. O catálogo é dividido por moeda, então o GitHub pode saber a moeda, mas não o emissor nem o cartão |
| Formspree | Só quando você toca em Enviar em um formulário de feedback ou de erro | Sua mensagem, seu e-mail se você informar, a versão do app e o sistema. Relatos de erro incluem também a fonte, as moedas e o registro recente |

## O valor enviado à Wise

As taxas da Wise dependem do valor. O valor digitado só é enviado em **Câmbio**, com a Wise selecionada e **Com imposto** marcado. **Pagar**, os gráficos e a atualização do catálogo nunca o enviam.

Em **Configurações → Comportamento do App → Cotações cambiais** você pode pedir uma pergunta antes do envio ou nunca enviar. O app então consulta 1.000 na Wise e calcula as taxas em proporção.

## Registros nos relatos de erro

Os relatos de erro incluem o registro recente. O app troca o caminho da sua pasta de usuário, mas não remove mais nada dele. O registro lista fontes, moedas e mensagens de erro. No Windows, uma mensagem de erro pode incluir o endereço do pedido que falhou, que em casos raros contém o valor enviado à Wise. Ao abrir uma issue no GitHub pelo app, os e-mails também são removidos.

## Suas escolhas

- Atualizar cotações e tarifas só ao clicar, ou perguntar sempre.
- Desligar a verificação de atualizações do app.
- Usar o app offline, com dados salvos ou valores digitados.

Cada serviço tem a própria política de privacidade. Para dúvidas, abra uma issue no [repositório do CoinCalc](https://github.com/TebaldiMaster/CoinCalc/issues). As issues são públicas, então não inclua dados pessoais.
