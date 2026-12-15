# Continuidade do projeto

Antes de trabalhar, leia README.md, ROADMAP.md, PROGRESS.md, CHANGELOG.md e docs/USB_PROTOCOL.md. Preserve alterações existentes e atualize estes registros quando o comportamento ou o estado mudar. O objetivo inicial é validar a interface USB antes de expandir a interface ou as funcionalidades.

Use apenas comandos e valores confirmados no projeto original. Nunca implemente firmware, reset de fábrica ou gravações fora do escopo verificado. Não exija root. Não force liberação de interfaces HID fora da exceção autorizada para a interface 2 do V60 descrita abaixo. Não declare validação física sem observação no hardware. Preserve GPL-3.0 e os créditos. Rode os testes e a compilação quando disponíveis. Mantenha as traduções pt-BR e inglês e explique as limitações nos registros.

Na fase 2, use Lighting.kt para os modos, Board.kt para o mapa ABNT2 e Profiles.kt para o formato JSON. Exercite o modo demonstração sem permissão USB e preserve o bloqueio no controlador. Não registre dados de teclas digitadas. Antes de release, confira o certificado, versionCode, versionName, nome do artefato e tag.

Na fase 3, mantenha separados o inventário USB, os dispositivos de entrada e o destino de iluminação. KeyTester.kt trata apenas posições pressionadas durante o teste em foco. Nunca persista nem exporte eventos. Antes de publicar, valide os testes em PeripheralsTest e confira as assinaturas local e do Actions separadamente.

Na 0.3.1, preserve os créditos GPL na documentação e use BuildConfig.VERSION_NAME no rodapé. O teste na tela inicial requer ativação explícita. Mantenha os scan codes de KeyTester.kt separados dos índices RGB de Board.kt.

Mantenha o gesto de Picker em Visuals.kt independente da cor atual. Evite reiniciar pointerInput a cada movimento. Preserve a separação entre prévia, rascunho e envio USB.

Desde 0.3.3, Motion.kt concentra os efeitos visuais. Não leia a cor transitória da roda no corpo de Dashboard nem o tempo da animação no corpo de Board. Observe esses valores ao desenhar. Preserve sensorLandscape no manifesto, a escala e a redução de movimento.

Em 0.3.4, use testDebugUnitTest, testOptimizedUnitTest e assembleOptimized para distribuir a prévia. Verifique o certificado local. Preserve a camada estática das legendas e os alvos de acessibilidade. Não estime FPS com base em tamanho de pacote ou testes JVM.

Na 0.3.5, mantenha a autorização visível antes dos descritores USB. A permissão só deve disparar leituras. Preserve controle explícito de gravação, validação do eco, leitura do modo e claimInterface(false). Teste V60LinkTest.

Na versão 0.3.6, HidPolicy.kt escolhe um único transporte de saída pelos descritores. HidSession.kt trata as conclusões assíncronas. Manter claimInterface(false), sem alternativas após erro de escrita. Compare os vetores com o Python original conforme docs/USB_PROTOCOL.md. Não confunda o eco ou a leitura dos ajustes com confirmação física.

Desde 0.3.7, mantenha a primeira entrada no construtor de UsbJournal e evite acessar campos declarados abaixo do init de UsbController. Rode UsbJournalTest nas duas variantes e confira startup-android-17 no push. Diferencie o teste da JVM, a abertura no emulador e o teste físico.

Na 0.3.8 o usuário autorizou uma exceção opcional a claimInterface(false) somente para a interface 2 do V60. Preserve InterfaceAccessTest, a recusa prévia da tentativa normal, os filtros de elegibilidade, o consentimento explícito e a primeira sessão exclusiva só de leitura. Nunca force 0 ou 1. Descarte a autorização após desconexão, erro, demonstração ou encerramento. Use finally para liberar e fechar. Nunca repita uma escrita por erro.

Em 0.3.9, consulte docs/PICHAU_V60.md. Nunca versione componentes da Pichau. Teste a recusa normal e a exclusiva separadamente. A janela pode abrir ao receber uma recusa normal, mas o teste exige toque de confirmação. Preserve o bloqueio de escrita até concluir a leitura de firmware e modo para o mesmo Attachment.

Na 0.3.10, HexColor.kt interpreta RRGGBB e AARRGGBB. Mantenha o valor final em 24 bits. HexEditor.kt só altera a prévia ao confirmar. Teste HexColorTest e preserve o desenho incremental da roda em Visuals.kt.

Na 0.3.11, preserve os números dos efeitos. Effects.kt contém os textos. Giro de uma cor é só prévia, com bloqueios na tela, em UsbController e em LightingSession. Não anime via gravações na memória. MouseCapture usa apenas eventos relativos do mouse selecionado durante o teste. Nunca registre movimentos, confunda meta com DPI medido ou use o transporte do V60 em receptores. Rode MouseEffectsTest.

Na 0.4.0, mantenha MouseCapture no caminho de foco da janela, restrito ao teste ativo e ao ID escolhido. Separe pixels, contagens relativas, eventos por segundo e DPI do sensor. MouseStats não persiste amostras. Não use o VID/PID de um dongle para inferir o modelo. Devices.kt declara capacidades. Somente o controlador V60 pode emitir os relatórios verificados. Nenhum novo driver deve enviar comandos sem protocolo comprovado. Preserve a validação do backup, a confirmação de restauração e os testes MouseLabTest e ExpansionTest. A confirmação física do usuário refere-se à versão anterior.

Na 0.4.1, preserve os IDs de navegação existentes. Mouse é a página 5, apresentada antes de Perfis. A seleção de mouse deve priorizar a entrada Android e descartar o V60. A aba informativa não captura eventos. Em KeyShapes.kt mantenha as máscaras alinhadas às fileiras de Board.kt e preserve a separação entre selecionar, pintar localmente e confirmar gravação. Rode MouseShapesTest e assembleOptimized. Evite retorno não local dentro do bloco key de Dashboard, incompatível com o R8 usado nesta versão.

Na 0.4.2, SpinFrame.kt gera uma tabela estática somente por escolha explícita. Não grave a animação em flash e não habilite cor única no comando do modo 3. Não promova metas ou medições de DpiGuide.kt a estados do sensor. Rode SpinAndDpiTest e MouseEffectsTest.

Na 0.4.3, use PeripheralBattery.kt somente para a entrada selecionada no Android 12+. Não confunda carga ausente com 0% e suspenda leituras em segundo plano. Rode BatteryTest.

Na 0.4.4, mantenha PeripheralBattery exclusivamente em MouseMenu.kt.

## 0.5.0

Studio.kt organiza as seis seções. MainActivity.kt mantém as ferramentas e o estado. Esta versão substitui o fluxo manual de 0.3.9. Apenas um toque em Conectar pode iniciar o fallback opcional de leitura da interface 2. Respeite exclusiveOnConnect e não inclua essa preferência no backup. Nunca inicie esse teste por simples enumeração. Aplicar é a ação explícita de escrita e não abre diálogo adicional. Preserve os diálogos dos testes avançados. Rode StudioTest e a suíte de regressão.

Na 0.5.1, preserve a sincronização das barras do sistema com Appearance.lightBars e revise o artefato OpenAurum-Android-17-UI ao alterar o layout.

## 0.6.0

AppAudio.kt gerencia SoundPool e o ciclo de vida. SoundDesign.kt gera PCM local sem dependências. Mantenha a geração fora da UI e respeite o modo silencioso até nos testes. A confirmação de escrita usa o recibo do controlador. Favoritas usam IDs de Scenes.kt independentes de idioma. Preserve Ocean e Oceano distintos. Backup v2 lê v1. Rode AudioScenesTest, ExpansionTest e regressões de HID. Não introduza gravações periódicas para animar o modo 16.

## 0.6.1

Mantenha o áudio em USAGE_MEDIA e STREAM_MUSIC, o silencioso por padrão e o bloqueio em Não perturbe. As escolhas locais de compatibilidade e reprodução no silencioso ficam fora do backup. Não considere um stream aceito como prova de som audível. Appearance 5 identifica Vermelho Pichau. Rode AudioFixTest e confira os testes de reprodução no Android 17.

## 0.6.2

DirectAudio.kt usa AudioTrack PCM sem abrir microfone. Não infira audição pela resposta do player. O sinal do monitor de saída do emulador só evidencia a execução virtual. Mantenha StartupCue, o opt-in do silencioso, a proteção de Não perturbe e os testes de OutputTest. A variante opcional soundCheck usa pacote próprio, USB manual e áudio direto inicial. Verifique o manifesto de ambas as variantes.

## 0.7.0

Preserve o teste em foco, sem armazenamento de entradas. A escolha de layout em Layouts.kt nunca autoriza RGB. Teste ViewerTest, UpdatesTest e a captura 3D no emulador. Mantenha o formato de nome de asset da release estável, digest obrigatório, assinatura instalada, versionCode crescente e confirmação pelo instalador. A variante paralela não atualiza o app principal.

## MobiCore

Preserve permanentemente os créditos a Hotline404x como criador, idealizador e desenvolvedor, os links oficiais https://www.tiktok.com/@hotline404x e https://github.com/Hotline404x e a assinatura Created by Hotline404x na abertura. Preserve o crédito a its-danilo e as licenças de terceiros. O applicationId legado é necessário para atualização. O catálogo não autoriza comandos HID. Siga docs/COMPATIBILITY.md para requisitos de drivers.

A partir da 0.8.2, publique um único `MobiCore-vX.Y.Z.apk` por release estável. Preserve o applicationId e a assinatura de produção entre releases. Mantenha compilações assinadas para teste fora dos assets públicos. Nunca versione a chave de assinatura.
