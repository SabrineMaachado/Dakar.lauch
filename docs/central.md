# Dados da central (lidos pelo teste da etapa 0)

Lidos em 31/12/2026 pelo app de teste, na central do carro.

| Item | Valor |
| --- | --- |
| Android real | 10 (API 29). As configurações mostram 11: versão falsa. |
| Chip | Unisoc UIS8581A (`sp9863a`, `uis8581a2h10`), arm64-v8a, armeabi-v7a, armeabi |
| Compilação | `K4811_NWD_S217660.20251128.170005` |
| Tela | 1280 × 720 px, 160 dpi (mdpi, escala 1), 58 Hz |
| Área do app | 1280 × 672 dp (48 dp ficam para a barra do sistema) |
| Fonte do sistema | 1× |
| RAM | 8 GB (6 GB livres); 192 MB por app, até 512 MB com `largeHeap` |
| Armazenamento | 110 GB (100 GB livres) |
| Launcher padrão da NWD (`persist.nwd.launcher.default`) | `com.android.launcher` (rótulo "Visão de volume") |
| Launcher padrão do Android | `com.android.launcher` |
| Telas iniciais instaladas | `altergames.carlauncher` (AGAMA), `br.dakar.launcher`, `com.android.launcher.theme` (UI Style), `com.android.launcher` |
| `WRITE_SETTINGS` com targetSdk 22 | concedida na instalação |
| Widgets de outros apps (`AppWidgetHost`) | sim |
| Tela dividida | sim |
| Janelas livres | não |
| GPS | sim |
| Tela de acesso a notificações | existe |
| Spotify / Waze / Google Maps | 9.2.10.3040 / 5.30.5.0 / 26.50.01 |
| Chave do sistema | própria do fabricante, SHA-256 `71:5E:B4:D7:4F:69:A4:26:A5:CC:8E:57:C6:D8:B5:28:CC:49:67:D0:B3:50:20:05:AA:AF:23:AA:EB:50:75:90` |

## Consequências

- `minSdk` pode ser 29 a partir da etapa 1. Compose roda sem problema.
- A chave do sistema não é a chave pública de teste do AOSP (o nome do dono é o
  padrão do `make_key`, mas a impressão é outra). Um app nosso não consegue a
  permissão de plataforma para embutir o Maps ou o Waze ao vivo: na etapa 3 o
  caminho provável é o plano B (MapLibre), salvo se o launcher original usar
  outro mecanismo acessível.
- Tela dividida existe: vale testar abrir o Maps/Waze ao lado do launcher.
- O layout é desenhado para 1280 × 672 dp úteis.

## Launcher de terceiros: confirmado

- O botão "Usar este como tela inicial" funcionou: o canal da NWD trocou
  `persist.nwd.launcher.default` para `br.dakar.launcher` (mensagem "Pronto" na central).
- O AGAMA Car Launcher funciona como tela inicial nesta central.

- O botão Início abre o Dakar.
- Na partida (carro desligado por 1 minuto e ligado de novo), o Dakar abre sozinho,
  de primeira, sem o launcher original aparecer antes.

## Ainda a confirmar

- Se o Dakar aparece em Configurações do carro > Padrão > Tema padrão (não é necessário).

## Etapa 3: mapa e navegação

- Waze e Maps dentro do card: exigiria `ActivityView`/`VirtualDisplay` com permissões de
  sistema (assinatura da fabricante). A central não usa a chave de teste do AOSP, então
  não dá sem quebrar a proteção. Foi usado o plano B (MapLibre + OpenFreeMap).
- Tela dividida: o Android 10 aceita abrir um app em `WINDOWING_MODE_SPLIT_SCREEN_PRIMARY`
  por `ActivityOptions` (opção interna, chamada por reflexão, sem permissão especial).
  Com a **tela inicial** do outro lado, o Android "minimiza" o app numa faixa estreita.
  Solução (opção "Ao lado"): o painel `LadoActivity` (tela comum, tarefa própria) abre como
  principal à esquerda e o navegador abre em seguida, ficando à direita. No emulador a
  divisão fica meio a meio e a barra não muda de lugar. A confirmar na central.
