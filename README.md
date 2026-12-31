# Dakar — launcher para a multimídia do carro

Tela inicial minimalista para a central Android NWD K4811 (1280×720).

**Etapa atual: 1, visual e modo de edição.** A tela completa já existe, com dados de
exemplo: a música, o clima, a velocidade e o mapa ainda são de mentira. Os dados reais
entram na etapa 2 (música, clima, velocidade) e na etapa 3 (mapa).

A etapa 0 (teste de viabilidade) confirmou: a central aceita este launcher, o botão
Início abre o Dakar e ele abre sozinho ao ligar o carro. Detalhes em
[docs/central.md](docs/central.md).

## Etapa 1: como testar no carro

### Instalar

Copie **`dakar-etapa1.apk`** para a raiz do pendrive e abra pelo gerenciador de arquivos
da central, como na etapa 0. Ele instala **por cima** do teste (mesmo app, mesma chave)
e continua como tela inicial. Se o Windows salvar como `.apk.zip`, apague o `.zip` do nome.

### O que olhar

**Tela inicial**

- Hora e clima no alto à esquerda (centralizados), Spotify um pouco abaixo, mapa à direita de borda a borda,
  dissolvendo no fundo do lado dos widgets e embaixo, atrás da dock.
- Os botões do Spotify trocam a música de exemplo e pausam. Não há barra de volume: a
  central já tem botões de volume próprios.
- **Maps** e **Waze** no mapa escolhem o navegador e abrem o app.
- Dock: navegação (abre o navegador escolhido), Spotify, telefone, todos os aplicativos,
  editar e ajustes.

**Modo de edição** (segure meio segundo em qualquer widget, ou toque no lápis da dock)

- Arraste um widget para mudar de lugar. A prévia mostra onde ele vai cair
  (vermelha se não couber).
- Arraste o botão do canto de baixo à direita para mudar o tamanho.
- O botão vermelho do canto remove o widget.
- A barra de baixo acrescenta os widgets que não estão na tela (Velocidade, Casa e
  trabalho, Previsão, Hora e clima, Spotify, Mapa), desfaz, restaura o layout de fábrica
  e conclui.
- Se um widget invadir outro, o vizinho encolhe ou muda de lugar, nunca abaixo do
  tamanho mínimo. Se não couber, volta como estava e avisa.
- O conteúdo se adapta: o Spotify pequeno fica mais compacto; a hora estreita esconde o dia.
- **Desligue e ligue o carro:** o layout tem de continuar igual.

**Ajustes** (engrenagem na dock)

- Tema escuro ou claro e tom do fundo (neutro, azul, grafite). O tema automático pelo
  nascer e pôr do sol entra na etapa 4.
- **Voltar ao launcher original**, **Informações da central** (a tela da etapa 0) e
  **Configurações do Android**.

Botão **Voltar** fecha os painéis e o modo de edição. Botão **Início** volta para a tela limpa.

### Me conte

- O tamanho das letras e dos botões está bom para usar dirigindo (com o carro parado)?
- O visual está como você imaginou? Algo sobrando ou faltando?
- A edição funcionou? Alguma coisa travou ou ficou lenta?
- O layout continuou depois de desligar o carro?

Uma foto da tela e, se puder, de algum layout que você montou ajuda muito.

### Voltar ao launcher original

**Ajustes > Voltar ao launcher original**, ou **Configurações do carro > Padrão > Tema
padrão**, ou desinstalar o Dakar. Nada disso mexe no firmware nem no MCU.

O app não usa a internet nesta etapa (não tem nem a permissão).

## Ainda não está nesta etapa

- Dados reais: Spotify, clima, velocidade (etapa 2). Enquanto não há
  velocidade do GPS, a trava de edição acima de 5 km/h fica livre.
- Mapa de verdade (etapa 3). A central não usa a chave pública de teste do Android, então
  o plano é o mapa próprio (MapLibre + OpenFreeMap).
- Widgets de outros apps (AppWidgetHost): a central suporta; entra quando o resto estiver
  firme, junto com a personalização (etapa 4).
- Escolha dos atalhos da dock e tema automático (etapa 4).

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
  (dados de exemplo; a etapa 2 troca por fontes reais), `ui/` (cores, fonte e ícones de
  linha), `sistema/` (canal NWD, launchers, preferências), `diagnostico/` (tela da etapa 0).
- Fonte Inter incluída no app (licença SIL OFL, em `licencas/`).
- Compilar: `./gradlew assembleRelease`; testes: `./gradlew testDebugUnitTest`. Precisa do
  Android SDK (plataforma 36) em `local.properties` (`sdk.dir=...`).
- Assinatura: `keystore.properties` na raiz aponta para a chave. Sem ele, o build usa a
  chave de debug. **A chave e a senha nunca vão para o Git** (o repositório é público).
  Atualizações só instalam por cima se forem assinadas com a mesma chave.
- As dependências do Maven Central vêm do espelho oficial do Google
  (`maven-central.storage-download.googleapis.com`).
