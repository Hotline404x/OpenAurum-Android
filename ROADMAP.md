# Roadmap

- [x] Analisar o protocolo e a licença do OpenAurum original.
- [x] MVP USB Host com diagnóstico, permissão, leitura e teste de cor estática.
- [ ] Verificar compilação em CI e testar em Android com Aurum V60 físico, incluindo digitação contínua e desconexão.
- [ ] Analisar logs de falha de reivindicação da interface. Investigar Shizuku sem root somente se necessário e tecnicamente demonstrável.
- [ ] Validar Android 17 e elevar SDK alvo quando disponível e testado.
- [ ] Implementar efeitos e brilho após validação física.
- [ ] Cores por tecla, layout ABNT2, perfis, cenas e importação/exportação em etapas futuras.
- [ ] Configurar chave estável de release e validar instalação e atualização assinadas.

## Fase 2
- [x] Implementar navegação, edição local, demonstração, cenas, efeitos, cores por tecla e relatório exportável.
- [x] Integrar consulta de estado do Shizuku.
- [ ] Validar interface 2 por OTG, modo estático, retorno da gravação, LED por tecla e digitação simultânea.
- [ ] Verificar dispositivos Android 17, telas estreitas, tablets e acessibilidade. Registrar revisões adicionais somente com evidências.
- [ ] Configurar assinatura de produção e realizar uma atualização de teste.

## Fase 3
- [x] Adicionar escala persistente, duas colunas em paisagem, ícone adaptativo e teste ABNT2.
- [x] Distinguir funções HID boot e entradas Android e isolar desconexões de periféricos.
- [ ] Verificar fisicamente os dois hubs, consumo, reconexões e combinações simultâneas de teclas.
- [ ] Revisar telas com recortes, fonte ampliada e launchers diferentes. Conferir mapa de teclas específicas do fabricante.

## 0.3.1
- [x] Usar os identificadores do SEMICO e V60 para selecionar 100% e 60%, exibir legendas e destacar toques breves.
- [ ] Conferir o destaque físico nos dois modelos, incluindo Enter ABNT2, numérico e modificadores.

## 0.3.2
- [x] Toque, arraste contínuo e marcador animado nos seletores de cor.
- [ ] Conferir no celular o arraste vertical, os limites da roda e a rolagem fora do círculo.

## 0.3.3
- [x] Paisagem desde a inicialização, abertura RGB sem pausa, movimento entre abas e realce de periféricos.
- [x] Separar desenho da roda e das teclas da recomposição da tela.
- [ ] Medir tempos de quadro no aparelho com o mesmo perfil e escala da 0.3.2. Conferir início a frio, rotação e redução de movimento.

## 0.3.4
- [x] Reduzir trabalho por quadro no arraste e retirar a sobreposição de páginas na navegação.
- [x] Oferecer prévia com R8 e depuração desativada, preservando o certificado de teste local.
- [ ] Comparar tempos de quadro em dispositivo físico, incluindo trocas rápidas de aba e roda em movimento.

## 0.3.5
- [x] Separar detecção USB, permissão, comunicação HID e confirmação do modo ativo.
- [x] Dar acesso à autorização e à aplicação no topo da tela.
- [ ] Obter diagnóstico físico de permissão, claim, firmware, modo e efeito visível no V60 do usuário.

## 0.3.6
- [x] Comparar pacotes com o Python original e documentar a política de transporte Linux e Android.
- [x] Separar testes de permissão, abertura, claim, leitura, quatro cores e respiração.
- [x] Registrar conclusão e tamanho das transferências e conferir configurações após o eco.
- [ ] Receber TXT do usuário em OTG direto, hub de 4 e hub de 7 portas. Confirmar a primeira etapa que falha, a iluminação visível e a digitação simultânea.

## 0.3.7
- [x] Corrigir a ordem de inicialização do diagnóstico e cobrir a primeira entrada em teste.
- [x] Incluir no Actions a abertura do APK otimizado em Android 17 sem USB.
- [ ] Confirmar no telefone a atualização sem perda dos perfis, a abertura sem hub e depois a leitura com o V60 conectado.

## 0.3.8
- [x] Localizar na captura a recusa da reserva normal da interface 2 após autorização.
- [x] Implementar teste opcional exclusivo de leitura e revogação da opção na troca do V60.
- [ ] Validar no Android 17 o retorno de claimInterface(2,true), firmware, modo, releaseInterface, digitação e LEDs. Se necessário comparar OTG direto e hubs usando o TXT.

## 0.3.9
- [x] Conferir estaticamente pacote, biblioteca HID e operações de iluminação do instalador oficial 1.1.0.
- [x] Diferenciar recusa normal e exclusiva, pedir a confirmação de leitura e bloquear gravações antes dela.
- [ ] Receber TXT de um teste exclusivo no telefone. Se a reserva passar, analisar as transferências e só então testar uma cor.

## 0.3.10
- [x] Permitir digitar ou colar código RGB ou ARGB nos dois seletores.
- [ ] Conferir no celular a colagem com teclado virtual e físico, o cancelamento e a pintura de teclas selecionadas em paisagem.

## 0.3.11
- [x] Traduzir efeitos e explicar os movimentos. Simular o Giro de uma cor com bloqueio USB.
- [x] Estimar o DPI por distância, com comparação a uma meta e indicação de velocidade do cursor.
- [ ] Conferir estimativas com o receptor M348 e régua, testar troca de foco e desconexão. Só implementar alteração física do sensor com protocolo confirmado.
- [ ] Conferir o efeito de uma cor no app e a onda horizontal no V60 físico após teste de leitura.

## 0.4.0

- [x] Central, Peripheral Lab, medição com margem, painel, perfis, temas, regiões e backups.
- [ ] Validar M348 em Android 17, laterais, DPI estimado, perda de foco e reconexão com hubs de 4 e 7 portas.
- [ ] Testar backup com o seletor de arquivos real e confirmar a aplicação das novas cenas no V60.
- [ ] Só habilitar perfis de DPI físico se houver identificação inequívoca, protocolo e leitura de confirmação documentados.
- [ ] Manter a assinatura de produção nos segredos do repositório para atualizações futuras.

## 0.4.1

- [x] Aba exclusiva de mouse com troca de entrada e atalhos de teste e calibração.
- [x] Oito formatos editáveis, miniatura, deslocamento e opção de apagar o fundo.
- [ ] Conferir o alinhamento das figuras no V60 real e a troca de entrada após reconectar um receptor no hub.

## 0.4.2

- [x] Comparar níveis medidos em sessão e diferenciar meta de configuração física.
- [x] Converter uma posição do Giro simulado em cena estática de uma cor.
- [ ] Identificar de forma verificável o receptor e o protocolo do M348 antes de oferecer ajuste real. Não há garantia de níveis 400 ou 3200.
- [ ] Spin monocromático animado no teclado segue indisponível. Reavaliar somente com modo de uma cor comprovado ou controle volátil verificado que dispense gravações por quadro.

## 0.4.3

- [x] Indicador nativo de bateria por entrada em Início e Mouse.
- [ ] Conferir o M348 em BT e 2,4 GHz e a troca de entradas no hub real.

## 0.4.4

- [x] Restringir as consultas de bateria à aba Mouse.

## 0.5.0

- [x] Unificar permissão e verificação em Conectar, manter Aplicar explícito e separar os diagnósticos.
- [x] Reorganizar as seis áreas em paisagem, validar os vetores e simular permissões, reserva, falha HID e remoção.
- [ ] Testar em Android 17 físico com OTG direto e hubs, incluindo recusa de permissão, retorno ao app, reconexão, digitação, mouse, editor e escala de 70% a 130%.
- [ ] Conferir no V60 real a aplicação em um toque após reserva normal e após a alternativa exclusiva.

- [x] Abrir duas vezes e percorrer as seis áreas no emulador Android 17 em 0.5.0. Corrigir contraste das barras na 0.5.1. Conferir novamente em aparelho físico.

## 0.6.0

- [x] Sons, três estilos, favoritas, cópias, aplicação das cenas no fluxo existente e compatibilidade com backups antigos.
- [ ] Ouvir os 27 timbres no telefone em Android 17, verificar silencioso, retorno do segundo plano e volume.
- [ ] Conferir as seis cenas novas no V60 e testar conexão pelo hub com mouse. Verificar salvos, favoritas e backup no telefone antes de distribuir uma versão estável.

## 0.6.1

- [x] Corrigir a dependência do volume de sistema, exibir o motivo de bloqueio, adicionar alternativa e tema vermelho.
- [ ] Ouvir no celular Android 17 com alto-falante e fones, testar silencioso e compatibilidade. Conferir contraste do vermelho e destaque personalizado.

## 0.6.2

- [x] Aguardar o primeiro plano e o carregamento da abertura. Oferecer teste de saída e reprodução de efeitos por AudioTrack.
- [ ] Obter o resultado das três notas no celular, com saída e progresso. Comparar saída do telefone, do hub e do Bluetooth se necessário.

## 0.7.0

- [x] Áudio confirmado pelo usuário na 0.6.1.
- [x] Layouts manuais, prévia procedural em OpenGL ES 3, teste simultâneo e verificador de releases.
- [ ] Medir quadros em aparelhos Mali e Adreno. Conferir a geometria com medições do V60. Validar entradas Bluetooth, USB e hubs físicos.
- [ ] Validar atualização com duas versões assinadas pela mesma chave permanente e conferir preservação dos perfis.

## MobiCore 0.8.0

- [x] Nova identidade, créditos do criador e atribuições de terceiros.
- [x] Catálogo VIA indexado e diagnóstico exportável.
- [x] Motor de cenas temporário para LED RGB de teclado exposto pelo Android.
- [ ] Validar a API Lights em hardware. Portar protocolos proprietários somente após identificação de firmware, transporte e interface por variante.
