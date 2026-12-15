# Progresso

## 0.1.0 — MVP

Base analisada: its-danilo/openaurum, commit 5d6a43f9840c139a7e28599c8043260920f754dd, GPL-3.0. O original usa Linux hidraw na interface 2 de 64 bytes. Android usa USB Host diretamente e pede permissão, com acesso apenas à interface 2 sem desconectar o driver. O transporte Android e a disponibilidade dos endpoints são hipóteses ainda sem confirmação no teclado.

Implementado: detecção e permissões OTG, listagem de dispositivos/interfaces/endpoints, leitura de informações, cor estática via leitura prévia dos ajustes, confirmação da resposta, logs compartilháveis, PT-BR/inglês, tema de sistema, testes de protocolo e workflow de APK. As escritas explícitas usam os valores de brilho e velocidade lidos do modo estático, com RGB convertido em HSV.

Teste físico, funcionamento da digitação enquanto a interface de configuração é reivindicada, e Android 17: pendentes. Não há root, Shizuku, firmware, reset nem escrita de tabela por tecla. Claim sem force pode ser recusado pelo Android; uma alternativa sem root só deve ser escolhida após diagnóstico real. Releases exigem segredos e teste de atualização com mesma assinatura. Veja README.

Compilação local em 14/12/2026: JDK 17 e SDK 35, testDebugUnitTest e assembleDebug concluídos com sucesso. O APK gerado é de diagnóstico e não constitui validação física. CI e artefato no GitHub ainda dependem da execução após publicação da branch.

## 0.2.0 — 14/12/2026

Continuação do PR 1, commit afbd15d. O usuário confirmou instalação do APK anterior. A execução 49222366920 do MVP passou no GitHub. A fase 2 inclui as cinco telas, modo demonstração, edição RGB e 17 modos, cenas locais, layout baseado no BOARD original, importação e exportação JSON, diagnóstico TXT/JSON e consulta do serviço Shizuku. A prévia é ilustrativa. O perfil local ativo corresponde aos ajustes do rascunho. A última confirmação se refere ao ACK, sem monitoramento das mudanças pelo Fn.

O build local com SDK 35 e JDK 17 passou em testDebugUnitTest e assembleDebug. Oito testes JVM passaram, incluindo todos os modos com respostas simuladas, uma diferença por tecla e rejeição de campos inválidos. Certificado do APK local idêntico ao da sessão anterior, verificado com apksigner. GitHub Actions gera artefatos de diagnóstico. Releases por tag dependem de chave persistente nos quatro secrets do README.

Pendências reais incluem acesso HID no celular, preservação da digitação, Android 17, revisão de telas em dispositivos e validação física de efeitos e perfis. Se Android ocultar o dispositivo ou recusar a interface, coletar o relatório antes de considerar outro transporte. Não há acesso Shizuku a USB comprovado. A grade mostra Enter em dois segmentos e permite rolagem horizontal. A gravação por tecla pode ser parcial em caso de desconexão.

## 0.3.0 — 14/12/2026

Base 497a7d0 da fase 2. Versão 3, SDK 35. MainActivity.kt adapta navegação, painéis e densidade. Peripherals.kt separa entradas e tipos USB. KeyTester.kt desenha o ABNT2 e descarta o estado ao perder foco ou encerrar o teste. A lista USB é atualizada também após estabilização do hub. O ícone usa uma adaptação visual da imagem da conversa em WebP quadrado, com margem e fundo preto. O arquivo original não estava montado no ambiente.

Gradle testDebugUnitTest e assembleDebug passaram localmente com 13 testes JVM. Cobertura inclui listas simuladas de 4 e 7 itens, classificação HID, IDs ambíguos, escala, geometria do teclado, estado de teclas e protocolo anterior. apksigner confirmou o mesmo certificado local das versões 0.1.0 e 0.2.0. A prévia do Actions usa outra chave. Não houve teste físico de hubs, teclado, instalação desta versão, launchers ou Android 17. Próxima etapa é executar o roteiro no README e conferir teclas reservadas e eventuais diferenças de scanCode.

## 0.3.1 — 14/12/2026

Base 21d9728. O usuário confirmou a detecção do SEMICO 100% e do mouse pela lista de entradas Android na versão anterior. USB Host estava vazio. V60 ainda não testado. O app agora identifica esses layouts por VID/PID do teclado, exibe legendas, oferece teste na própria tela inicial e destaca pressões e toques breves. O rodapé mostra OpenAurum Hotline404x e Android Version com a versão do pacote. Créditos originais no README e documentação.

Gradle testDebugUnitTest e assembleDebug passaram localmente com 15 testes, incluindo correspondência de IDs, mapa de 63 teclas e pulso sem repetição. APK 0.3.1 código 4 verificado com aapt e apksigner, mesmo certificado local do 0.3.0. Falta conferir pulsos e telas no aparelho real.

## 0.3.2 — 14/12/2026

Base b223c88. Visuals.kt acompanha o primeiro dedo até soltar, limita a saturação na borda e anima o marcador. MainActivity.kt mantém a prévia de iluminação em memória durante o arraste. O gesto de tinta também funciona na aba Teclado. Nenhum comando USB novo.

Gradle testDebugUnitTest e assembleDebug passaram localmente. Os 18 testes JVM incluem centro, borda, direção e saturação da roda. APK código 5 verificado com aapt e apksigner, mesmo certificado local do 0.3.1. O comportamento do gesto e a fluidez ainda precisam ser conferidos em aparelho físico.

## 0.3.3 — 14/12/2026

Base 0139184. O usuário relatou arraste travado na 0.3.2. A percepção de 15 FPS não é uma medição. Em Visuals.kt, a posição vai direto ao desenho do marcador. A cor temporária atualiza os canais e o desenho das teclas sem recompor o painel por amostra. A prévia Static de cor única compartilha a paleta e não cria relógio de animação. O rascunho é salvo ao soltar. Motion.kt reúne abertura, controles, navegação e pulsos nas laterais. O manifesto solicita sensorLandscape. Tema inicial escuro com o ícone existente, incluindo recursos para API 31 ou posterior. Nenhuma espera programada.

Passaram localmente assembleDebug e 20 testes JVM, incluindo comparação da paleta com a fórmula anterior e mudanças no conjunto de dispositivos. aapt confirmou versão 0.3.3, código 6 e orientação 6. apksigner confirmou a mesma assinatura local do 0.3.2. Sem diferenças em Lighting, UsbController, Protocol, Peripherals, Board ou Profiles. Sem validação visual, medição de quadros ou teste de hardware neste ambiente. Próximo passo no roteiro do README.

## 0.3.4 — 14/12/2026

Base 4299e6d. O usuário relatou engasgos na roda e demora ao alternar abas na 0.3.3. Agora há uma página ativa com translação curta de 80 ms. Visuals.kt desenha as cores da prévia em conjunto, mantém as legendas em camada própria e atualiza a leitura RGB no desenho durante o arraste. O estado do Shizuku é consultado em IO e o relatório USB é construído sob demanda. O diagrama inativo do Início evita um animador por tecla.

As tarefas testDebugUnitTest e testOptimizedUnitTest passaram com os mesmos 22 testes em cada variante. As novas verificações cobrem todos os valores de cada canal e as posições do V60, incluindo as duas partes de Enter. assembleDebug, assembleOptimized, lintVitalOptimized e R8 passaram. O APK local optimized tem 1.634.886 bytes, versão 0.3.4 código 7. aapt confirmou a ausência de depuração e apksigner confirmou o certificado local da 0.3.3. Testes JVM não executam o APK final. Sem aparelho ou emulador acelerado para confirmar abertura, fluidez, tempos de quadro ou interação física. Seguir roteiro no README.

## 0.3.5 — 14/12/2026

Base e36616e. O usuário viu o V60 36AE:FE9C em USB Host e relatou que a cor física não mudou. A captura exibia permissão pendente, sem comprovação de uma tentativa de gravação. O botão ficava abaixo dos descritores. O painel passou ao topo dos controles de Início, Iluminação, Teclado e Configurações. Agora distingue autorização, teste HID e confirmação. V60Link.kt lê firmware e modo com os comandos de protocol.py. UsbController.kt usa UsbRequest para endpoints de interrupção e valida a concessão consultando UsbManager. A autorização nunca aplica o rascunho. Após o eco, o app consulta o modo real informado pelo V60.

25 testes JVM passaram tanto em testDebugUnitTest quanto em testOptimizedUnitTest. Os novos testes verificam estados, comandos de leitura e rejeição de respostas curtas, fora da faixa ou de outro comando. Não houve teste físico. Ainda precisamos de um TXT com a primeira tentativa de leitura e, se ela funcionar, confirmar a mudança dos LEDs com uma aplicação explícita de Static. A interface 2 pode estar ocupada pelo Android. Não forçar a liberação do driver.

Passaram assembleOptimized, lintVitalOptimized e R8. aapt confirmou 0.3.5 código 8 e apksigner confirmou o mesmo certificado local da 0.3.4. Gradle 8.13 emitiu aviso de depreciação para futura migração ao Gradle 9.

## 0.3.6 — 14/12/2026

Base ebd20b4. A referência em origin/main segue em 5d6a43f. O usuário informou que a iluminação não muda. A captura anterior confirma enumeração pelo UsbManager e permissão pendente naquele momento. Sem TXT novo nem teste físico, a causa no aparelho segue indeterminada. A implementação 0.3.5 recusava interfaces sem INT OUT, só enfileirava a leitura após concluir a saída e não relia os campos gravados. Nenhuma dessas hipóteses foi comprovada no aparelho.

HidSession.kt prepara IN antes de OUT e distingue as conclusões. HidPolicy.kt valida endpoints e respostas. Na ausência de OUT, a interface precisa ter apenas INT IN de 64 B para usar o Output SET_REPORT correspondente ao caminho Linux. Não se repete uma gravação por transporte diferente. UsbController.kt registra abertura, claim, transferências, eco, modo e releitura. MainActivity.kt oferece testes individuais, vincula a confirmação à conexão e solicita confirmação visual. A comparação do firmware não foi realizada em hardware. Shizuku informa a identidade se disponível, sem acesso HID comprovado.

29 testes JVM passaram em cada uma das variantes debug e optimized. A comparação com a referência reproduziu 45 pacotes de 64 bytes com respostas simuladas. Passaram lintVitalOptimized, R8 e assembleOptimized. Versão 0.3.6 código 9, certificado local igual ao da 0.3.5, SHA-256 do APK local c4391ce91d7b5741bb469359487f77eebff8559169ae6d10a559bd9a10b24525. Próxima etapa é examinar o TXT após a sequência de leitura. Não repetir gravações quando a leitura ou o acesso à interface falhar.

## 0.3.7 — 14/12/2026

Base c0a7c21. O usuário informou fechamento ao iniciar após atualizar no Android 17. Na JVM, o construtor compilado da 0.3.6 com serviços Android simulados reproduziu NullPointerException em UsbController.trace (linha 368), chamado por record no init (linha 170). O ThreadLocal clock ainda era nulo. A falha independe do teclado e da versão do sistema. Não recebemos o rastreamento do telefone.

UsbJournal cria o primeiro registro com um formatador imutável java.time disponível desde a API 26. A interface, os perfis, os pacotes e as permissões não mudaram. O mesmo ensaio local completou 20 ciclos de criação e fechamento do controlador por variante com serviços simulados. Passaram 31 testes em debug e 31 em optimized, lintVitalOptimized, R8, assembleOptimized e a comparação com os 45 vetores HID da referência. O Actions agora instala e inicia duas vezes o APK otimizado em emulador API 37 em um trabalho separado. Conferir o resultado no push.

Versão 0.3.7, código 10. O certificado do APK da sessão corresponde ao da 0.3.6 local. SHA-256 do arquivo 19d5c72a457a164f0d30567f7084801ffc0ad7c023cacb24d119d1a42e6df6c1. Confirmar abertura sem hub no aparelho do usuário, depois leitura do V60. Sem validação física.

## 0.3.8 — 14/12/2026

Base 66f6583. A nova captura do usuário mostra o app aberto, USB autorizado e falha em claimInterface(2,false), antes de enviar relatórios HID. Não há errno no retorno Java. O usuário autorizou explicitamente o teste opcional de reserva exclusiva apenas na interface 2. AOSP prevê nova tentativa após EBUSY. O Shizuku iniciado via ADB não garante acesso adicional nessa etapa.

InterfaceAccess.kt filtra os descritores e vincula a opção ao dispositivo, caminho USB e revisão da conexão. MainActivity.kt pede confirmação para leitura, separada da confirmação de gravação. UsbController.kt começa pela reserva normal mesmo após consentimento, confere a liberação e fecha a conexão. Sem mudança de protocolo, firmware ou perfis.

Passaram 36 testes em cada variante, lintVitalOptimized, R8, assembleOptimized e comparação dos 45 vetores HID. Ensaio local adicional da JVM com serviços Android e respostas USB simulados reproduziu a recusa normal, a leitura exclusiva, o envio vermelho confirmado separadamente e a revogação na demonstração e desconexão. Versão 0.3.8, código 11. Certificado local igual ao da 0.3.7. SHA-256 do APK local 761e06bc0feac1e17b98f31bb56d4c07ed6e9eb050a377a75e19313ef42f6aa9. Aguardar teste do usuário e TXT. Sem validação física do acesso exclusivo ou RGB.

## 0.3.9 — 14/12/2026

Base 2617397. As duas capturas da versão 0.3.8 ainda mostram a tentativa normal recusada, com a opção de acesso exclusivo disponível. Não mostram o resultado de claimInterface(2,true). Foi baixado PG-ARML-RGB01.zip do link oficial da Pichau. Extração estática em diretório temporário e análise documentadas em docs/PICHAU_V60.md, sem executar ou versionar componentes do fabricante.

O app oferece a confirmação de acesso exclusivo quando a reserva normal é recusada e o dispositivo passa pelos filtros. O último resultado exclusivo fica separado. A sessão exige leitura válida antes de liberar RGB. Nenhuma gravação é reapresentada automaticamente. A execução da 0.3.8 no Actions publicou a prévia, mas o emulador falhou antes da instalação porque não localizou startup.ini. Na 0.3.9 o workflow define explicitamente o caminho do AVD e verifica sua existência.

Passaram 37 testes por variante, comparação com os 45 pacotes do projeto de referência, lint vital, R8 e assembleOptimized. Um ensaio local da JVM com Android e USB simulados cobriu recusa normal, recusa exclusiva, retenção do resultado, bloqueio de escrita, leitura, teste vermelho e revogação. Versão 0.3.9 código 12. Certificado igual ao da 0.3.8 local. SHA-256 do APK da sessão 22edf7fc6fe08bffd26b4c654b144fef9ef6d9fb84a8f1d9bbf37db92956b5cd. Aguardar o TXT após a confirmação de leitura. Sem teste físico do V60.

## 0.3.10 — 14/12/2026

Base ee875ae. A prévia 0.3.9 foi publicada e o teste de abertura no emulador Android 17 passou no Actions. Na 0.3.10, o seletor compartilhado por Iluminação e Teclado abre HexEditor ao tocar na amostra ou no lápis. Aceita RRGGBB e AARRGGBB do Android, com ou sem #. A cor de exemplo #FF8938DF produz RGB 137, 56, 223. Os perfis seguem com 24 bits e o brilho não depende da opacidade. A confirmação usa a atualização local existente.

Passaram 41 testes em cada variante, incluindo o exemplo, códigos inválidos, zeros à esquerda e tinta por tecla. Passaram lintVitalOptimized, R8 e assembleOptimized. Versão 0.3.10 código 13. Assinatura local igual à 0.3.9. SHA-256 do APK da sessão 12a61a6d196b7c2ea0a50b8a1d9596b496f371614488d4906f68c43da0125490. Teste da colagem no celular e validação física do RGB pendentes.

## 0.3.11 — 14/12/2026

Base 2eb423d. O usuário informou mouse M348 de 2,4 GHz com dongle e pediu a tradução dos efeitos e Spin de uma cor. O programa oficial e o OpenAurum original só permitem Spin RGB no V60. Effects.kt traduz e descreve os 17 modos. A prévia de giro de uma cor anima o brilho, aceita HEX e pode ser salva. Há atalho para escolher a onda horizontal na mesma cor. O programa não transmite a simulação e mantém o modo Spin multicolorido original.

MouseDpi.kt, MouseCapture.kt e DpiMeasurement.kt implementam medição por distância, meta por VID/PID e acesso aos ajustes do Android. A medição é aproximada. O VID/PID genérico e o modelo informado não forneceram protocolo documentado para ler ou gravar DPI no receptor. Nenhuma alteração de DPI do sensor é enviada. Não há registro de movimentos.

Passaram 46 testes nas variantes debug e optimized, 45 pacotes de referência, lint vital, R8 e assembleOptimized. Testes incluíram estimativa de DPI, filtragem de dispositivos e bloqueio de qualquer relatório para a simulação de giro. Versão 0.3.11 código 14. Certificado igual ao APK local da 0.3.10. SHA-256 do APK local c1ce8025f6ae984a7376c64e7e309de820960787f73e705ffe8cdbf50d5347e4. Validação física do mouse e do V60 continua pendente.

## 0.4.0 — 14/12/2026

Continuação de 84acfba, branch codex/peripheral-lab, versionCode 15. O usuário confirmou cores, efeitos e velocidades na versão anterior. Não alteramos os pacotes ou transporte RGB. A observação do último comando fica no diário.

A versão anterior dependia de uma View de 1 dp na janela do diálogo e de um único caminho de eventos. A fórmula de deslocamento já era adequada. Não havia cálculo da margem ou verificação de retorno. Não há captura física para atribuir a falha no M348 a um fator único. Agora a janela focada encaminha os movimentos relativos do dispositivo escolhido durante o teste. O modo em tela usa pixels. O receptor continua sem envio de comandos. Foram adicionados Devices, DeviceCenter, MouseStats, MouseArt, Scenes, Appearance e Backup, com testes em MouseLabTest e ExpansionTest.

Validação local com JDK 17 e SDK 35 em testDebugUnitTest, testOptimizedUnitTest e assembleOptimized. Passaram 55 casos por variante, incluindo simulação de múltiplas entradas, contadores, calibração, perfis e rejeição de backups. A referência Python reproduziu os 45 pacotes. Verificações auxiliares com APIs simuladas cobriram foco, histórico, clique duplicado, leitura sem escrita, recusa, acesso opcional, vermelho, demonstração e desconexão. Nenhum teste físico nesta sessão. A abertura no Android 17 é verificada no job startup-android-17 após o push.

APK da sessão SHA-256 7d9aadd930f121599a66e1e5fb31a642e98cf3e05c83f0e8cbe34cf1b83e665e. Certificado local fad2cad147ac21207e39f49e982532e620f1aceaf64bc70f4169769f56149ab9 igual ao da 0.3.11 da sessão. O GitHub prepara a prévia v0.4.0-beta.1 com certificado próprio temporário. Conferir a execução antes de oferecer a atualização.

## 0.4.1 — 14/12/2026

Continuação de 526ac1a em codex/mouse-shapes, versionCode 16. A versão 0.4.0 havia sido publicada e aberta duas vezes no emulador Android 17. MouseMenu.kt cria a aba independente, permite trocar de entrada e abre o laboratório na ferramenta escolhida. KeyShapes.kt e ShapePicker.kt implementam oito formatos, miniatura, deslocamento e opção de fundo apagado. Nenhum comando novo. Os atalhos anteriores permanecem disponíveis.

Os 59 testes em cada variante passaram. MouseShapesTest cobre as 36 posições, o coração ABNT2, a seleção ajustável, o tratamento de fundo, o perfil JSON e o isolamento dos receptores. Os 45 pacotes de referência continuaram idênticos. As simulações auxiliares de captura e USB passaram. Após corrigir o retorno local do bloco de navegação rejeitado pelo R8, assembleOptimized concluiu com sucesso. APK da sessão SHA-256 be6a2f591416f9498eb63bc08f345b93653601be6ebeee99250b81d2eab3fb78. Mesmo certificado local da 0.4.0. A prévia do Actions usa chave temporária. Conferir startup-android-17 no push e validar depois em hardware real.

## 0.4.2 — 14/12/2026

Continuação de 62711b4, codex/dpi-spin, versionCode 17. A prévia 0.4.1 passou no emulador API 37. Nesta sessão conferimos o HEAD da referência, o recurso 2517 da Pichau e a identificação do receptor. O M348 segue sem protocolo de DPI comprovado. O app diferencia a meta da estimativa e compara séries por nível físico. A animação Spin de uma cor permanece local. Há pausa, seleção do ângulo e conversão opcional em quadro estático, além de atalhos de ondas. Não há alterações no transporte.

Passaram 62 testes em cada variante, os 45 pacotes de referência, simulações auxiliares de captura e USB, lint vital e assembleOptimized. APK da sessão SHA-256 8d04b51c31e4ae619d35ba8dd6b004c7936db1f7a9045b56cc71808b64972665 com o mesmo certificado da 0.4.1 local. A prévia do GitHub usa chave temporária. Verificar o job de inicialização no push. Sem validação física desta versão.

## 0.4.3

Continuação de cd67133, versionCode 18. PeripheralBattery.kt consulta a carga da entrada selecionada em Início e Mouse no Android 12+. Renovação manual, ao retomar e a cada minuto em primeiro plano. Sem novas permissões ou comandos. Passaram 65 testes por variante, lint vital, comparação de 45 pacotes HID e assembleOptimized. Sem teste físico. Conferir o M348 em BT e pelo receptor e a execução de startup-android-17. SHA-256 do APK local e831ab0486ddb17f7638ea79a3fd11f5d7061d4367e23167cc02ece9548ecd07.

## 0.4.4

VersionCode 19. Removida a consulta de bateria de DeviceCenter. Única chamada em MouseMenu. Passaram 65 testes por variante e assembleOptimized. Sem validação física.

## 0.5.0 • codex/studio • versionCode 20

Continuação de codex/mouse-battery (211c645). Studio.kt e MainActivity.kt agrupam as ferramentas e mantêm cabeçalho e navegação em paisagem. Conectar e Desconectar gerenciam uma sessão lógica. UsbController.kt verifica a permissão e lê o V60. Aplicar reutiliza o caminho HID e espera o retorno. Configurações → Avançado concentra diagnósticos. Permanecem as restrições de Giro monocromático, DPI estimado e bateria exclusiva do menu Mouse.

Build local otimizado com R8 e assinatura verificada compatível com o APK local 0.4.4. Passaram 68 testes em debug e 68 em optimized. Os 45 relatórios de 64 bytes coincidiram com os vetores Python. Simulação local do controlador com substitutos Android conferiu autorização, reserva normal e exclusiva, opção desativada, recusa dupla, envio, resposta inválida, demonstração e desconexão. O teste de captura de mouse simulou foco, lotes e calibração. O workflow inclui emulador API 37 e capturas das seis áreas. A confirmação física anterior de RGB não valida a nova versão. Ainda falta repetir os testes físicos do ROADMAP.

## 0.5.1 • codex/studio • versionCode 21

O [workflow 49387811394](https://github.com/Hotline404x/OpenAurum-Android/actions/runs/49387811394) publicou a prévia 0.5.0, abriu o APK duas vezes e percorreu as seis áreas em paisagem no Android 17 emulado. A revisão das capturas revelou ícones escuros sobre a barra escura. A 0.5.1 acompanha o tema local nas duas barras desde a abertura e ajusta título e largura dos controles RGB. A simulação adicional bloqueou escrita com dois V60, recusa de permissão e remoção durante a autorização. Falha de liberação não gerou recibo. A validação com periféricos físicos permanece pendente.

## 0.6.0 • codex/audio-scenes • versionCode 22

Continua 9945496 e inclui os ajustes locais de 0.5.1. Nove sons sintetizados em três estilos, SoundPool com ciclo de vida e controle por evento. Configurações → Áudio oferece volume, abertura e prévias. Perfis reúne os oito originais, três tabelas do editor e seis novas cenas. Duplicar cria um perfil local. A estrela salva um ID. Backup v2 lê arquivos v1. O fluxo de USB e HID permanece o de 0.5.0.

Passaram 74 testes por variante, incluindo 27 amostras WAV, filtros de som, favoritos, leitura v1, gradientes, cópias e 17 cenas com memória simulada. Comparação dos 45 vetores Python sem diferença. Simulações adicionais do controlador USB e captura de mouse passaram. O teste em hardware desta versão está pendente.

## 0.6.1 • codex/red-audio • versionCode 23

Base 12ad074. O usuário relatou ausência de som. A 0.6.0 bloqueava tudo se o volume de sistema fosse zero ou o toque estivesse em vibração. A causa no aparelho ainda não foi confirmada. AppAudio agora usa mídia, ganho ajustado e MediaPlayer se o SoundPool não puder iniciar. AudioTools mostra estado e fornece teste e controles locais. A opção de ouvir com toque silenciado é desligada por padrão. Não há permissão nova. Appearance inclui Vermelho Pichau no índice 5 e mantém os cinco anteriores.

Passaram 77 testes em cada variante, incluindo a política de silêncio, o ganho e o backup com os seis temas. O workflow verifica a seleção do vermelho e o retorno do teste de som pelos dois caminhos no emulador. Falta comprovar a saída acústica no aparelho do usuário.

## 0.6.2 • codex/audio-output • versionCode 24

Continuação do commit a8cd1a9. A 0.6.1 permaneceu muda no aparelho. O emulador API 37 iniciou SoundPool e MediaPlayer nessa versão, mas o teste não media a saída. O tema Vermelho Pichau foi observado nas capturas. Sem diagnóstico do telefone, não atribuir o problema a uma causa única.

A abertura agora aguarda a primeira amostra e o primeiro plano. O app acompanha o estado de volume, toque e Não perturbe. Se houver bloqueio por silencioso, o usuário pode liberar os sons da mídia no Início. AudioTrack reproduz uma sequência de 440, 660 e 880 Hz e informa avanço e rota. A variante local OpenAurum Áudio permite comparar áudio direto ao lado da beta com outra assinatura. A CI usa o monitor de um dispositivo virtual isolado quando disponível. Validação acústica no telefone ainda pendente.

Passaram 80 testes unitários em debug e 80 em optimized, incluindo abertura fora de ordem, rota e análise de frequência das três notas. Os vetores HID continuam idênticos.

O emulador 17 da execução 49396952820 informou 28800 de 28800 quadros de PCM na rota 2 e aceitou as duas outras reproduções, mas o monitor PulseAudio do host mediu silêncio. Para distinguir a saída do Android da saída do host, a verificação seguinte usa a saída digital do AVD descartável com scrcpy 5.1 e exige sinal e as três frequências. O APK não recebe dependências nem permissões adicionais. Nenhum arquivo de áudio capturado é publicado.

## 0.7.0 • código 25

O usuário confirmou áudio funcionando na 0.6.1. Encerrada a investigação de áudio. A CI conserva testes dos players e acrescenta abertura do modelo e exposição em Android 17. Base remota 4dd7054, ramo codex/keyboard-3d.

Layouts.kt gera 18 combinações. ModelView.kt, ModelShaders.kt e KeyMesh.kt desenham malha procedural, atlas de letras, curso das teclas e iluminação da prévia. O aplicativo principal usa Updates.kt para releases estáveis. Há uma versão opcional com sufixo .soundcheck para testar sem substituir a beta assinada por outro runner.

88 testes em debug e 88 em optimized sem falhas. Comparação dos 45 relatórios com a referência sem diferença. Simulações de conexão e mouse passaram. Na JVM a malha compacta tem de 8.920 a 22.088 triângulos. Isso não mede FPS. Faltam medições em Mali e Adreno, validação USB, Bluetooth e atualização real entre versões estáveis de mesma assinatura.

### 0.7.0 beta 2 • código 26

O ensaio de rotação com a malha do APK e os shaders GLES no Mesa llvmpipe detectou uma rotação duplicada no vertex shader. Corrigido o cálculo, com distância baseada nos oito cantos da caixa. O Enter ISO/ABNT2 agora tem superfície contínua. O instalador só pede autorização depois de verificar o arquivo e retoma o fluxo ao voltar ao app. O pacote local principal mantém o certificado da 0.6.1 local. A beta do GitHub usa chave temporária e a variante paralela mantém dados separados. Não desinstale a versão anterior para testar.

A versão revista tem 8.892 a 21.976 triângulos no V60. Os 60 ângulos de teste em 900 × 380 passaram sem erro de GL no renderizador por software, com cores de ensaio e sem o atlas de letras do Android. Não extrapolar para a taxa de quadros do celular.

### 0.7.0 beta 3 • código 27

A execução 49442828870 do GitHub Actions abriu a beta 2 no Android 17, percorreu as abas e confirmou OpenGL sem erros. A amostra de 30 intervalos levou 3.552 ms no SwiftShader. A captura mostrou texto estreito. Corrigida a proporção do atlas. Reduzido o desenho de faces ocultas e de camadas cobertas pela placa. O modo automático limita a largura da superfície 3D a 1680 px e reduz para até 1080 px se os primeiros dez intervalos passarem de 550 ms. A interface e a escala permanecem independentes. Qualidades manuais Média a Ultra mantêm a resolução da superfície. Verificar a execução do commit de publicação e fazer ensaios físicos de desempenho e entrada.

## 0.8.0 • MobiCore • código 28

Base 5953dfd. Identidade, créditos, catálogo local e sessão RGB pela API Android. O único protocolo proprietário controlado continua sendo Aurum V60 com confirmação física anterior. QMK/VIA, Vial, HID LampArray, Sonix, Holtek e Sinowealth não receberam controle HID bruto. AULA F75 entrou como referência em três variantes. Teste físico pendente para a API Android Lights, especialmente exposição de luzes RGB por fabricante.

## 0.8.1 • código 29

O Início escolhe um teclado físico via InputManager, com opção do Aurum por UsbManager. A escolha é guardada localmente pelo descritor Android. Layout e padrão usados no testador aparecem no Início. Teclados desconhecidos usam referência 100% até que a pessoa ajuste o layout. O transporte RGB permanece inalterado.

## 0.8.2 • código 30

Por escolha do usuário, a distribuição continua em pré-lançamentos. A CI publica um único APK otimizado em cada tag de beta e a edição paralela permanece descontinuada. As betas usam uma chave temporária e a migração entre assinaturas usa backup JSON. O código Android da 0.8.2 foi preservado e os 95 testes por variante passaram na compilação local anterior.

## 0.8.3 • código 31

Shizuku mantém consulta opcional de estado e permissões. O diagnóstico se atualiza por eventos do serviço. Guias no catálogo para Z11/K568R e controle mono para luz explicitamente ajustável via SDK. Sem comandos HID novos. A CI exige chave permanente para beta e estável e compara a primeira versão já publicada nessa cadeia antes de aceitar uma nova. O mesmo pacote continua em uso. Instalações com chave temporária exigirão migração única.

O usuário autorizou a assinatura temporária especificamente para v0.8.3-beta.1. Essa publicação reutiliza o único APK da execução 49510643324, com compilação e teste Android 17 aprovados. A próxima publicação regular continua preparada para a chave permanente.

## 0.8.4 • código 32

Conectar usa a seleção Meu teclado. Teclados genéricos e V60 visível apenas via InputDevice abrem um diálogo de identificação e teste sem solicitar permissão USB. Sem teclado, o diálogo orienta sobre USB OTG e Bluetooth e permite nova busca. O controle RGB do V60 selecionado e reconhecido no USB segue pela sessão existente.

O usuário confirmou a detecção no teclado de membrana 100% com o APK 0.8.4. A pedido dele, a beta 1 será publicada com um único APK, reutilizando a compilação aprovada no Android 17 na execução 49518931568.

## 0.8.5 • código 33

O Início exibe fabricante, modelo informado e VID:PID da seleção. Descritores de USB são usados apenas quando o inventário identifica uma associação única. O V60 usa a identificação já verificada. Dados ausentes ou genéricos não são convertidos em uma marca ou modelo. Nenhum comando de periférico foi alterado.

Publicação solicitada como beta 1 no GitHub, em um único APK com assinatura temporária, após teste no emulador Android 17.

## 0.8.6 • código 34

Incluídos ANIHIBKRD, ANIHIBKBL, ANIHIWHRD e ANIHIWHBL no catálogo. O atalho abre o testador existente em 60% ABNT2. A documentação distingue inscrições Fn da foto do Black Red de funções ainda não testadas. O teclado está com o amigo do usuário em outra cidade. VID/PID, controlador, firmware e acesso à iluminação aguardam dados da unidade. O transporte HID permanece inalterado.

O usuário solicitou o pré-lançamento v0.8.6-beta.1 no GitHub para o amigo fazer o teste físico. A CI compila o APK otimizado e verifica a abertura no Android 17 antes de publicá-lo com assinatura temporária.

## 0.8.7 • código 35

AudioSync usa AudioRecord com PlaybackCapture consentido no Android 10+ ou microfone, serviço em primeiro plano e FFT de 2048 amostras a 48 kHz. Prévia 2D/3D e cinco efeitos. O V60 fica fora da saída física por persistência em flash. Android Lights é usado apenas quando o teclado anuncia RGB. Sem áudio armazenado ou mudanças nos pacotes HID.

Os certificados dos APKs públicos 0.8.5 e 0.8.6 são distintos. O atualizador mantém verificação de hash, pacote, versão e assinatura. Um conflito confirmado aciona orientação de backup e download, sem abrir o instalador incompatível. 0.8.7 beta 1 continua com assinatura temporária.
