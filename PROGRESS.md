# Progresso

## 0.1.0 — MVP

Base analisada: its-danilo/openaurum, commit 5d6a43f9840c139a7e28599c8043260920f754dd, GPL-3.0. O original usa Linux hidraw na interface 2 de 64 bytes. Android usa USB Host diretamente e pede permissão, com acesso apenas à interface 2 sem desconectar o driver. O transporte Android e a disponibilidade dos endpoints são hipóteses ainda sem confirmação no teclado.

Implementado: detecção e permissões OTG, listagem de dispositivos/interfaces/endpoints, leitura de informações, cor estática via leitura prévia dos ajustes, confirmação da resposta, logs compartilháveis, PT-BR/inglês, tema de sistema, testes de protocolo e workflow de APK. As escritas explícitas usam os valores de brilho e velocidade lidos do modo estático, com RGB convertido em HSV.

Teste físico, funcionamento da digitação enquanto a interface de configuração é reivindicada, e Android 17: pendentes. Não há root, Shizuku, firmware, reset nem escrita de tabela por tecla. Claim sem force pode ser recusado pelo Android; uma alternativa sem root só deve ser escolhida após diagnóstico real. Releases exigem segredos e teste de atualização com mesma assinatura. Veja README.

Compilação local em 14/12/2026: JDK 17 e SDK 35, testDebugUnitTest e assembleDebug concluídos com sucesso. O APK gerado é de diagnóstico e não constitui validação física. CI e artefato no GitHub ainda dependem da execução após publicação da branch.
