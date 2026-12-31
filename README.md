# Dakar — launcher para a multimídia do carro

Tela inicial minimalista para a central Android NWD K4811 (1280×720).

**Etapa atual: 0, teste de viabilidade.** Por enquanto o app só mostra as informações
da central e se oferece como tela inicial. Serve para saber se a central aceita um
launcher de terceiros antes de fazer o visual.

## Etapa 0: como testar no carro

### 1. Copiar para o pendrive

Use **`dakar-teste-etapa0.apk`**. Copie para a raiz do pendrive (fora de pastas).

O `dakar-teste-etapa0-alternativo.apk` é igual por dentro. Use **só** se o primeiro
não instalar (mensagem "app não compatível" ou "não instalado").

### 2. Instalar

1. Com o carro ligado, coloque o pendrive na central.
2. Abra o gerenciador de arquivos da central (costuma se chamar "Arquivos",
   "File Manager" ou "Explorer"), entre no pendrive e toque no APK.
3. Se aparecer "instalação de fontes desconhecidas bloqueada", toque em
   **Configurações**, ative **Permitir desta fonte** e volte.
4. Toque em **Instalar** e depois em **Abrir**.
5. Se aparecer um aviso de "app feito para versão antiga do Android", toque em **OK**.
   Isso é esperado no teste.

### 3. Me mandar as informações

A tela mostra a versão real do Android, a resolução, a densidade, a memória e os
launchers instalados. **Tire uma foto da tela inteira**, rolando a coluna da esquerda
até o fim. Se preferir, toque em **Salvar relatório em arquivo**, escolha o pendrive e
me envie o arquivo `relatorio-central.txt`.

### 4. Testar se a central aceita este launcher

Toque em **Usar este como tela inicial**. O app pede à central para trocar o launcher
padrão e confere depois de 1,5 s. A mensagem no topo da coluna da direita diz o resultado.

Se não der certo pelo botão, tente nesta ordem:

1. **Configurações do carro > Padrão > Tema padrão** e escolha "Dakar (teste)" na lista,
   se ele aparecer.
2. O botão **Escolher tela inicial no Android**.

Depois:

- Toque no botão **Início** (casinha) da central: deve abrir esta tela.
- **Desligue o carro, espere um minuto e ligue de novo.** Veja se esta tela abre sozinha.
  Na seção "Aberturas deste app" aparece quanto tempo depois de o sistema iniciar o app
  abriu. Se o número for muito grande (minutos ou horas), a central "dorme" em vez de
  desligar, o que também é útil saber.

Me conte: instalou? Apareceu na lista do Tema padrão? O botão funcionou? Abriu
sozinho ao ligar? Quanto tempo o launcher original aparece antes?

### 5. Voltar ao launcher original (a qualquer momento)

- Botão **Voltar ao launcher original** nesta tela; ou
- **Configurações do carro > Padrão > Tema padrão** e escolha o original; ou
- desinstale o app: **Configurações > Apps > Dakar (teste) > Desinstalar**. Sem ele, a
  central volta ao launcher de fábrica.

O app tem **Todos os aplicativos** para abrir qualquer app enquanto ele é a tela inicial.

Nada disso mexe no firmware nem no MCU.

## O que o teste confere

| Item | Por quê |
| --- | --- |
| Android real (nível de API) | as centrais costumam mostrar uma versão falsa nas configurações |
| Resolução, densidade, tamanho em dp | o layout se adapta a isso nas próximas etapas |
| Memória RAM e por app | quanto o mapa e os widgets podem usar |
| Padrão da central (NWD) e do Android | qual dos dois caminhos escolhe a tela inicial nesta central |
| Launchers instalados | o pacote do launcher original, para voltar a ele e para a etapa 3 |
| Aberturas deste app | se ele abre sozinho ao ligar e quanto demora |
| Widgets, tela dividida, GPS, acesso a notificações | o que as etapas 2 a 4 podem usar |
| Spotify, Waze, Maps | versões instaladas |
| Chave do sistema | se é a chave pública de teste do AOSP (abre caminhos para o mapa ao vivo na etapa 3) |

O app só lê informações. Não envia nada para a internet; não tem nem a permissão de internet.

## Como a central escolhe a tela inicial

O sistema NWD guarda o launcher que abre ao ligar na propriedade
`persist.nwd.launcher.default`. Um app comum não grava propriedades `persist.*`; a
central oferece um canal: gravar `nome=valor` em `Settings.System` `nwd_system_prop` e
enviar o broadcast `com.nwd.action.ACTION_SET_SYSTEM_PROP` (extras `extra_prop_name` e
`extra_prop_value`). Gravar essa configuração exige `WRITE_SETTINGS`, que só vem na
instalação com `targetSdk` abaixo de 23. Por isso a versão principal do teste usa
`targetSdk 22`.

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

- Kotlin, sem bibliotecas (só o Android). `minSdk 17`, para instalar em qualquer central.
  A partir da etapa 1 entra Jetpack Compose e o `minSdk` sobe conforme a versão real.
- Dois sabores: `principal` (`targetSdk 22`) e `alternativo` (`targetSdk 29`, para
  Android 14 ou superior, que recusa `targetSdk` abaixo de 23).
- Compilar: `./gradlew assembleRelease`. Precisa do Android SDK (plataforma 36) em
  `local.properties` (`sdk.dir=...`).
- Assinatura: `keystore.properties` na raiz aponta para a chave. Sem ele, o build usa a
  chave de debug. **A chave e a senha nunca vão para o Git** (o repositório é público).
  Atualizações só instalam por cima se forem assinadas com a mesma chave.
- As dependências do Maven Central vêm do espelho oficial do Google
  (`maven-central.storage-download.googleapis.com`).
