# Dakar — launcher para a multimídia do carro

Tela inicial minimalista para a central Android NWD K4811 (1280×720).

**Etapa atual: 2, dados reais.** A música (Spotify), o clima, a previsão e a velocidade
agora são de verdade. O mapa ainda é um desenho de exemplo; o de verdade entra na etapa 3.

A etapa 0 (teste de viabilidade) confirmou: a central aceita este launcher, o botão
Início abre o Dakar e ele abre sozinho ao ligar o carro. Detalhes em
[docs/central.md](docs/central.md). A etapa 1 fez a tela e o modo de edição, aprovados
no carro.

## Etapa 2: como testar no carro

### Instalar

Copie **`dakar-etapa2.apk`** para a raiz do pendrive e abra pelo gerenciador de arquivos
da central. Ele instala **por cima** (mesmo app, mesma chave), mantém o layout e continua
como tela inicial. Se o Windows salvar como `.apk.zip`, apague o `.zip` do nome.

### Na primeira vez

1. O Android mostra **"Escolha o que permitir ao Dakar acessar"**, com a Localização já
   ligada. Toque em **Continuar**. (É o jeito do Android 10 com apps deste tipo; aparece
   uma vez.)
2. Aparece a tela **Permissões** do Dakar. Toque em **Liberar acesso**, ative o **Dakar**
   na lista, confirme em **Permitir** e volte. A tela passa a dizer "liberado".
3. Toque em **Concluir**. Ela fica em **Ajustes > Permissões** para quando precisar.

Sem essas permissões o app funciona; só a música, a velocidade e o clima ficam vazios.

### O que olhar

- **Spotify:** com uma música tocando, aparecem a capa, o nome e o artista de verdade.
  Anterior, tocar/pausar e próxima controlam o Spotify. Sem nada tocando, aparece
  **Abrir Spotify**. Se outro app estiver tocando e o Spotify estiver fechado, o widget
  mostra esse app.
- **Clima:** a temperatura ao lado da data. Precisa de internet na central (chip ou
  roteador do celular) e de o GPS ter achado a posição uma vez. Atualiza a cada 30 minutos.
  Sem internet, continua mostrando o último valor com a hora dele ("27° às 18:30").
- **Previsão** (widget que se acrescenta no modo de edição): os próximos 4 dias e a hora
  da atualização.
- **Velocidade** (também se acrescenta): a velocidade pelo GPS. Mostra "–" sem sinal.
- **Trava da edição:** com o carro acima de 5 km/h, segurar um widget ou tocar no lápis
  mostra "Edição bloqueada com o carro em movimento". Parado, edita normalmente.

### Me conte

- A música, a capa e os botões funcionaram com o Spotify?
- O clima apareceu? (Diga se a central estava com internet.)
- A velocidade bateu com o painel do carro?
- A trava da edição funcionou andando?

### Voltar ao launcher original

**Ajustes > Voltar ao launcher original**, ou **Configurações do carro > Padrão > Tema
padrão**, ou desinstalar o Dakar. Nada disso mexe no firmware nem no MCU.

## Privacidade

- A única coisa que sai da central é a consulta do clima ao Open-Meteo
  (`api.open-meteo.com`), com a posição arredondada para 2 casas decimais (cerca de 1 km).
  Sem chave, sem conta, sem identificação. Na etapa 3 entram os pedidos de blocos do mapa.
- O acesso às notificações serve só para o Android entregar a música tocando. O Dakar não
  lê nem guarda o conteúdo das notificações. Não usa a API web do Spotify.
- A velocidade e a posição ficam na central.

## Ainda não está nesta etapa

- Mapa de verdade e navegação (etapa 3). A central não usa a chave pública de teste do
  Android, então o plano é o mapa próprio (MapLibre + OpenFreeMap).
- Widgets de outros apps (AppWidgetHost): a central suporta; entra junto com a
  personalização (etapa 4).
- Escolha dos atalhos da dock e tema automático pelo nascer e pôr do sol (etapa 4).
- Volume: a central tem botões próprios, então não há controle de volume na tela.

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
- Fonte Inter incluída no app (licença SIL OFL, em `licencas/`).
- Compilar: `./gradlew assembleRelease`; testes: `./gradlew testDebugUnitTest`. Precisa do
  Android SDK (plataforma 36) em `local.properties` (`sdk.dir=...`).
- Assinatura: `keystore.properties` na raiz aponta para a chave. Sem ele, o build usa a
  chave de debug. **A chave e a senha nunca vão para o Git** (o repositório é público).
  Atualizações só instalam por cima se forem assinadas com a mesma chave.
- As dependências do Maven Central vêm do espelho oficial do Google
  (`maven-central.storage-download.googleapis.com`).
