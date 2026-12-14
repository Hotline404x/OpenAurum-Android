# Protocolo USB

Fonte: [OpenAurum protocol.py](https://github.com/its-danilo/openaurum/blob/5d6a43f9840c139a7e28599c8043260920f754dd/openaurum/protocol.py) e [documentação original](https://github.com/its-danilo/openaurum/blob/5d6a43f9840c139a7e28599c8043260920f754dd/docs/PROTOCOL.md), de its-danilo, GPL-3.0.

VID 36AE, PID FE9C. O original seleciona hidraw input2, interface HID 2, página vendor FF00, relatórios de 64 bytes sem report ID. A camada hidraw do Linux usa prefixo 00, enquanto a transferência USB direta implementada aqui envia 64 bytes sem esse prefixo. A presença de endpoints interrupt IN e OUT de 64 bytes e a equivalência do transporte no Android dependem de teste físico. O app rejeita outras interfaces e usa claimInterface(false). Não há detachment forçado de driver.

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
