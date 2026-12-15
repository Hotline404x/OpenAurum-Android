# Protocolo USB

Fonte: [OpenAurum protocol.py](https://github.com/its-danilo/openaurum/blob/5d6a43f9840c139a7e28599c8043260920f754dd/openaurum/protocol.py) e [documentação original](https://github.com/its-danilo/openaurum/blob/5d6a43f9840c139a7e28599c8043260920f754dd/docs/PROTOCOL.md), de its-danilo, GPL-3.0.

VID 36AE, PID FE9C. O original seleciona hidraw input2, interface HID 2, página vendor FF00, relatórios de 64 bytes sem report ID. A camada hidraw do Linux usa prefixo 00, enquanto a transferência USB direta implementada aqui envia 64 bytes sem esse prefixo. A presença de endpoints interrupt IN e OUT de 64 bytes e a equivalência do transporte no Android dependem de teste físico. O app rejeita outras interfaces e começa com claimInterface(false). Consulte a exceção opcional da versão 0.3.8 ao final.

Comandos implementados, todos preenchidos com zeros até 64 bytes:

- 06 05: lê informações, resposta AA 05.
- 06 16 00 00 00 01 00 01: lê ajustes do modo Static, resposta AA 16, campos nos bytes 7–15.
- 06 0B 0B 00 00 01 00 01 BR SP 01 01 00 HH SS VV: seleciona Static em uma cor. BR e SP vêm da leitura anterior e são validados em 0–4 e 0–2. HSV é convertido do RGB escolhido. O eco nos bytes 7–15 é conferido.

As configurações são gravadas em flash segundo o original. A escrita ocorre apenas após toque e confirmação. Falhas, timeouts, dados e respostas são registrados. Cada operação abre a conexão temporariamente e libera a interface em finally; comandos são serializados. Nenhum firmware, reset de fábrica, keymap, macro ou gravação em lote é implementado.

Risco técnico pendente: Android pode recusar a interface se o driver a possuir. Shizuku via ADB não é uma garantia de acesso a hidraw nem foi implementado. A comunicação HID, digitação paralela, latência e comportamento em desconexão precisam ser medidos no aparelho real.

## Fase 2

A revisão de referência continua em 5d6a43f. O modo MM varia de 0 a 16. Lemos 06 16 00 00 00 01 00 MM antes de 06 0B. Preservamos os campos do teclado em LightOff e CustomLightning. Nos outros modos usamos BR 0–4, SP 0–2 e X1 1. Spin e ColorLoop são sempre RGB. Em uma cor o nível usa a escala geométrica MONO_MIN do original. No modo RGB a velocidade e o brilho são discretos. Stream pode apagar em BR 1.

CustomLightning lê sete relatórios 06 13 3A LL HH a partir de 0 até 336 em passos de 56. A resposta AA 13 contém o endereço e 56 bytes a partir do byte 8. Comparamos apenas os 63 índices conhecidos. Para cada diferença, 06 14 03 LL HH 00 00 00 RR GG BB usa o endereço 3 × índice e verifica o eco nos bytes 3–10. Relemos a tabela antes de selecionar o modo. Uma interrupção pode deixar uma gravação parcial. Reconecte e reaplique o perfil. Não usamos a escrita em lote devido ao problema documentado de três bytes extras. Não há animações enviadas repetidamente pelo app.

Diagnóstico de revisões exige comparar VID/PID, interface 2 HID sem protocolo de teclado, dois endpoints de interrupção de 64 bytes e respostas. O Android não expõe a página de uso no objeto UsbInterface. Nenhum outro PID foi confirmado. Até a 0.3.4, o transporte usava bulkTransfer. A 0.3.5 usa UsbRequest. A API Shizuku permite consultar o serviço e a permissão. A identidade shell via ADB não garante acesso aos nós hidraw ou USB nem contorna SELinux. Não há implementação de transporte Shizuku nem solicitação de privilégios. Referências https://github.com/RikkaApps/Shizuku-API e https://developer.android.com/develop/connectivity/usb/host.

## Hubs e teste de teclado em 0.3.0

A lista USB é plana. O número de portas e a tensão não são deduzidos dela. Classe 9 indica hub. Classe 3, subclasse 1 e protocolos 1 e 2 indicam teclado e mouse boot, respectivamente. Outras interfaces HID ficam sem classificação específica. Um dispositivo composto pode anunciar ambas as funções.

InputManager fornece uma lista independente que pode incluir Bluetooth. O testador usa somente eventos da janela com foco e do ID selecionado. A posição vem do scanCode Linux fornecido pelo Android. Não abre interfaces, solicita permissões USB ou grava eventos. O sistema pode interceptar algumas teclas.

Nenhum comando foi adicionado. O destino de configuração exige um único 36AE:FE9C e a interface de configuração verificada. O controlador invalida operações ao desconectar o V60 e agenda nova enumeração após 850 ms. Remover outro dispositivo identificado preserva a sessão. Uma queda de energia pode parecer uma remoção comum. Não há repetição automática de gravação após reconectar.

### 0.3.1

A captura enviada pelo usuário mostra SEMICO USB Keyboard 1A2C:6004 e SIGMACHIP USB Mouse 1C4F:0048 em Entradas do Android com a lista USB Host vazia. O primeiro par identifica a prévia 100% neste setup. O V60 36AE:FE9C usa 60%. Nenhuma correspondência visual autoriza acesso RGB. O tamanho físico não é um campo obrigatório do protocolo HID. O pulso de 155 ms é local e não gera pacotes.

Na versão 0.3.2, o arraste no seletor circular só altera a prévia local. Soltar o dedo não aciona gravação USB. Nenhuma alteração de protocolo.

Na versão 0.3.3, o brilho nas bordas compara conjuntos de identificadores das listas que o app já recebe. O efeito indica uma mudança observada pelo Android e não confirma permissão, alimentação ou comunicação HID. Não há consultas, transferências ou comandos adicionais para produzir a animação.

Na 0.3.4 o relatório de compatibilidade é montado ao copiar, compartilhar ou exportar. A consulta de estado do Shizuku é assíncrona. Não houve mudanças de transporte, protocolo, autorização ou gravação no dispositivo.

## 0.3.5

A captura do usuário mostra SDCINNOVATION Gaming Keyboard 36AE:FE9C, interfaces 0 e 1 de teclado e início da interface HID 2, com permissão pendente. Os endpoints da interface 2 não estão legíveis na captura.

O botão de autorização usa PendingIntent imutável de uso único, com identificador da solicitação. Ao voltar ao app ou receber a resposta, o controlador confere a permissão real do UsbManager para o mesmo dispositivo. A concessão inicia apenas 06 05 e 06 0A. O segundo comando vem de Keyboard.current_mode() em protocol.py, revisão 5d6a43f. A resposta AA 0A traz o modo no byte de índice 7, validado no intervalo 0–16.

Para os endpoints de interrupção da interface 2, o app usa UsbRequest com buffer direto e requestWait de 500 ms no executor. Em timeout cancela a requisição e aguarda a conclusão do cancelamento antes de tentar nova leitura. Falhas de escrita não disparam repetição automática. Após o eco de 06 0B, lê 06 0A para comparar o modo ativo. Uma falha nessa etapa pode ocorrer depois de uma gravação bem-sucedida. Verifique o modo por leitura antes de repetir. Não há medição física da cor.

Referência Android https://developer.android.com/reference/android/hardware/usb/UsbRequest

## Auditoria da versão 0.3.6

A revisão remota de its-danilo/openaurum em 14/12/2026 era 5d6a43f9840c139a7e28599c8043260920f754dd. Foram consultados protocol.py, Keyboard.cmd, stored, write, current_mode, info, set_key e apply, além de docs/PROTOCOL.md. A origem usa os.write e os.read em hidraw Linux. Não usa hidapi nem Feature Reports nesse caminho.

### Transporte e ordem

O único destino permitido continua sendo um V60 36AE:FE9C visível pelo UsbManager, com permissão, interface 2 HID 3/0/0 e configuração alternativa zero. O código rejeita alvos duplicados e vincula a confirmação de escrita à geração e ao identificador da conexão. Uma entrada identificada por InputDevice não serve como destino. Nenhuma transferência usa as interfaces 0 ou 1. A página de uso FF00 está documentada pelo original e não consta em UsbInterface. Não há endereço de endpoint fixo no Python. Os endereços reais são obtidos dos descritores Android.

O prefixo 00 do hidraw é removido pelo Linux para relatórios sem ID. O Android transmite exatamente 64 bytes. O Linux tenta Output por interrupção e, se não existe saída de interrupção, usa SET_REPORT de classe para a interface. Consulte [hidraw_send_report](https://github.com/torvalds/linux/blob/master/drivers/hid/hidraw.c), [usbhid_output_report e usbhid_set_raw_report](https://github.com/torvalds/linux/blob/master/drivers/hid/usbhid/hid-core.c) e HID 1.11 §7.2.2.

- Um par INT de 64 bytes usa UsbRequest nas duas direções.
- Se só existe um endpoint INT IN de 64 bytes, a saída usa controlTransfer com bmRequestType 0x21, bRequest 0x09, wValue 0x0200 (Output, ID zero), wIndex 2 e wLength 64. Essa rota reproduz a semântica de hidraw. Não há confirmação de que o aparelho do usuário tenha essa topologia.
- Endpoints ambíguos, tamanho diferente ou ausência de IN bloqueiam os comandos. Não há tentativa de Feature, bulkTransfer ou reenvio por um segundo transporte após falha.
- A primeira tentativa de reserva ocorre sem forçar a liberação de driver. A recepção fica enfileirada antes do envio. O app aceita conclusões IN e OUT em qualquer ordem e exige o tamanho de saída completo. Registra queue, requestWait, quantidade de bytes, timeout e cancelamento. O limite de espera é 500 ms por conclusão, com até oito respostas e três tentativas de leitura. Escritas em flash têm só uma tentativa. O Python drena o descritor de arquivo ao abrir. O Android usa uma conexão privada, filtra comando e endereço e descarta respostas incompatíveis. Não há espera extra de inicialização no original.

### Aplicação e verificação

A movimentação do seletor continua local. Confirmar Aplicar ou um teste de cor abre uma sessão, exige 06 05 e lê os ajustes do efeito com 06 16. A seleção e gravação ocorrem em 06 0B. Não há comando adicional de salvar no original. A tabela por tecla continua usando as leituras 06 13 e escritas individuais 06 14, sem lote. O app valida o eco de 06 0B, lê o modo via 06 0A e relê 06 16. Confere velocidade e MO, HSV em mono e BR em multicolorido. Ignora o XX normalizado na releitura. LightOff e CustomLightning verificam o modo, com a tabela Custom verificada separadamente. A leitura do estado não mede luz emitida. Se a confirmação falhar após OUT, não repetir automaticamente a gravação.

### Comparação reproduzível

Execute `python3 -B tools/reference_vectors.py ../openaurum-reference | diff - app/src/test/resources/hid-vectors.txt` a partir da raiz com a revisão indicada. O script chama Keyboard.apply e Keyboard.cmd originais com descritor simulado, sem abrir USB e sem persistir dados. O arquivo traz 45 relatórios gerados a partir das escritas de 65 bytes, retirando somente o ID vazio. HidPolicyTest compara os 64 bytes restantes para informações, modo atual, leitura e escrita dos 17 modos, cores adicionais e Space individual. As respostas são simuladas. Não são capturas de um V60 físico.

### Shizuku e hubs

[Shizuku UserService](https://github.com/RikkaApps/Shizuku-API#userservice) via ADB usa UID 2000. No [ueventd.rc padrão do AOSP](https://android.googlesource.com/platform/system/core/+/refs/heads/main/rootdir/ueventd.rc), /dev/hidraw* tem modo 0660 system:system e /dev/bus/usb/* tem 0660 root:usb. A identidade shell por si só não concede esses grupos nem substitui as políticas SELinux, autorização USB e disponibilidade do driver. O diagnóstico consulta o tipo de serviço e a autorização do app. Não executa comandos shell. Não foram medidas permissões de um aparelho específico.

A API não fornece aqui a tensão nem o número de portas. Comparar registros por OTG direto e pelo hub, mantendo o mesmo telefone. Uma falha de claim não comprova falta de alimentação. Uma desconexão invalida a confirmação. A lista e os últimos 2048 registros podem ser exportados em TXT ou JSON. A tela mostra os 12 mais recentes. Não são exportados nomes de periféricos alheios ao alvo, números de série, digitação ou dados de respostas HID alheias ao comando.

### Inicialização do diagnóstico em 0.3.7

UsbJournal registra a abertura antes de o controlador registrar o receptor USB. Essa entrada indica somente o início do diagnóstico. Não comprova enumeração, permissão ou comunicação. Nenhuma transferência nova foi incluída. Os relatórios de 64 bytes permanecem iguais aos da versão 0.3.6.

### Reserva opcional da interface 2 • 0.3.8

A captura enviada mostra falha de claimInterface(2,false) depois da autorização e abertura. A IllegalStateException exibida vem da verificação do retorno falso no aplicativo. A API Java não informa errno. O motivo do bloqueio no aparelho ainda não foi medido.

Segundo a [API USB Host](https://developer.android.com/reference/android/hardware/usb/UsbDeviceConnection#claimInterface(android.hardware.usb.UsbInterface,%20boolean)) e a [implementação JNI do AOSP](https://github.com/aosp-mirror/platform_frameworks_base/blob/master/core/jni/android_hardware_UsbDeviceConnection.cpp), com force=true e EBUSY o Android tenta desvincular o driver só da interface indicada e repete a reserva. Se releaseInterface tiver êxito, o Android permite a reconexão do driver. O retorno não comprova que o driver voltou. Em caso de falha pode ser necessário reconectar o cabo. O fabricante pode alterar esse comportamento.

InterfaceAccess.kt só admite a tentativa com um único V60 autorizado, uma configuração, interface 2 única HID 3/0/0 alt 0, endpoints interrupt de 64 bytes separados e teclado boot na 0 ou 1. O teste só é oferecido após retorno falso. Ao confirmar, o app tenta false primeiro e, se ainda necessário, verifica de novo a conexão e a permissão e tenta true uma vez. O teste envia somente 06 05 e 06 0A. O registro inclui plan, eligible, retornos das reservas, liberação e fechamento. A sessão de leitura precisa concluir com sucesso para reutilizar a opção nas ações seguintes daquela conexão. Falhas não disparam gravações. As interfaces de digitação nunca são reivindicadas.

Shizuku via ADB não assegura o acesso hidraw ou a retirada de um driver. A autorização USB já estava concedida. Mantemos USB Host sem root e não executamos shell nem alteramos permissões do telefone.

### Verificação do software oficial em 0.3.9

A [análise estática do programa 1.1.0](PICHAU_V60.md) confirma o uso de Output e Input de 64 bytes com ID zero no WebHID. O APK mantém o transporte e os vetores do OpenAurum original. Uma recusa da reserva antecede o envio HID. A tela oferece a confirmação de leitura e guarda o resultado exclusivo separado. O controle e a interface só liberam gravação depois da leitura bem-sucedida de 06 05 e 06 0A para a mesma conexão. Um erro, a demonstração ou a troca de conexão invalidam a leitura.

### Entrada HEX em 0.3.10

O seletor HEX trabalha localmente com RGB de 24 bits. O alfa de AARRGGBB é descartado. Digitar, colar ou confirmar a cor não inicia transferências. A gravação usa a ação já existente após leitura do V60, com o mesmo protocolo.

### Giro e mouse na 0.3.11

O recurso de iluminação do V60 no programa oficial desativa cor e paleta nos modos 3 e 4. Na [referência](https://github.com/its-danilo/openaurum/blob/5d6a43f9840c139a7e28599c8043260920f754dd/openaurum/protocol.py) esses modos estão em NO_MONO. O giro de uma cor é uma variação de brilho desenhada no app. A marca opcional spinPreview em um perfil do modo 3 impede aplicar esse rascunho. A alternativa de onda horizontal usa o modo 5 existente, só após ação separada. Não há escrita por quadro.

O M348 de 2,4 GHz foi informado pelo usuário. A captura anterior indicava SIGMACHIP 1C4F:0048. Não foi confirmado um protocolo de ajuste do sensor para esse receptor. Não foi localizado um dispositivo com esse VID no catálogo consultado do libratbag. O medidor não pede acesso USB. Usa [captura de ponteiro do Android](https://developer.android.com/develop/ui/views/touch-and-input/gestures/movement#pointer-capture) e SOURCE_MOUSE_RELATIVE. O [AOSP](https://android.googlesource.com/platform/frameworks/native/+/refs/heads/main/services/inputflinger/reader/mapper/CursorInputMapper.cpp) desativa aceleração nesse modo. O cálculo é a magnitude do deslocamento relativo acumulado multiplicada por 2,54 e dividida pela distância em centímetros. Erro na distância, eventos perdidos ou processamento do fabricante afetam a estimativa. Não se trata de leitura do sensor. Só a meta por VID/PID fica salva, sem histórico de movimento.

## 0.4.0 • Separação entre HID e entrada Android

O usuário confirmou cores, efeitos e velocidade no V60 antes desta atualização. Mantivemos os mesmos relatórios, fluxo de autorização, teste exclusivo opcional, leitura de volta e bloqueios. O painel observa o diário, só apresentando os dois primeiros bytes após uma saída completa de 64 bytes. O retorno pode ser uma consulta de modo posterior à gravação. Não implica confirmação visual. O editor calcula localmente as cores dos índices de Board.kt e usa o modo 16 já existente. Não cria um novo efeito dinâmico no firmware.

O mouse não abre interface USB. A associação de descritores exige correspondência única em ambas as direções por VID/PID e função. O teste usa o ID de entrada Android. O código de [CursorInputMapper no AOSP](https://android.googlesource.com/platform/frameworks/native/+/refs/heads/main/services/inputflinger/reader/mapper/CursorInputMapper.cpp) trata captura e aceleração de maneira diferente do cursor normal. MouseCapture usa AXIS_RELATIVE_X/Y incluindo histórico e aceita X/Y como deslocamento apenas em SOURCE_MOUSE_RELATIVE. O fallback em tela nunca alimenta o calibrador. A consulta ao catálogo do [libratbag](https://github.com/libratbag/libratbag/tree/master/data/devices) não identificou suporte comprovado a M348 ou 1C4F:0048. Isso não prova ausência de capacidade no hardware.

Com deslocamento líquido inferior a 10 contagens ou inferior a 80% do trajeto, o teste pede repetição. Para média m, desvio absoluto máximo d e distância L em cm, a margem indicativa é arredondada para cima a partir de d + (m + d) × 0,1 / (L − 0,1). Não é intervalo de confiança nem inclui erros sistemáticos. Metas de comparação são locais por VID/PID, compartilhadas por receptores de mesma identificação.

## 0.4.1 • Formatos e menu Mouse

Cada formato seleciona índices do mapa ABNT2. As duas partes do Enter compartilham o índice 76. Os formatos móveis usam quatro fileiras para evitar a barra de espaço. A moldura inclui a borda inferior. Selecionar ou mover uma figura não altera o perfil nem envia relatórios. Pintar monta a tabela local do modo 16. Por padrão a base é o desenho local anterior com a cor do rascunho para índices sem pintura. A opção de fundo apagado define RGB zero nos demais índices. A aplicação explícita segue o fluxo de leitura, comparação e confirmação já existente. A aba Mouse usa o inventário e dados do Android sem abrir sessão HID.

## 0.4.2 • Limites da aplicação física

O HEAD do OpenAurum consultado permanece em 5d6a43f. O modo 3 está em NO_MONO. O módulo 2517 do software Pichau 1.1.0 para 36AE:FE9C indica color e palette desativados no modo 3. A tabela por tecla persiste em flash segundo a seção de segurança da referência. Nenhum caminho volátil verificado foi encontrado. SpinFrame usa centros físicos das teclas e trata o Enter como um LED. A conversão opcional produz apenas um rascunho estático no modo 16. A gravação continua separada, manual e com leitura de volta. As ondas usam os modos existentes 5 e 7.

O identificador anteriormente observado, 1C4F:0048, não corresponde à entrada homônima M348 de outro fabricante no catálogo usb.ids. No catálogo de dispositivos do libratbag consultado não foi localizada correspondência de protocolo. A meta e o nível medido não determinam os estágios programados no receptor. Os números de teste são locais e não geram relatórios USB. As séries exigem três medições e ficam em memória. O app aponta ambiguidade quando a faixa de distância até a meta da melhor série pode se sobrepor à de outra.

## 0.4.3 • Bateria

A leitura de InputDevice.getBatteryState (API 31+) depende dos dados expostos pelo Android. A consulta confere ID, VID, PID e nome da entrada antes de ler a carga. Sem sondagem HID, comandos próprios, pareamento ou permissão Bluetooth adicional. Valores ausentes, NaN e fora de 0 a 1 não viram porcentagem.

Desde a 0.4.4, somente a aba Mouse consulta a carga da entrada de mouse selecionada.

## 0.5.0 • sessão no aplicativo

Conectar reúne a solicitação de permissão e a leitura INFO para um único V60. A espera por permissão expira em 45 s. O app verifica o alvo e a concessão real. Se a reserva normal falhar antes de qualquer pacote e o descritor permitir, a preferência local de acesso exclusivo (ativada por padrão) autoriza uma tentativa READ_TRIAL para a mesma conexão. O teste repete a reserva normal antes de usar true na interface 2. Lê apenas firmware e modo. Não há nova tentativa automática depois de falha HID.

O ponto verde exige autorização e leitura válida para o mesmo nome USB, ID e geração. Cada operação fecha o transporte após a resposta e a liberação da interface. Desconectar invalida o estado local, sem alterar o driver de digitação ou revogar a permissão do sistema. Acesso pelo botão Aplicar exige sessão válida. A gravação persiste os ajustes sem outro diálogo. Só se mostra sucesso após as verificações do modo correspondente e a liberação da interface. Os testes de cor em Avançado ainda pedem confirmação. Nenhum novo comando ou transporte foi introduzido.

A 0.5.1 ajusta apenas a apresentação e mantém o controlador, os testes de conexão e os pacotes de 0.5.0.

## 0.6.0 • cenas e áudio

A prévia, a estrela e Duplicar só afetam o app. Aplicar usa a mesma sessão verificada, bloqueios e leitura de retorno. Galaxy e Forest geram tabelas fixas do modo 16. Aurora, Oceano e Sunset conservam o cálculo anterior. A velocidade não é enviada para tabelas. Lava (15), Ice (9), Purple Dream (2) e Electric Blue (10) usam o caminho monocromático nativo, com brilho e velocidade. A miniatura representa uma amostra. O som de aplicação acompanha o início da escrita. O de sucesso exige o recibo USB do controlador. Sem acesso novo ao mouse, sem áudio via HID e sem alteração de protocolo.

## 0.6.1

A saída de mídia e o tema Vermelho Pichau são locais. O teste de som não abre USB. A correção não altera cenas, relatórios, verificação de sessão nem gravação do V60.

## 0.6.2

O teste de saída identifica apenas o tipo de rota informado por AudioTrack. Não abre dispositivos, não envia pacotes, não força a saída do telefone e não interfere no controle RGB. A variante opcional soundCheck não anuncia abertura automática ao conectar o teclado. A conexão manual usa o fluxo verificado.

## 0.7.0

Nenhum pacote adicionado ou alterado. O modelo usa o identificador de entrada selecionado e mapeia posições físicas para índices de iluminação apenas na prévia. Na ausência do scan code usa keyCode quando reconhecido. Os modos 3D, seleção de padrão, instalação de versões e testes não reivindicam interfaces USB nem chamam Apply. Conectar e Aplicar continuam sujeitos ao filtro USB e à sessão V60 existentes.

## MobiCore 0.8.0

O driver Aurum V60 mantém as mesmas operações e bytes. A rota nova usa InputDevice LightsManager para luzes RGB de teclado externo expostas pelo Android, sem reivindicar interfaces USB. VID/PID do Aurum e reconhecimento no catálogo não permitem usar essa rota para o V60. As importações de perfis e backups continuam lendo o formato existente.

## MobiCore 0.8.3

A comparação com a 0.8.1 não encontrou transporte USB via Shizuku nem alteração no provider. O estado deixou de depender da atualização USB. Os listeners acompanham disponibilidade e autorização do serviço ao abrir as configurações. A leitura roda fora da thread de interface. As transferências do V60 e a autorização USB ficam no fluxo nativo.

## AudioSync 0.8.7

A referência OpenAurum e a análise estática da Pichau documentam persistência dos ajustes e das cores por tecla. Não foi identificado um método volátil e verificado para o Aurum V60. AudioSync não usa as rotinas HID, não grava na memória e exclui 36AE:FE9C do destino de luzes ao vivo. A saída física opcional usa sessões temporárias InputDevice LightsManager, limitadas a luzes RGB de teclado explicitamente anunciadas. Sem teste físico de AudioSync até este checkpoint.
