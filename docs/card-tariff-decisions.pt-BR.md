# Tarifas dos cartões: decisões do projeto

Cópia das decisões aprovadas pelo responsável pelo projeto em 19/12/2026, no planejamento da tarefa 05 da v0.5.3. O texto já inclui as mudanças que as decisões 20 a 27 fizeram nas anteriores. Os números são os citados no checklist técnico e nas notas de cada etapa.

As decisões 01 a 08 não têm número no texto original. A correspondência é:

| Número | Assunto | Onde está |
| --- | --- | --- |
| 01 | Classificação por precisão | Precisão da cotação no menu Cartão |
| 02 | Última cotação oficial armazenada | Fonte oficial temporariamente indisponível |
| 03 | Validade configurável da cotação | Prazo configurável |
| 04 | Alternativas para cotação indisponível | Sem cotação oficial válida |
| 05 | Automação integral | Atualização das tarifas |
| 06 | Tolerância de tarifas | Tolerância por falta de reconfirmação, com a decisão 20 |
| 07 | Prazo de três dias úteis | Prazo configurável e Tolerância por falta de reconfirmação |
| 08 | Gatilhos de atualização | Escopo e decisões 17 e 24 |

No modo Pagar, o usuário deve poder escolher um cartão com tarifa conhecida ou informar as taxas manualmente. A ajuda deve explicar quais dados sustentam a estimativa.

## Escopo

- Levantar a cobertura dos emissores e cartões nas 38 moedas fiduciárias e nos 62 mercados do levantamento anterior. Registrar fontes, condições e lacunas.
- Mostrar apenas emissores com tarifas conhecidas para aquela combinação de país, moeda e bandeira. Usar o campo de produto como menu Cartão quando as condições variarem.
- Oferecer Outros para informar as taxas manualmente em cada moeda de origem. Não solicitar o número do cartão.
- Em **Configurações → Comportamento do App**, permitir alterar os gatilhos de atualização. Por padrão, verificar as tarifas ao abrir o aplicativo, pelo botão superior e, em Pagar, após completar a seleção do cartão. A digitação e a calculadora usam dados locais válidos.

## Precisão da cotação no menu Cartão

- **Cotação oficial.** Tarifa confirmada e cotação aplicável do emissor ou da bandeira disponível para a operação.
- **Cotação de referência.** Tarifa confirmada e cotação aproximada identificada na estimativa.
- **Outros.** Se a tarifa for desconhecida, o usuário pode informá-la manualmente. O produto sem tarifa confirmada fica fora dos dois grupos.

**Fonte oficial temporariamente indisponível.** Preservar o cartão selecionado. Quando o usuário iniciar a atualização, perguntar antes de usar a última cotação oficial compatível dentro do prazo. Mostrar data, hora e alerta de possível defasagem. Não trocar automaticamente para a cotação de referência.

**Prazo configurável.** O usuário pode alterar nas configurações o tempo máximo de uso da cotação oficial armazenada. O padrão é de três dias úteis do mercado correspondente. Esse prazo não estende a vigência das tarifas do cartão.

**Sem cotação oficial válida.** Se a fonte estiver indisponível e a cotação armazenada tiver vencido ou não existir, perguntar ao usuário se prefere usar uma cotação de referência, informar a cotação manualmente ou aguardar a fonte oficial. Oferecer a opção de memorizar a escolha. Preservar o cartão e as tarifas vigentes.

## Atualização das tarifas

**Automação integral.** Publicar sem aprovação manual as alterações de fontes oficiais que passarem pelas verificações de consistência. Manter histórico de versões e permitir reversão. Uma alteração que falhe na validação não substitui uma regra ainda válida. A extração automática pode interpretar incorretamente dados de páginas e PDFs.

**Tolerância por falta de reconfirmação.** O prazo configurável de três dias úteis por padrão vale apenas quando não se consegue reconfirmar a tarifa e não há informação oficial de que ela deixou de valer. Mostrar o aviso de defasagem. Ao fim do prazo, pedir preenchimento manual se não houver regra válida. A validade da cotação cambial é independente.

## Planejamento técnico

**09 — Duas seções retráteis independentes** em Configurações → Comportamento do App.

- **Cotações cambiais.** Controla as consultas de câmbio e o prazo de uso da última cotação oficial armazenada.
- **Tarifas dos cartões.** Controla as consultas e o prazo de tolerância por falta de reconfirmação. Não permite reativar tarifas revogadas.

Cada prazo começa em três dias úteis. Alterar uma seção preserva as preferências da outra.

**10 — Atualização após digitação.** Somente em Câmbio, com Wise selecionada manualmente e “Com imposto” marcado, atualizar após uma pausa na digitação mesmo que a atualização geral após digitar esteja desativada. Respeitar a preferência de privacidade do item 21. Essa exceção não autoriza trocar a fonte nem consultar tarifas de cartão.

**11 — Arquitetura híbrida.** Uma automação central pesquisa e valida as tarifas e regras financeiras. O aplicativo consulta as cotações nas APIs oficiais acessíveis e autorizadas. O núcleo Rust faz os cálculos no dispositivo com o catálogo local e as cotações disponíveis. A distribuição do catálogo é independente das versões do aplicativo.

**12 — Hospedagem no GitHub.** Usar o repositório público CoinCalc-Data, GitHub Actions para coleta e validação e GitHub Releases para os catálogos versionados. Permitir adicionar outras fontes de distribuição futuramente.

**Atualização solicitada pelo usuário.** Quando uma seleção ou o botão de atualizar iniciar uma consulta ao catálogo, abrir uma janela com o andamento e a ação Cancelar. Executar a consulta em segundo plano, sem bloquear a interface. Cancelar preserva os dados locais e descarta respostas tardias daquela solicitação.

**Fonte indisponível.** Informar qual fonte falhou e oferecer Usar último dado e Tentar novamente. Identificar o dado salvo, a data e a hora. Respeitar os prazos de validade e tolerância. Se não houver dado elegível, explicar o motivo, manter a tentativa disponível e oferecer as alternativas aplicáveis ao tipo de dado.

**Exemplo.** Selecionar cartão → Atualizando tarifas… → Cancelar ou concluir. Em caso de falha → Usar último dado ou Tentar novamente. A consulta do dispositivo verifica o catálogo publicado. A coleta central segue seu próprio calendário.

**13 — Frequência por categoria.** O GitHub Actions pesquisa impostos e alterações regulatórias a cada 6 horas, tarifas dos emissores diariamente e o catálogo de bancos, bandeiras e produtos semanalmente. O administrador também pode iniciar uma execução manual. Esses intervalos são independentes das consultas do aplicativo.

**14 — Publicação imediata.** Ao fim de cada pesquisa que detectar e validar mudanças efetivas, publicar automaticamente uma nova versão do catálogo no GitHub Releases. Uma pesquisa sem mudanças não gera versão. A data de publicação é independente da vigência da regra. Uma tarifa anunciada para o futuro só vale nos cálculos a partir da data indicada pelo emissor.

**15 — Distribuição em duas etapas.** Incluir o catálogo completo na instalação. Desde a primeira atualização online, baixar apenas arquivos alterados. Depois, oferecer nas configurações a escolha entre download integral, seletivo por mercado e incremental, mantendo o incremental como padrão.

**Preferências de atualização.** Em Comportamento do App, oferecer “Atualizar sempre”, “Ao clicar automaticamente” e “Perguntar sempre ao clicar”. A forma de baixar os dados e o momento de consultar atualizações são escolhas distintas.

Ao completar uma seleção inédita, verificar automaticamente se há atualização, salvo preferência aplicável que exija confirmação. Não consultar tarifas durante as escolhas intermediárias.

**16 — Hierarquia global → moeda → cartão.** Aplicar a preferência mais específica disponível. O cartão herda a opção da moeda de faturamento e a moeda herda a global, salvo exceção explícita. Não há configuração intermediária por emissor.

**Exemplo.** Se BRL exige confirmação, um cartão novo com fatura em reais também exige confirmação desde o primeiro uso. Uma exceção para um cartão afeta somente aquele cartão.

**17 — Momento da consulta.** Aplicar a hierarquia do item 16. Para tarifas de cartão, as alterações da tabela só disparam a consulta ou a confirmação quando a seleção estiver completa, conforme o item 24. As consultas de câmbio continuam independentes.

| Evento | Atualizar sempre | Ao clicar automaticamente | Perguntar sempre ao clicar |\n| --- | --- | --- | --- |\n| Abrir o aplicativo | Atualizar | Dados locais | Dados locais |\n| Selecionar moeda ou cartão | Atualizar | Atualizar | Perguntar |\n| Alterar emissor, bandeira ou país | Atualizar | Atualizar | Perguntar |\n| Botão superior de atualizar | Atualizar | Atualizar | Perguntar |\n| Digitar valores | Dados locais | Dados locais | Dados locais |

Preservar a exceção da Wise do item 10. “Atualizar sempre” não inclui consultas periódicas enquanto o aplicativo estiver aberto.

**18 — Confirmação conjunta com seleção individual.** Reunir em uma janela os itens que exigem autorização, com seleção individual e “Selecionar todos”. Aplicar somente os itens confirmados desse grupo. A atualização tributária do item 23 é automática e não participa dessa seleção.

**19 — Arquivos por moeda e aplicação seletiva local.** Partir do catálogo incluído na instalação e atualizar por moeda. Aplicar apenas os registros comerciais autorizados e preservar a versão e a validade dos demais. Controlar separadamente a vigência tributária do item 23. A versão baixada não comprova a atualização de todos os cartões.

**Exemplo.** Se o usuário autorizar Nubank e desmarcar Inter, o aplicativo baixa BRL.json uma vez. Atualiza Nubank e mantém o registro anterior do Inter, sujeito às regras de validade e tolerância. A solicitação do arquivo identifica a moeda, sem especificar o emissor ou o cartão.

## Decisões da revisão crítica

**20 — Revogação confirmada.** A partir da vigência da revogação, suspender o uso da tarifa anterior assim que o aplicativo tomar conhecimento da mudança, inclusive para cartões salvos. Se não houver substituta válida, preservar a seleção e oferecer preenchimento manual. Não interpretar revogação como tarifa zero.

**21 — Privacidade da Wise.** Em Configurações → Comportamento do App, permitir que o usuário escolha como o CoinCalc trata o valor enviado à Wise. Por padrão, transmitir o valor real apenas em Câmbio com Wise e “Com imposto” marcado. Em Pagar e Câmbio sem imposto, usar valor padronizado se necessário. Não incluir o valor da operação em gráficos nem na atualização do catálogo. Documentar essa política.

**21.1 — Wise somente por seleção manual.** Excluir a Wise das alternativas automáticas em ambos os modos. Mostrar e aplicar “Com imposto” exclusivamente em Câmbio com fonte fiduciária Wise. Em Pagar, a Wise escolhida manualmente fornece apenas a cotação de referência. Ignorar a marcação salva, não deduzir custos da Wise nem enviar o valor real à Wise. Os encargos do cartão seguem suas próprias regras.

**22 — Falhas parciais.** Isolar apenas os registros problemáticos. Publicar imediatamente as alterações validadas e independentes. Registrar a falha e tentar novamente nas próximas coletas. Manter o dado anterior somente se ainda for admissível pelas regras de validade, tolerância e revogação.

**23 — Impostos compartilhados.** Aplicar automaticamente a mudança tributária oficialmente confirmada a todos os cartões e operações abrangidos a partir da vigência, respeitando isenções. Avisar o usuário sobre a alteração. A autorização de tarifas comerciais não interfere nessa atualização, que tampouco autoriza trocar o spread de um cartão.

**24 — Consultar após completar a seleção.** Em Pagar, usar o catálogo local durante a escolha de moeda, país, bandeira, emissor e cartão. Quando todos os campos necessários identificarem um perfil compatível, aplicar a preferência de atualização uma vez para essa combinação. Se o produto for necessário para distinguir tarifas, aguardar sua seleção. Não abrir janelas nas etapas intermediárias. Descartar respostas de uma combinação que deixou de estar selecionada. “Outros” mantém a entrada manual.

**25 — Primeira execução sem internet.** Cada versão do aplicativo inclui o catálogo completo de mercados, emissores e cartões verificados disponível na compilação. Usar os dados locais conforme sua vigência original. A data de instalação não renova prazos. Permitir informar a cotação manualmente quando não houver uma válida. Na primeira consulta online, comparar a versão local com a publicada e respeitar as preferências de atualização.

**26 — Recuperação mediante confirmação.** Se o catálogo em uso estiver corrompido, explicar o problema e apresentar as cópias recuperáveis com versão, origem e data. Restaurar apenas a cópia escolhida após confirmação explícita. Antes de oferecê-la, verificar autenticidade, integridade e compatibilidade. Preservar vigências, preferências e revogações conhecidas. Cancelar não substitui os dados. Se nenhuma cópia for utilizável, manter disponível o preenchimento manual.

**26.1 — Retenção configurável.** Em Configurações → Comportamento do App, permitir escolher quantas versões anteriores válidas do catálogo manter no dispositivo. O padrão é de três backups, além da versão em uso e do catálogo original da instalação. A restauração continua sujeita à confirmação do usuário.

**27 — Brasil como piloto, depois pesquisa paralela por região.** A base inicial tem 327 entradas de emissor por mercado em 62 mercados e 38 moedas. O Mercado Pago entra no levantamento além dos seis emissores do cadastro brasileiro.

**Piloto brasileiro.** Pesquisar Itaú, Nubank, Bradesco, Banco do Brasil, Santander, Inter e Mercado Pago. Documentar a instituição emissora, o produto, a bandeira, a regra de conversão, os encargos já incluídos, as tarifas adicionais, os tributos, as isenções, a vigência e a fonte oficial. Registrar lacunas sem presumir tarifa zero.

**Modelo reutilizável.** Validar no Brasil como documentar um produto confirmado, uma condição que varia por cartão e uma fonte incompleta. Reutilizar a estrutura e os critérios de evidência. Cada mercado terá regras locais próprias.

**Expansão internacional.** Após validar o modelo brasileiro, pesquisar os outros 61 mercados em paralelo por região. Verificar também o Mercado Pago onde houver emissão confirmada. Consolidar os resultados por país, moeda e produto, eliminar duplicidades e manter os registros sem tarifa confirmada fora da seleção automática.

## Decisões posteriores

- **22/12/2026 · Compra em outras moedas no Nubank.** Estimar pela tabela do Banco Central a primeira conversão até o dólar, identificar como estimativa e explicar na ajuda.
- **22/12/2026 · Feriados.** Os prazos em dias úteis pulam feriados em todos os mercados. Um feriado sempre adia o fim do prazo.
- **22/12/2026 · Publicação.** O primeiro catálogo só é publicado na etapa 05.25, depois da validação final.
