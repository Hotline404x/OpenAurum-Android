# Compatibilidade no MobiCore

| Recurso | Estado |
| --- | --- |
| Pichau Aurum V60 (36AE:FE9C) | 1 modelo e 1 marca com RGB físico confirmado pelo usuário. 1 protocolo específico, OpenAurum HID. |
| Luzes que o Android expõe explicitamente como RGB de teclado externo | Driver pela API pública InputDevice LightsManager, Android 12 ou superior. Nenhum modelo novo validado fisicamente. |
| Entrada padrão | Teste de teclado e mouse via Android. USB, OTG, hub, Bluetooth e receptor podem aparecer como entrada. InputDevice sozinho não distingue cabo, Bluetooth e receptor em todos os aparelhos. |
| VIA | 2.074 definições de identificação em 609 grupos do catálogo. Nenhuma escrita de configuração VIA. |
| AULA F75 | Três variantes documentadas como referências. As versões 258A:010C e 3554:FA09 usam transportes diferentes. A variante 1A2C:9407 não tem RGB por tecla confirmado pelo Keylux. |

A sessão genérica de RGB só requisita luzes do tipo KEYBOARD_BACKLIGHT com hasRgbControl. Exclui o identificador do V60, usa a entrada selecionada e termina ao sair da tela, perder o primeiro plano ou desconectar. Atualiza o efeito local em até 20 Hz e agrupa as luzes numa solicitação. A API não fornece mapa físico, modos nativos, confirmação visual ou persistência. Aurora e Oceano estão em Perfis. O teste genérico não altera as cenas armazenadas.

## Fontes e atribuição

- Catálogo do [VIA](https://github.com/the-via/keyboards), GPL-3.0. O script `tools/import_via_catalog.py` extrai grupo, nome e VID/PID do snapshot da branch master (arquivo tar SHA-256 601a1effedc0da6a2dae1385d421aa1926be486ef6f8b93d150cc8db985d849e, referência consultada 9a9b0e35ebf2987eea28e195108d9c30ca495a32). O índice é uma distribuição de dados derivados e conserva a licença do projeto.
- [AOSP InputManagerService](https://github.com/aosp-mirror/platform_frameworks_base/blob/main/services/core/java/com/android/server/input/InputManagerService.java) expõe sessões por dispositivo. O app usa a API do SDK sem incorporar o código do serviço.
- [QMK Raw HID](https://docs.qmk.fm/features/rawhid) envia mensagens definidas pelo firmware. Usage page e VID/PID da definição não garantem suporte a RGB. VIA e Vial precisam de negociação, versão e comandos por implementação.
- [OpenRGB](https://gitlab.com/CalcProgrammer1/OpenRGB) agrupa drivers de várias famílias. [OpenRazer](https://github.com/openrazer/openrazer) usa interfaces e serviços Linux. [rgb_keyboard](https://github.com/dokutan/rgb_keyboard) documenta um conjunto restrito de dispositivos. Cada transporte precisa ser validado no Android por variante.
- [Keylux](https://github.com/SibteProf/keylux), MIT/Apache-2.0, documenta F75 com feature reports no cabo e output reports no receptor. O firmware e a coleção HID precisam de identificação suficiente antes de portar as escritas. Bluetooth não é um transporte RGB do Keylux. Nenhum código foi incorporado.
- [HID LampArray](https://learn.microsoft.com/en-us/windows-hardware/design/component-guidelines/dynamic-lighting-devices) descreve a coleção de iluminação padronizada. A API Android Lights é distinta. LampArray bruto, Vial, Sonix, Holtek e outras famílias OEM seguem pendentes de descriptor, handshake e revisão de escopo de cada modelo.

Criador, idealizador e desenvolvedor do MobiCore: Hotline404x. O protocolo já suportado deriva do OpenAurum de its-danilo, GPL-3.0.

## Dark Avenger K568R e E-YOOSO Z11

- A [Redragon Brasil](https://www.redragon.com.br/darkavenger-rainbow) identifica o K568R como USB, ABNT2 e Rainbow com cor fixa por fileira. A página declara ausência de software. O K568 RGB é outra variante.
- O Z11 consta como referência. As fontes acessíveis não confirmaram o protocolo nem uma tabela Fn válida para todas as revisões. Use o modelo impresso na etiqueta e as legendas de iluminação da unidade. Não há driver HID específico para Z11 ou K568R.
- Nos modelos com recursos locais, segure Fn e use a tecla de iluminação identificada pelo manual ou pela legenda da sua revisão. Procure separadamente brilho, velocidade e atalho de efeito. A combinação exata pode variar e não é simulada pelo aplicativo.
- O [KeyboardBacklightController do AOSP](https://github.com/aosp-mirror/platform_frameworks_base/blob/main/services/core/java/com/android/server/input/KeyboardBacklightController.java) guarda a intensidade monocromática no canal alfa. O MobiCore só usa essa codificação se o Android anunciar uma luz de fundo de teclado com capacidade de brilho. Mantém o controle RGB anterior para luzes que anunciam RGB. Atalhos e luz física ainda precisam de confirmação nos dois aparelhos.
