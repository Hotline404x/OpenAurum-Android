# Protocolo USB

Fonte: [OpenAurum protocol.py](https://github.com/its-danilo/openaurum/blob/5d6a43f9840c139a7e28599c8043260920f754dd/openaurum/protocol.py) e [documentação original](https://github.com/its-danilo/openaurum/blob/5d6a43f9840c139a7e28599c8043260920f754dd/docs/PROTOCOL.md), de its-danilo, GPL-3.0.

VID 36AE, PID FE9C. O original seleciona hidraw input2, interface HID 2, página vendor FF00, relatórios de 64 bytes sem report ID. A camada hidraw do Linux usa prefixo 00, enquanto a transferência USB direta implementada aqui envia 64 bytes sem esse prefixo. A presença de endpoints interrupt IN e OUT de 64 bytes e a equivalência do transporte no Android dependem de teste físico. O app rejeita outras interfaces e usa claimInterface(false). Não há detachment forçado de driver.

Comandos implementados, todos preenchidos com zeros até 64 bytes:

- 06 05: lê informações, resposta AA 05.
- 06 16 00 00 00 01 00 01: lê ajustes do modo Static, resposta AA 16, campos nos bytes 7–15.
- 06 0B 0B 00 00 01 00 01 BR SP 01 01 00 HH SS VV: seleciona Static em uma cor. BR e SP vêm da leitura anterior e são validados em 0–4 e 0–2. HSV é convertido do RGB escolhido. O eco nos bytes 7–15 é conferido.

As configurações são gravadas em flash segundo o original. A escrita ocorre apenas após toque e confirmação. Falhas, timeouts, dados e respostas são registrados. Cada operação abre a conexão temporariamente e libera a interface em finally; comandos são serializados. Nenhum firmware, reset de fábrica, keymap, macro ou gravação em lote é implementado.

Risco técnico pendente: Android pode recusar a interface se o driver a possuir. Shizuku via ADB não é uma garantia de acesso a hidraw nem foi implementado. A comunicação HID, digitação paralela, latência e comportamento em desconexão precisam ser medidos no aparelho real.
