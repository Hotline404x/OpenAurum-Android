# Aurum V60 1.1.0 • análise estática em 14/12/2026

## Origem e escopo

A [página da Pichau Gaming](https://pichaugaming.com.br/drivers-e-softwares/) aponta o botão SOFTWARE da linha Aurum V60 para [PG-ARML-RGB01.zip](https://drivers.pichau.com.br/pichaugaming/software/PG-ARML-RGB01.zip). O pacote foi baixado em uma pasta temporária fora do repositório. Não executamos o instalador, executáveis, bibliotecas ou JavaScript do fabricante. A extração leu o ZIP, o arquivo 7z embutido no NSIS e o índice de resources/app.asar. Nenhum componente do fabricante foi incorporado ao projeto ou APK.

| Arquivo | Bytes | SHA-256 |
| --- | ---: | --- |
| PG-ARML-RGB01.zip | 93464324 | 2950106326fe85d47a8f618d076789a639f053495142779245a40b84e3a1128a |
| AURUM V60 Setup 1.1.0.exe | 93713931 | f848a360c1ffcc88f25123e9045566f829e6857c98a12642c46ee896761fb454 |
| resources/app.asar | 34010638 | 4c9f6b1bc312d75a8a1926df23d42a863ec233fe021106a486204c5164884be7 |

## O que foi confirmado

- O pacote é Electron. O inventário inclui bibliotecas de renderização e mídia. Não encontramos uma DLL HID específica do V60 ou módulo nativo node-hid no inventário analisado. O caminho ativo de comunicação identificado no JavaScript usa WebHID.
- main/assets/vid_pid_offline.js especifica VID 36AE, PID FE9C, página de uso FF00 e uso 0002. main/index.js e main/utils/comm.js verificam os identificadores. A lista genérica da interface contém outros modelos. Ela não foi usada para ampliar o conjunto de dispositivos permitidos.
- O recurso 36ae_fe9c.json do módulo 2517 contém modos 0 a 16. A página em build/_next/static/chunks/app monta uma fila de comandos, prepara 65 posições com um zero de compatibilidade, retira o primeiro byte e chama sendReport com ID zero e os 64 bytes restantes. As respostas chegam por inputreport. Não encontramos sendFeatureReport na rota de iluminação. O JavaScript não fixa endereços de endpoint USB nem um número de interface Android.
- O código usa 06 05 para informações e 06 0A para o modo. Na seleção de efeito lê 06 16 e envia 06 0B com 11 bytes de ajustes a partir do deslocamento 5. O modo fica na posição 7, o brilho na 8, a velocidade na 9, a direção na 10, o seletor de cor na 11 e HSV em 13–15. O aplicativo oficial também pode atualizar diretamente esses campos. O OpenAurum Android mantém a leitura prévia e o eco conferido.
- A tabela RGB é lida em blocos de 56 bytes com 06 13. A escrita individual 06 14 usa endereço igual a três vezes o índice de matriz e canais RGB. Nenhuma escrita em bloco foi adicionada. Não foi identificado comando separado de salvamento obrigatório após 06 0B nessa rotina.
- O JavaScript usa arredondamento para baixo em algumas conversões de HSV. Mantivemos a conversão do OpenAurum original para preservar os vetores de referência. Isso pode gerar pequenas diferenças de tonalidade e não explica uma recusa anterior à primeira transferência.

## Limites e ação no Android

A referência de interface 2 e das respostas AA vem do [projeto original](https://github.com/its-danilo/openaurum/blob/5d6a43f9840c139a7e28599c8043260920f754dd/docs/PROTOCOL.md). A página de uso FF00 e o uso 0002 são dados da referência. O Android seleciona a interface pelos descritores USB disponíveis e não atesta a página de uso em tempo de execução.

As capturas mostram claimInterface(2,false) recusado antes de qualquer pacote. Não há evidência nelas do resultado de claimInterface(2,true). A análise de Windows não determina o motivo da recusa do kernel Android. Não há razão comprovada para trocar o tipo de relatório nem usar Shizuku. No Android 17, registrar a tentativa exclusiva consentida, liberação e resposta do V60. A versão 0.3.9 separa o último resultado exclusivo da tentativa comum e exige leitura concluída antes de liberar uma gravação. Ver [protocolo](USB_PROTOCOL.md).
