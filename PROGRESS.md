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
