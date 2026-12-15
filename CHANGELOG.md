# Changelog

## 0.8.7

- AudioSync analisa áudio interno permitido ou microfone em tempo real, com graves, médios, agudos e batidas. Cinco efeitos com prévias 2D e 3D.
- Saída física por sessão Android Lights apenas para teclados com RGB exposto. O V60 tem prévia. Os comandos RGB conhecidos do V60 gravam na memória flash.
- Atualizador verifica o APK e diferencia assinatura incompatível de falha de download. Em caso de chaves diferentes, oferece acesso ao backup e à página do GitHub.
- A beta 1 usa assinatura temporária.

## 0.8.6

- Catálogo Vinik Anihi 60% com quatro SKUs, referência visual dos atalhos Fn e atalho para testar em 60% ABNT2.

## 0.8.5

- Início mostra marca/fabricante, modelo informado e VID:PID do teclado selecionado quando disponíveis.

## 0.8.4

- Detecção do teclado de membrana 100% confirmada pelo usuário. A beta 1 é distribuída em um único APK com assinatura temporária.

- Conectar mostra o teclado reconhecido pelo Android e abre seu testador.
- A autorização USB para RGB fica reservada ao Aurum V60 quando ele é o teclado selecionado.

## 0.8.3

- Shizuku em Configurações com atualização ao conectar, desconectar e voltar ao app.
- Brilho e respiração para luzes de teclado externo que o Android anuncia como ajustáveis.
- Guias Fn por revisão e referências para E-YOOSO Z11 e Redragon Dark Avenger K568R.
- A beta 1 usa assinatura temporária. O atualizador mantém a verificação de certificado, pacote, tamanho, hash e versão.

## 0.8.2

- Um único APK para instalar e compartilhar, publicado como pré-lançamento.
- Edição paralela descontinuada. Perfis e preferências podem ser migrados pelo backup JSON.
- Publicação de betas pela CI com assinatura temporária, sem configuração de chave permanente.

## 0.8.1

- Início mostra o teclado selecionado e abre o testador de modelos genéricos em um toque. A seleção é lembrada pelo identificador local de entrada do Android.
- Quando o Aurum V60 é o teclado ativo, o Início destaca os controles RGB existentes.

## 0.8.0

- Nova identidade MobiCore, logotipo, créditos Hotline404x e redes sociais em Sobre.
- Catálogo pesquisável com 2.074 definições VIA, referências adicionais do AULA F75 e acesso ao diagnóstico exportável.
- Efeitos temporários para luzes RGB de teclados externos expostas pela API pública do Android.
- Atualizador aceita os nomes MobiCore e OpenAurum para APKs estáveis. Mantidos pacote, leitura de backups antigos e transporte Aurum V60.

## 0.7.0

- Testador 2D e 3D para teclados reconhecidos pelo Android. Escolha manual de 60%, 65%, 75%, 80%, 96% ou 100% em ABNT2, ANSI e ISO.
- Modelo tridimensional com teclas independentes, luzes do rascunho, exposição, câmera livre, tela cheia e controles de qualidade.
- Letras proporcionais e ajuste automático da resolução 3D pelo tempo entre quadros.
- Consulta de versões estáveis no GitHub com verificação de integridade, assinatura e versão antes do instalador do Android.
- Preservados sons, cenas, perfis, mouse, DPI e transporte HID do V60.

## 0.6.2

- Corrige o som inicial perdido quando a tela abria antes do carregamento do áudio. Início sinaliza bloqueios e permite autorizar mídia no silencioso.
- Teste com três notas, saída de áudio e avanço de reprodução. Modo de áudio direto via AudioTrack além de SoundPool e MediaPlayer.
- Variante opcional OpenAurum Áudio para testar em paralelo, com dados e permissões próprios e sem abertura automática por USB.

## 0.6.1

- Efeitos seguem o volume de mídia do telefone. Testar som indica bloqueio ou início da reprodução. MediaPlayer cobre recusas do SoundPool e pode ser escolhido manualmente.
- Silencioso e vibração respeitados por padrão, com opção local de ouvir mídia. Não perturbe permanece ativo.
- Tema Vermelho Pichau com fundos escuros, destaque vermelho e suporte a backup.

## 0.6.0

- Nove efeitos sonoros originais em três estilos. Volume, abertura opcional, modo silencioso e teste individual.
- 17 cenas em Perfis com miniaturas, favoritas, cópia para edição e Aplicar em um toque. Aurora, Oceano e Pôr do sol reutilizam as tabelas originais.
- Seis novas cenas. Galaxy e Forest são fixas. Lava, Ice, Purple Dream e Electric Blue usam efeitos nativos.
- Backup v2 inclui preferências de áudio e favoritas. Importa v1 e preserva o formato dos perfis.
- Incorpora os ajustes locais da 0.5.1.

## 0.5.1

- Corrige contraste do relógio, indicadores e navegação quando o tema do app difere do Android.
- Ajusta o alinhamento do título e o espaço para os controles de cor em paisagem.

## 0.5.0

- Conectar reúne autorização, leitura do V60 e tentativa opcional de reserva exclusiva da interface 2. Desconectar encerra a sessão.
- Aplicar grava os ajustes escolhidos em um toque, com indicação de retorno do teclado. Sem repetição automática de gravação.
- Nova barra lateral com seis áreas em paisagem. Iluminação e Por tecla ficam em Teclado. Os testes USB e logs ficam em Configurações → Avançado.
- Prévia do teclado com profundidade, controles de cor compactos, amostras dos perfis e atalho no desenho do mouse.

## 0.4.4

- A leitura e o indicador de bateria ficam exclusivamente na aba Mouse.

## 0.4.3

- Indicador de bateria em Início e Mouse para entradas compatíveis no Android 12 ou posterior. Inclui atualização manual, alerta visual de carga baixa e estado de carregamento quando disponível.

## 0.4.2

- As opções de DPI indicam metas locais. Comparação de medições por nível do botão físico com aviso de incerteza. O M348 permanece sem protocolo de configuração verificado.
- Prévia de Giro monocromático com pausa, ajuste de posição e conversão em cena fixa por tecla. Mantidos Spin RGB e bloqueio de envio da animação monocromática. Atalhos para ondas horizontal e vertical.

## 0.4.1

- Nova aba Mouse com identificação, seleção de entrada, dados do receptor, meta, sensibilidade e atalhos para atividade e calibração.
- Oito formatos de seleção no editor de teclas, miniatura completa, deslocamento e ajuste manual. A pintura pode manter as demais cores do desenho ou apagar as outras teclas.
- Preservados os comandos, a confirmação de gravação e o formato de perfis do V60.

## 0.4.0

- Corrigida a captura do mouse em janela focada. Testes de botões, scroll, direção, trajetória, CPS, pausas e eventos Android.
- Calibração relativa de DPI com repetição e margem. O M348 continua sem acesso direto ao sensor.
- Central de dispositivos e painel com último envio completo. Teste de combinação de teclas com pico, faltas e extras.
- Oito perfis prontos, duplicação, renomeação, paleta, regiões e gradiente estático por tecla.
- Cinco temas, destaque, gradiente, efeito de vidro e backup com validação. Transporte RGB do V60 preservado.

## 0.3.11

- Nomes e explicações dos 17 modos em português. Velocidade lenta, média ou rápida.
- Simulação de giro de uma cor com opção de mudar para onda horizontal na mesma cor. Spin monocromático bloqueado no USB.
- Estimativa de DPI com movimento relativo, seleção do mouse, meta local e atalho para os ajustes do Android. Sem gravação no receptor.

## 0.3.10

- Digitação e colagem de HEX nas abas Iluminação e Teclado, com validação e amostra antes de confirmar.
- Compatível com RRGGBB e AARRGGBB, com ou sem #. O canal alfa é ignorado pelo seletor RGB.

## 0.3.9

- Oferece a leitura exclusiva ao receber a recusa normal na interface 2 de um V60 compatível. Exige confirmação e guarda o último resultado exclusivo no diagnóstico da conexão.
- Bloqueia a gravação até a leitura de firmware e modo. Nenhuma tentativa de gravação anterior é repetida.
- Registra os resultados da análise estática do programa oficial 1.1.0 e corrige o caminho do dispositivo virtual no Actions.

## 0.3.8

- Teste opcional de leitura exclusiva após falha de reserva da interface 2 em um único V60 autorizado.
- Reutilização apenas após firmware e modo válidos, limitada à conexão atual e com opção de desativar.
- Diagnóstico da tentativa normal, tentativa exclusiva, liberação e fechamento. Nenhum novo relatório HID.

## 0.3.7

- Corrige o fechamento antes da primeira tela ao registrar a inicialização do controlador USB.
- Acrescenta testes do primeiro evento, do limite do histórico e da abertura do APK otimizado em emulador Android 17.
- Preserva os perfis, a interface e o protocolo HID da 0.3.6.

## 0.3.6

- Recepção HID antes da saída, suporte a interface sem INT OUT pelo caminho Output do Linux e validação dos ajustes após aplicar.
- Testes individuais do V60, confirmação visual e diagnóstico detalhado com TXT e JSON.
- Vetores de referência gerados com o projeto original. Compatibilidade física pendente.

## 0.3.5

- Autorização USB no topo e teste de conexão sem gravação.
- Transporte de interrupção com UsbRequest e leitura do modo após aplicar.
- Estados distintos de detecção, permissão, resposta e erro.

## 0.3.4

- Navegação com uma única página ativa e transição de 80 ms.
- Camadas separadas para cores e legendas. Atualização dos canais durante o gesto sem recalcular o layout dos controles.
- Relatório USB sob demanda e consulta de estado do Shizuku fora da linha principal.
- Prévia com R8 e depuração desativada.

## 0.3.3

- Orientação horizontal desde a janela inicial e transição do ícone para o painel.
- Movimento em abas, botões, seletores, menus, cartões e diálogos. Realce de mudanças na lista de periféricos.
- Otimização do arraste na roda de cores e da prévia local. Suporte à remoção de animações do sistema.

## 0.3.2

- Arraste contínuo no seletor circular de Iluminação e Teclado, com marcador animado e atualização imediata da cor.

## 0.3.1

- Teclado 100% para SEMICO e 60% para V60 com legendas e teste na tela inicial.
- Piscar por toque e tecla física, com destaque durante a pressão.
- Rodapé OpenAurum Hotline404x com versão Android do app.

## 0.3.0

- Ícone adaptativo, navegação lateral e escala automática ou manual de 70% a 130%.
- Inventário USB e Android, separação de periféricos e nova enumeração após mudanças.
- Testador ABNT2 com seleção do teclado físico e destaque temporário, sem histórico.
- Prévia de diagnóstico em Releases. Testes físicos pendentes.

## 0.2.0

- Cinco abas, tema, idioma, prévia local e demonstração.
- Modos 0–16, mapa ABNT2 de 63 teclas, três cenas e edição de perfis JSON.
- Nova busca USB, estado do Shizuku, relatório TXT e JSON e conferência de escritas individuais.
- Validação física pendente.

## 0.1.0

- Primeiro MVP Android com diagnóstico USB, permissão e listagem de interfaces.
- Leitura de informações e teste de cor estática baseado no protocolo do OpenAurum.
- Logs exportáveis, testes de protocolo e CI com APK de diagnóstico.
- Workflow de release assinada por chave configurada pelo proprietário.
- Aguardando teste físico no Aurum V60 e Android 17.
