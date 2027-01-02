# Dakar — launcher para a multimídia do carro

Tela inicial minimalista para a central Android NWD K4811 (1280×720).

**Etapa atual: 3, o mapa.** O mapa agora é de verdade: mostra as ruas em volta, segue o
carro e gira para a frente ficar para cima. Tocar num ponto oferece ir até lá com o Waze
ou o Maps, na janela da direita (tela dividida com o painel do Dakar).
A música, o clima, a previsão e a velocidade vieram na etapa 2.

A etapa 0 (teste de viabilidade) confirmou: a central aceita este launcher, o botão
Início abre o Dakar e ele abre sozinho ao ligar o carro. Detalhes em
[docs/central.md](docs/central.md). A etapa 1 fez a tela e o modo de edição; a etapa 2,
a música (testada no carro).

## Etapa 3: como testar no carro

### Instalar

Copie **`dakar-etapa3-v18.apk`** para a raiz do pendrive e abra pelo gerenciador de arquivos
da central. Ele instala **por cima** (mesmo app, mesma chave), mantém o layout, as
permissões e continua como tela inicial. Se o Windows salvar como `.apk.zip`, apague o
`.zip` do nome. O arquivo é maior que o anterior (cerca de 15 MB) por causa do mapa.

### O que olhar

- **Mapa:** com internet na central, aparecem as ruas em volta, nas cores do Dakar, se
  dissolvendo no fundo. A seta é o carro. Andando, o mapa acompanha e gira para a frente
  ficar para cima; parado, mantém a última direção.
- **Sem internet:** aparece "Mapa sem internet" e o fundo liso; ele tenta de novo a cada
  30 segundos. As ruas que já apareceram uma vez ficam guardadas (até 200 MB) e aparecem
  mesmo sem internet.
- **Arrastar o mapa:** ele para de seguir o carro e aparece o botão de **centralizar**
  (um alvo). Ele volta a seguir sozinho depois de 20 segundos.
- **Tocar num ponto:** aparece um anel no lugar e o botão **Ir com Waze** (ou Maps, o que
  estiver escolhido em cima, à direita). Ele abre a navegação até ali. O **X** descarta.
- **Maps / Waze** (em cima, à direita): escolhem o navegador usado por Ir, Casa e
  Trabalho. Para abrir o app em si, use o ícone de mapa da dock.
- **Waze / Maps** (em cima, à direita do mapa), Ir com…, Casa e Trabalho e o ícone de mapa da
  dock abrem o navegador **na janela da direita**: a tela se divide, com o painel do Dakar
  (hora, clima, música e três botões) à esquerda. No painel, a **casinha** volta para a tela
  inicial completa; um app aberto pelo painel aparece do lado direito.
- **Ao ligar a central** (em **Ajustes**): com **Dakar + navegador**, a divisão é montada
  sozinha a cada partida e a cada toque no Início. Com **Só o Dakar**, aparece a tela inicial.
- Se a central não aceitar dividir, aparece "A central não abriu a tela dividida" e o
  navegador abre em tela cheia. Se o app não ficar do lado direito (aconteceu com o Maps), o
  Dakar desfaz a divisão e abre o app em tela cheia, sem insistir.
- **Sem internet com "EPERM"** ("o Android não liberou a internet do Dakar"): é um defeito
  do Android 10. As primeiras versões do Dakar não usavam internet; quando uma atualização
  passa a usar, o Android só libera depois de **reiniciar de verdade** a central (desligar o
  carro costuma só deixar em espera). Reproduzido e confirmado no emulador: depois de
  reiniciar, o mapa e o clima funcionam. Se não houver como reiniciar, desinstalar e instalar
  o Dakar de novo também resolve (aí é preciso refazer as permissões e escolher o Dakar como
  tela inicial). Atualizações futuras não causam isso de novo.
- **Última música:** ao ligar a central, antes de o Spotify abrir, o widget mostra a última
  música que tocou (nome, artista e capa, guardados só na central). O play manda o mesmo
  comando de um botão Bluetooth, e o Android entrega ao Spotify, que retoma de onde parou.
  Os botões anterior, tocar e próxima ficam juntos e centralizados.
- **Painel da tela dividida:** casinha (tela inicial), todos os aplicativos, lápis (volta à
  tela inicial já no modo de edição) e ajustes (volta à tela inicial já nos Ajustes). Os ícones
  do sistema em cima do painel pedem cor escura.
- **Trip A, B e C:** o botão Trip (no lugar do telefone, na barra de baixo) abre e fecha um
  painel por cima da coluna da esquerda; o mapa continua à vista. Os três começam zerados e só
  conta o que for tocado (um toque começa ou pausa). Segurar 3 segundos zera, com uma barra que
  enche. Cada um mostra km (0 a 99.999,9; depois volta a zero), tempo andando, média e máxima.
  A distância vem do GPS, ignorando o tremido de quando o carro está parado. Enquanto algum trip
  conta, o Android mostra um aviso fixo na barra de notificações ("Dakar: contando"), e ele
  continua contando mesmo com o Waze em tela cheia. Os totais ficam guardados só na central.
- **Consumo no trip C:** embaixo do trip C, a caixinha do combustível abre um teclado grande
  para digitar os litros abastecidos e mostra a média (km/L = km do trip C ÷ litros). Zerar o
  trip C também limpa os litros. Rotina: no posto, digite os litros, veja a média e zere o C.
  O botão de lista ao lado abre o **histórico de consumo**: média geral e os abastecimentos
  (data, km, litros e km/L). Corrigir os litros antes de zerar atualiza o mesmo abastecimento.
- **Manutenção:** aba "Manutenção" no painel do Trip, com três itens separados: óleo e filtro
  de óleo, filtro de ar e filtro de combustível. Cada um mostra quanto falta, uma barra e o
  intervalo. Toque no item para escolher o intervalo (5.000 a 30.000 km ou outro valor), informar
  quantos km já rodou desde a última troca e, no óleo, um prazo de 6 ou 12 meses. Segure 3 s =
  "troquei" (volta a zero). Faltando 500 km (ou 15 dias), aparece um pontinho no botão Trip;
  vencido, um aviso rápido ao ligar a central (uma vez por dia). Os km vêm do GPS, contando
  sempre que o carro anda (aviso "Dakar: contando km" recolhido nas notificações). O botão
  "Lembretes ligados" desliga tudo.
- **Enviar por e-mail:** o botão de envelope no topo do painel do Trip abre o Gmail da central
  já preenchido: texto com trips, consumo (média geral e abastecimentos) e manutenção, mais uma
  planilha (CSV) com os abastecimentos, que abre no Excel ou no Google Planilhas. Quem envia é
  você, tocando em Enviar. O destinatário vem de `dakar.email` no `local.properties`, que fica
  fora do Git (o repositório é público); sem ele, o campo "Para" fica em branco.
- **Ícone do Spotify:** o botão de música mostra o símbolo do Spotify em traço branco, no mesmo
  estilo dos outros botões.
- **Widget Trip:** no modo de edição, "+ Trip". Toque na letra para escolher o trip mostrado (A,
  B ou C; cada widget lembra o seu); toque nos km para começar ou pausar. Zerar continua no
  painel do Trip (segurar 3 s).
- **Velocidade sem tremido:** abaixo de 4 km/h mostra 0 (o GPS parado oscila entre 0 e 2).
- **Zoom pela velocidade:** até 30 km/h o mapa fica mais perto (zoom 17) para ver as ruas;
  acima de 35 km/h volta ao zoom de antes (16). Parado, o mapa só se mexe se o ponto fugir
  mais de 20 m. Nomes de rua 20% menores.
- **Música ao ligar:** percebe também quando a central só dormiu (o relógio "pula") ou fechou o
  Dakar. Tenta, nesta ordem: play direto no Spotify aberto, tecla de play, play entregue ao
  Spotify e, por último, abre o Spotify, dá o play e volta à tela inicial. Os passos aparecem no
  Diagnóstico ("Ao ligar a central: últimos passos").
- **Seta do carro suave:** seguindo o carro, a seta fica parada e o mapa desliza por baixo em
  velocidade constante (cada trecho de 1,1 s emenda no próximo), sem o "pula e volta" de antes.
- **De dia, brilho e volume:** das 6h às 18h, ao ligar a central, o Dakar põe o brilho no
  máximo e o volume em 20 (na escala de 0 a 40 da central; se o Android usar outra escala, faz
  a proporção). À noite não mexe. Botão "De dia: brilho máximo e volume 20" em Ajustes → Ao ligar
  a central. O antes e depois aparece no Diagnóstico.
- **Mapa parado, processador livre:** a câmera só se mexe quando o carro anda ou vira; parado,
  o mapa não redesenha.
- **Cores:** em Ajustes, "Tema e cor de fundo" tem 7 tons (Neutro, Azul, Grafite, Índigo,
  Petróleo, Verde e Vinho), mostrados como amostras do degradê.
- **Apps à esquerda na tela dividida:** abrem dentro da janela do painel, mesmo os que já
  estavam abertos. Alguns apps têm sempre uma janela só (o Spotify é um deles); se um desses já
  estava aberto, o Android 10 o abre do lado direito e não deixa mudar de lado. Aí aparece o
  botão **Voltar ao mapa** no painel (o Início também traz o mapa de volta). A casinha desfaz a
  divisão por completo.
- **Painel da tela dividida:** os mesmos widgets da coluna da esquerda da tela inicial e todos
  os botões (casinha, música, trip, aplicativos, lápis e ajustes); o Trip abre ali também.
- **Widgets menores:** dá para diminuir até uma linha (e a velocidade até um quadradinho); o
  conteúdo se arruma (hora numa linha, música numa linha com o play, previsão compacta).
- **Música ao ligar:** em Ajustes > Ao ligar a central, o botão **Música** (ligado de início)
  toca a última música sozinho quando a central liga ou acorda (tela apagada por mais de 1
  minuto): espera 8 segundos e manda o "play", como um botão Bluetooth. Se já estiver tocando
  algo (o rádio, por exemplo), não faz nada.
- **Coluna da esquerda centralizada** (opção A, escolhida no carro): relógio, música, controles
  e previsão no mesmo eixo central.
- **Dock da tela inicial:** sem o ícone de navegação (os botões Maps e Waze do mapa fazem isso).
- **Tela dividida:** apps abertos pelo painel (todos os aplicativos, telefone, Spotify) abrem
  **do lado esquerdo**, e o mapa da direita fica onde está. O botão Início do carro traz o
  painel de volta à esquerda. Tocar na capa ou no nome da música abre o Spotify.
- **Visual:** fundo em degradê de azul-escuro com preto azulado (não chapado), brilho atrás
  do mapa e do relógio e uma faixa diagonal suave, nos tons Neutro e Azul (Azul é o padrão); o mapa não tem fundo próprio e se dissolve nele.
- **Mapa ou clima sem carregar:** o próprio widget mostra o **motivo**. Em **Ajustes >
  Informações da central > Testar a internet** há um teste completo (conexão, data e hora,
  e cada site). Tire uma foto e me mande.
- **Da etapa 2, ainda a confirmar:** a temperatura e a previsão (precisam de internet e de
  o GPS ter achado a posição uma vez), a velocidade (mostra "–" sem sinal) e a trava da
  edição acima de 5 km/h.

### Me conte

- O mapa apareceu? Acompanhou o carro e girou na direção certa?
- Os nomes das ruas dão para ler de relance? (Posso aumentar ou diminuir.)
- Ir com Waze / Maps abriu a rota até o ponto tocado?
- Com **Dakar + navegador** ligado: ao ligar o carro, o Waze abriu sozinho à direita e o painel à
  esquerda? A barra do meio deixa mudar o tamanho? O Início traz tudo de volta?
- O clima e a velocidade apareceram andando? A velocidade bateu com o painel?

### Voltar ao launcher original

**Ajustes > Voltar ao launcher original**, ou **Configurações do carro > Padrão > Tema
padrão**, ou desinstalar o Dakar. Nada disso mexe no firmware nem no MCU.

## Privacidade

O que sai da central:

- **Clima:** a consulta ao Open-Meteo (`api.open-meteo.com`), com a posição arredondada
  para 2 casas decimais (cerca de 1 km).
- **Mapa:** os pedidos de blocos ao OpenFreeMap (`tiles.openfreemap.org`). São os pedaços
  de mapa da área na tela; por eles dá para saber a região que aparece no mapa, como em
  qualquer app de mapa. Sem chave, sem conta, sem identificação.

Os trips guardam só os totais (km, tempo, máxima), nunca a posição.

A última música tocada (nome, artista e capa) fica guardada só na central, para aparecer ao
ligar o carro.

O **Testar a internet** (só quando tocado) também consulta `connectivitycheck.gstatic.com`
para saber se a internet em geral funciona, e pergunta o clima de um ponto fixo de exemplo.

Nada mais. A posição exata fica só na memória, para desenhar a seta; não é salva nem
enviada. O acesso às notificações serve só para o Android entregar a música tocando: o
Dakar não lê nem guarda o conteúdo das notificações (por isso o mapa não mostra a
próxima curva do Waze). Não usa a API web do Spotify.

## Por que o Waze e o Maps não aparecem dentro do card

Mostrar a tela de outro app dentro do Dakar exige permissões de sistema que só apps
assinados com a chave da fabricante recebem, e a central não usa a chave pública de teste
do Android. Por isso foi usado o plano B: mapa próprio (MapLibre + OpenFreeMap), e o Waze
ou o Maps abrem em tela cheia ou ocupando a metade direita da tela, com o painel do Dakar ao
lado (usa a tela dividida do próprio Android). Nada da proteção do
sistema foi alterado.

## Ainda não está nesta etapa

- Widgets de outros apps (AppWidgetHost): a central suporta; entra junto com a
  personalização (etapa 4).
- Escolha dos atalhos da dock e tema automático pelo nascer e pôr do sol (etapa 4).
- Volume: a central tem botões próprios, então não há controle de volume na tela.

## Etapa 2 (dados reais)

Música pela sessão de mídia do Android (capa, nome, artista e controles do Spotify),
clima e previsão pelo Open-Meteo, velocidade pelo GPS e trava da edição acima de 5 km/h.
Permissões: **Ajustes > Permissões** (acesso às notificações, só para a música).

## Etapa 1 (tela e edição)

- **Modo de edição:** segure meio segundo em um widget ou toque no lápis da dock. Arraste
  para mover, arraste o canto de baixo à direita para mudar o tamanho, o botão vermelho
  remove. A barra de baixo acrescenta widgets, desfaz, restaura o layout e conclui. Se um
  widget invadir outro, o vizinho encolhe ou muda de lugar, nunca abaixo do mínimo; se
  não couber, volta e avisa. O layout fica salvo na hora.
- **Ajustes:** tema escuro ou claro, tom do fundo (neutro, azul, grafite), voltar ao
  launcher original, informações da central, permissões, configurações do Android.
- Botão **Voltar** fecha painéis e o modo de edição; **Início** volta à tela limpa.

## Como a central escolhe a tela inicial

O sistema NWD guarda o launcher que abre ao ligar na propriedade
`persist.nwd.launcher.default`. Um app comum não grava propriedades `persist.*`; a
central oferece um canal: gravar `nome=valor` em `Settings.System` `nwd_system_prop` e
enviar o broadcast `com.nwd.action.ACTION_SET_SYSTEM_PROP` (extras `extra_prop_name` e
`extra_prop_value`). Gravar essa configuração exige `WRITE_SETTINGS`, que só vem na
instalação com `targetSdk` abaixo de 23. Por isso o app usa `targetSdk 22`.

Esse canal foi documentado pelo projeto aberto
[garagemdomadeira/gdm-launcher-k4811](https://github.com/garagemdomadeira/gdm-launcher-k4811)
(GPL-3.0). Não copiei código dele: só usei os nomes do canal (propriedade, ação e
extras), que são a interface do sistema da central. Se em alguma etapa for útil copiar
código de lá, aviso antes, porque aí o app inteiro teria de ser distribuído sob GPL-3.0.

Com ADB, dá para conferir e trocar à mão:

```bash
adb shell getprop persist.nwd.launcher.default
```

```bash
adb shell setprop persist.nwd.launcher.default br.dakar.launcher
```

## Para desenvolvedores

- Kotlin + Jetpack Compose. `minSdk 29` (a central é Android 10) e `targetSdk 22`, de
  propósito: só assim `WRITE_SETTINGS` vem na instalação, e é o que troca o launcher
  padrão da central (ver acima).
- Estrutura: `home/` (tela, edição, dock, painéis), `widgets/` (cada widget e o registro
  em `Widgets.todos`; para criar um widget novo, escreva o conteúdo e acrescente uma
  linha), `grade/` (grade 12 × 6 e o encaixe, com testes em `app/src/test`), `dados/`
  (sessão de mídia, clima Open-Meteo e GPS), `ui/` (cores, fonte e ícones de
  linha), `sistema/` (canal NWD, launchers, preferências), `diagnostico/` (tela da etapa 0).
- Mapa: MapLibre Native 13.9 (licença BSD-2) em `widgets/Mapa.kt`. O endereço do estilo
  fica em `FonteMapa.ESTILO` (OpenFreeMap "liberty"); trocar de serviço é mudar essa linha.
  O estilo baixado é repintado com as cores do tema e perde prédios, parques e ícones.
  Dados do mapa: © OpenStreetMap, OpenMapTiles (crédito mostrado no canto do mapa).
- O APK leva só o código nativo arm64 (o da central). Para testar no emulador x86_64:
  `./gradlew assembleRelease -Pemulador`. No emulador sem DNS próprio, o mapa funciona com
  `adb shell settings put global http_proxy 10.0.2.2:<porta>`.
- Fonte Inter incluída no app (licença SIL OFL, em `licencas/`).
- Compilar: `./gradlew assembleRelease`; testes: `./gradlew testDebugUnitTest`. Precisa do
  Android SDK (plataforma 36) em `local.properties` (`sdk.dir=...`).
- Assinatura: `keystore.properties` na raiz aponta para a chave. Sem ele, o build usa a
  chave de debug. **A chave e a senha nunca vão para o Git** (o repositório é público).
  Atualizações só instalam por cima se forem assinadas com a mesma chave.
- As dependências do Maven Central vêm do espelho oficial do Google
  (`maven-central.storage-download.googleapis.com`).
