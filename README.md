# MobiCore

**O coração do seu setup mobile.**

**Criador e idealizador e desenvolvedor: Hotline404x.** [TikTok oficial](https://www.tiktok.com/@hotline404x) · [GitHub](https://github.com/Hotline404x).

A versão 0.8.7 continua o OpenAurum Android com o mesmo applicationId, formatos de backup e estratégia de assinatura. O controle do Aurum V60 deriva do [OpenAurum de its-danilo](https://github.com/its-danilo/openaurum), GPL-3.0. Créditos também estão em Configurações → Sobre o MobiCore.

Em **Configurações → Catálogo de compatibilidade**, pesquise por marca, modelo, protocolo ou VID:PID e acesse o diagnóstico exportável. O índice tem 2.074 entradas via catálogo público VIA. A presença no índice registra uma referência de identificação. O RGB físico do Aurum V60 é confirmado. Outros teclados podem usar o testador de teclas sempre que o Android os reconhecer. Consulte [Notas de compatibilidade](docs/COMPATIBILITY.md).

## Visualização e teste

Em **Início**, o teclado selecionado mostra nome, layout, marca/fabricante e modelo quando informados pelo dispositivo. Se estiverem ausentes, o nome detectado e o VID:PID disponível ajudam a identificar o teclado. O atalho **Testar teclas** fica na mesma área. Se houver mais de um teclado, use **Meu teclado** para alternar. O botão **Conectar** abre a identificação e o teste do teclado, ou estabelece a sessão RGB do V60 selecionado via USB. O app lembra a preferência quando o Android fornece um identificador de entrada estável. Se o escolhido for desconectado, outro disponível aparece até ele voltar. O **Aurum V60** mantém seu painel RGB.

Em **Teclado → 3D**, arraste para girar, use a roda ou a pinça para aproximar e dois dedos ou Shift + arraste para deslocar. A barra superior rola na horizontal. **Centralizar** restaura a câmera. **Exposição** gira o teclado e **Tela cheia** recolhe os controles. Em **Teste 3D**, escolha o dispositivo no menu de tamanho e pressione várias teclas. A captura fica restrita ao teste em foco. Para ghosting use **2D**.

Toque em **60% · ABNT2** ou no tamanho atual para escolher entrada, tamanho, padrão e gráficos. As opções de qualidade vão de Baixa a Ultra, com seleção automática por memória e tempo entre quadros. MSAA depende da GPU. O limite de FPS é um teto. O 3D usa OpenGL ES 3.0 e o 2D continua disponível em dispositivos incompatíveis. A referência V60 usa o mapa do projeto e as proporções aproximadas da foto. Os outros modelos são genéricos. USB, hub e Bluetooth precisam aparecer como teclado no Android. O Android pode reservar combinações e não informa se o mecanismo é mecânico ou de membrana.

A prévia acompanha o rascunho RGB, inclusive Aurora e Oceano. A animação é uma simulação local. Use **Conectar** e **Aplicar** para o envio físico exclusivo ao V60.

## Atualização pelo aplicativo

Na abertura, o app principal consulta versões recentes no GitHub se passaram 12 horas desde a última consulta bem-sucedida. Também há **Configurações → Verificar atualizações**. A consulta envia apenas uma requisição pública de versão, sem perfis, entradas ou dados USB. O app reconhece lançamentos estáveis e betas a partir da 0.8.3. Cada atualização oferecida precisa ter versão base mais recente. O APK oficial segue o nome da tag, como `MobiCore-v0.8.3-beta.1.apk`. O atualizador confere o digest SHA-256 do GitHub. A instalação exige autorização pelo Android, assinatura idêntica, mesmo pacote, nome de versão correspondente e código maior. O Android pede a confirmação final.

## AudioSync

Abra a aba **AudioSync** e escolha **Áudio interno** no Android 10 ou posterior ou **Microfone**. Toque em **Iniciar** e autorize a captura. O áudio interno depende da política da fonte. Mesmo com consentimento, alguns aplicativos e conteúdos podem fornecer silêncio. O app analisa buffers em RAM e não grava áudio nem vídeo. A sessão em segundo plano pode ser encerrada pelo botão **Parar**, pela notificação ou pelos controles de captura do Android.

O visualizador mede graves, médios, agudos e batidas por FFT. Use Bass Pulse, Spectrum, Beat Sync, Aurora Music ou Ocean Music e ajuste cor, sensibilidade e intensidade. A prévia 3D exige OpenGL ES 3.0. Em Android 12 ou posterior, um teclado externo aparece como saída apenas se o Android anunciar luz RGB de teclado. A confirmação na interface indica envio à API. Confira fisicamente as luzes do dispositivo. A captura termina ao parar ou revogar a autorização. Desconectar o periférico ou ativar a demonstração encerra a saída física e mantém a prévia. O Aurum V60 fica em prévia no AudioSync, pois seus comandos conhecidos gravam em flash.

## Áudio

Se o Android estiver no silencioso ou na vibração, **Início → Ativar e testar** autoriza o som de mídia apenas neste app e toca três notas. Isso não altera o modo do telefone. Não perturbe continua bloqueando os sons. Para reverter, desligue **Tocar no silencioso e na vibração** em Configurações → Áudio.

**Testar saída de áudio** reproduz três notas por AudioTrack e informa a saída identificada pelo Android e a porcentagem que avançou no leitor. A porcentagem não mede o volume nem confirma que o som foi ouvido. Se aparecer USB ou Bluetooth, confira a saída de mídia escolhida pelo Android. Se só ouvir essas notas, ligue **Usar áudio direto** para os efeitos. Esse modo e o modo de compatibilidade são alternativos. As escolhas de saída não são exportadas.

Em **Configurações → Áudio**, controle o volume, a abertura e os efeitos gerais. Toque no nome de um dos nove sons para ouvi-lo no estilo Futurista, Minimalista ou Frutiger Aero. A prévia da abertura funciona mesmo com a abertura automática desligada, desde que os efeitos estejam ativos. O volume inicial é 35%. Use as teclas de volume para ajustar a mídia e toque em **Testar som**. O app mostra se o Android aceitou a reprodução, se a mídia ou os efeitos estão zerados, ou se um modo silencioso bloqueia o teste. A saída pode estar em fones ou Bluetooth.

O app respeita silencioso e vibração por padrão. Para ouvir a mídia nesses dois modos, ative **Tocar no silencioso e na vibração**. Não perturbe continua valendo. Se o teste iniciar sem som, marque **Modo de compatibilidade** e repita para usar MediaPlayer. Essas duas opções ficam no celular, fora do backup. Nenhuma opção aumenta o volume do Android automaticamente.

Em **Configurações → Personalização**, escolha **Vermelho Pichau**. Se já definiu outro destaque, toque em **Cor padrão** para restaurar o destaque vermelho. Trocar o tema preserva a iluminação do V60.

A abertura, os avisos de conexão e desconexão, as abas, os cliques e as seleções têm sons curtos. Aplicar indica o início da operação. Sucesso em uma gravação RGB exige retorno válido do V60. Falhas de USB ou de permissão têm sinal próprio. O app não sonoriza digitação e não precisa de microfone.

## Cenas RGB

Abra **Perfis**. Toque no nome ou na miniatura para carregar a prévia. A estrela adiciona ou remove uma favorita. **Duplicar** salva uma cópia editável com nome exclusivo e abre Teclado. Volte a Perfis para atualizar a cópia. **Meus perfis** reúne os arquivos locais. Com um V60 verificado, **Aplicar** em cada cena grava diretamente na memória do teclado. Não desligue o hub até terminar.

Aurora, Oceano e Pôr do sol (Sunset) mantêm as cores por tecla. Galaxy combina estrelas e violeta. Forest usa um degradê de verde. Essas tabelas são fixas, como Cyberpunk, Frutiger Aero e Gamer. O brilho é incorporado ao RGB. Lava usa Maré, Ice usa Chuva, Purple Dream usa Respiração e Electric Blue usa Meteoro. Esses efeitos usam uma cor e o movimento do próprio V60. Onda do oceano (Ocean), Neon, Rainbow, AMOLED e Minimalista foram mantidos. O Giro de Rainbow é sempre multicolorido.

O backup completo v2 guarda áudio e favoritas. A leitura aceita backups v1 com valores padrão para as opções novas. Perfis individuais mantêm o formato anterior.

## Usar o V60

1. Conecte um único V60 por OTG ou hub e saia da demonstração. Toque em **Conectar**. Aceite a permissão se o Android pedir.
2. Espere o ponto verde e **Desconectar**. O app precisa ler firmware e modo nesta conexão. O ponto cinza indica que a sessão ainda não foi verificada.
3. Abra **Teclado → Iluminação**. Para o primeiro teste escolha Luz fixa, desative Multicolorido e ajuste a cor e o brilho. A velocidade aparece nos efeitos compatíveis.
4. **Aplicar** grava na memória do V60 em um toque. Aguarde o retorno antes de retirar o cabo. Confira a luz e a digitação. A confirmação eletrônica dos ajustes não mede os LEDs.
5. **Desconectar** encerra a sessão no app e bloqueia novas gravações. A permissão do Android pode continuar válida. Remover o teclado também encerra a sessão.

A barra lateral reúne Início, Teclado, Mouse, Perfis, Laboratório e Configurações. A prévia reage aos controles sem emitir gravações. Use **Configurações → Avançado** para testes USB, acesso exclusivo e exportação do diagnóstico. Veja o [protocolo](docs/USB_PROTOCOL.md) e o [checkpoint](PROGRESS.md).

## Bateria do mouse

O indicador aparece exclusivamente na aba **Mouse**, para o mouse selecionado. Requer Android 12 ou superior e uma entrada que informe a carga ao Android. A leitura ocorre ao abrir a tela ou retomar o aplicativo, a cada minuto enquanto a tela estiver ativa e ao tocar em **Atualizar**. O Android pode fornecer dados em cache. Com até 20% de carga, o app destaca o nível baixo, exceto durante carregamento ou carga completa.

Se aparecer **Indisponível** com o receptor USB, tente parear o mouse pelo Bluetooth nas configurações do Android e selecione a nova entrada. Nem todo periférico transmite bateria, mesmo em Bluetooth. O app não faz pareamento, não pede novas permissões e não armazena histórico de carga.

## Menu Mouse e formatos de luz

Na barra de navegação, toque no ícone de mouse entre Teclado e Perfis. A aba **Mouse** mostra os dados disponíveis, inclusive VID/PID e números de entrada Android e USB. Se houver mais de um mouse, escolha a entrada pelo número. Um traço indica informação ausente ou associação incerta. A captura só começa quando você inicia o teste no Peripheral Lab. **Testar mouse** abre a atividade e **Calibrar DPI** abre a régua. A meta de DPI serve para comparação.

Em **Teclado → Por tecla → Formatos**, escolha Coração, Contorno (coração vazado), Estrela, Raio, Losango, Seta, X ou Moldura. A miniatura mostra a seleção completa. Mova o formato para a esquerda ou direita e ajuste a seleção tocando nas teclas maiores. A moldura acompanha as bordas e fica fixa.

Escolha uma cor e toque em **Pintar na prévia**, ou defina também a cor final e toque em **Prévia de gradiente estático**. Para iluminar só a figura, marque **Apagar as outras teclas** antes de pintar. Deixe a opção desligada para preservar as cores restantes do desenho local. Confira o resultado na prévia grande. Use **Aplicar** apenas quando quiser alterar o V60. Em Perfis você pode salvar o resultado pintado.

## Efeitos em português

Em **Teclado → Iluminação**, escolha um efeito para ver como a luz se movimenta. **Giro (Spin)** tem a opção **Giro de uma cor • só na prévia**. Escolha a cor pelo círculo, controles RGB ou código HEX. A simulação pode ser salva em um perfil. O Spin físico do V60 é multicolorido. Para projetar um quadro parado no teclado, toque em **Pausar e escolher posição**, ajuste o ângulo e escolha **Preparar quadro fixo**. Confira a prévia de Cor por tecla antes de tocar em **Aplicar**. A conversão substitui o rascunho local. Salve o perfil animado antes se quiser manter os dois. Para uma única cor em movimento no V60, selecione onda horizontal ou vertical na mesma cor e toque em Aplicar. Nenhuma das ondas faz rotação.

## Central e Peripheral Lab

Em **Início → Dispositivos e testes**, selecione o dispositivo pelo nome e número. Cada cartão mostra o que o Android informa. O produto pode ser o receptor. O app mantém as contagens USB e Android separadas porque um único aparelho pode gerar várias entradas ou ficar oculto no USB Host. Se dois receptores forem indistinguíveis, escolha a entrada Android pelo número. O nome do usuário para um modelo não substitui os descritores.

**Testar mouse e DPI → Atividade → Capturar mouse** oculta o ponteiro por até dois minutos. Pressione os botões, role e mova o mouse. O desenho genérico exibe os botões expostos pelo sistema. A seta mostra a direção e o gráfico mostra o deslocamento em janelas de 20 ms durante dois segundos. A trajetória usa até 256 amostras. Para encerrar use Esc, Voltar ou toque em Parar. Perda de foco cancela a captura. Se o Android recusar, escolha **Teste em tela**. Esse modo conta pixels e está sujeito às bordas e à velocidade do cursor.

CPS conta pressões de todos os botões no último segundo. Pares no mesmo botão em até 80 ms podem ser intencionais. Uma pausa de 80 a 499 ms após movimento rápido também pode ser voluntária. A taxa de eventos e as amostras agrupadas medem a entrega pelo Android. Esses números não determinam defeito ou polling físico.

No teclado, abra **Testar teclas**, toque na combinação alvo e mantenha as teclas pressionadas juntas. Confira ausentes, extras, pico e total. Teste também em outro app se o sistema reservar uma tecla. Os contadores e gráficos ficam no teste, sem histórico de digitação ou movimento.

## Mouse e DPI

Em **Calibrar DPI**, marque uma distância no mousepad, por exemplo 10 cm. Informe a distância de 1 a 200 cm e toque em **Medir DPI**. Espere o ponteiro sumir. Mova até a segunda marca sem levantar nem girar o mouse. Clique com o botão esquerdo ou toque em **Concluir**. Repita pelo menos três vezes. A estimativa usa até cinco medições e mostra uma margem indicativa que combina variação e uma hipótese de ±1 mm na régua. Não cobre todos os erros do Android, da superfície ou do sensor.

Para comparar os níveis, em **Mouse → Calibrar DPI** escolha uma meta como 400 ou 3200. Meça três vezes no mesmo nível. Se houver botão de DPI no mouse, mude fisicamente o nível entre séries e toque em **Novo nível**. Mantenha a mesma distância. O app compara apenas séries de três a cinco medições e avisa quando a margem deixa a escolha ambígua. Os números dos testes representam a ordem das medições. Volte ao ajuste desejado no próprio mouse e confira com a régua. A comparação é descartada ao mudar a distância ou sair do laboratório.

A meta de DPI é uma referência local. O app não lê nem grava a configuração interna do M348. Se houver um botão DPI no mouse, alterne o nível e meça novamente. O atalho do Android abre os ajustes do sistema, onde você pode procurar a velocidade do ponteiro. Ela só muda o cursor. Nenhum comando USB é enviado ao mouse ou dongle.

## Perfis, editor e backup

**Perfis** carrega 17 cenas prontas e permite salvar, editar, duplicar, renomear, excluir e transferir perfis individuais. Aplicar em um perfil salvo grava diretamente no V60 verificado. Em **Teclado** selecione uma região ou teclas, defina as duas cores e escolha **Prévia de gradiente estático**. O modo 16 usa a tabela existente do V60. Não há escrita contínua por quadro.

Em **Configurações**, personalize tema, destaque, gradiente, opacidade, reflexos de vidro e intensidade das transições. O contraste pode ajustar a cor. O backup completo em JSON inclui perfis, rascunho RGB, aparência, idioma, escala, demonstração e metas locais de DPI. O limite é 1 MiB com até 512 perfis e 512 metas. Restauração substitui dados locais após validação e confirmação e reinicia a tela. Não inclui logs, credenciais, permissões ou autorização de acesso exclusivo. Guarde uma cópia do estado anterior.

## Escolher uma cor por código HEX

Em **Teclado → Iluminação**, escolha Luz fixa e desligue Multicolorido. Toque na amostra de cor ou no lápis ao lado do código. Digite ou cole `#8938DF` ou `#FF8938DF` e toque em **Usar cor**. O campo também aceita letras minúsculas e códigos sem #. No padrão Android `#AARRGGBB`, os dois primeiros dígitos são a opacidade. O V60 usa só RGB e o ajuste de brilho continua separado.

Em **Teclado**, selecione as teclas, escolha a cor do mesmo jeito e toque em **Pintar na prévia**. A edição é local. Para gravar, use **Aplicar** após a leitura do V60.

## Conexão e uso pelo celular

**Configurações** exibe o estado do Shizuku em tempo real, inclusive se o serviço foi iniciado por ADB ou root e se o app tem autorização. A consulta é opcional. Para comunicar com um periférico, o app usa USB Host ou a API de iluminação do Android. Nenhum modo exige root.

Para teclados externos que anunciam apenas controle de brilho na API Android, use Luz fixa, Apagado ou Respiração. A velocidade da respiração vem do rascunho. O app preserva a cor física, inclusive fileiras Rainbow fixas. A função depende de o Android expor o controle. Veja os guias em **Configurações → Catálogo de compatibilidade**.

O app usa USB Host, sem root ou Shizuku. Conectar tenta a reserva normal. Se ela for recusada antes de enviar dados e o descritor for compatível, o app pode soltar temporariamente o driver da interface 2 e repetir a leitura. Desative essa opção em **Configurações → Avançado** antes de conectar, se preferir. As interfaces de digitação ficam fora da reserva. Se falhar, exporte o diagnóstico antes de reconectar. Veja a [análise do programa da Pichau](docs/PICHAU_V60.md).

Baixe e compartilhe o único APK de cada versão em [GitHub Releases](https://github.com/Hotline404x/OpenAurum-Android/releases). A 0.8.7 beta 1 usa assinatura temporária. A publicação regular exige assinatura permanente. Se o Android bloquear a atualização por conflito de assinatura, primeiro exporte um backup em **Configurações → Backup**. Depois, remova o app com a assinatura antiga, instale o novo APK e importe o JSON. Se você usava a edição paralela, instale a nova e confira a importação antes de remover a antiga.

Em Configurações, ligue Demonstração para explorar o app sem enviar comandos. A prévia é uma aproximação local. Em Iluminação escolha o modo e ajuste a cor, o brilho e a velocidade conforme disponíveis. Em Teclado, deslize horizontalmente, selecione teclas e pinte a prévia. As duas partes do Enter ISO compartilham a mesma cor. Em Perfis, crie um perfil pelo nome ou carregue, edite e salve com o mesmo nome. A importação carrega um rascunho e a exportação grava a prévia atual em JSON.

Android 8 ou superior, SDK alvo 35. O Android pode ocultar dispositivos HID ou reservar interfaces. No emulador Android 17 o workflow confere a abertura e percorre o menu sem periféricos. Repita o teste físico no celular.

## Publicar pré-lançamentos

Envie uma tag no formato `vX.Y.Z-beta.N` com `versionName = "X.Y.Z"`. O Actions executa os testes, verifica a abertura no Android 17 e publica um único APK com a marca de pré-lançamento. O processo usa os mesmos segredos permanentes das versões estáveis. As betas continuam na página de Releases.

## Publicar releases assinadas

Crie uma chave de assinatura de aplicativo em um ambiente seguro, faça cópia de segurança e guarde sua senha. O mesmo arquivo e alias devem ser usados em todas as versões. Perder ou trocar a chave impede atualizações normais.

No navegador do celular, abra o repositório e vá a **Settings → Secrets and variables → Actions → New repository secret**. Cadastre os quatro segredos abaixo.

- AURUM_KEYSTORE_BASE64 contém a keystore JKS ou PKCS12 em Base64.
- AURUM_STORE_PASSWORD contém a senha da keystore.
- AURUM_KEY_ALIAS contém o alias da chave.
- AURUM_KEY_PASSWORD contém a senha da chave.

É necessário obter esses valores em um gerenciador de keystores confiável. Sem computador, pode-se usar Termux com Java instalado para criar a keystore e gerar o Base64. Guarde os arquivos fora do repositório e não envie senhas em mensagens. Após revisar e mesclar o PR, atualize versionName, versionCode e CHANGELOG, crie uma tag no formato `vX.Y.Z`. O workflow valida o Android 17, assina e publica um único APK como lançamento estável. Depois da primeira versão com chave permanente, o workflow confere também o certificado e o versionCode da versão anterior, incluindo betas assinadas.

## Desenvolvimento

Use JDK 17, Android SDK 35 e execute ./gradlew testDebugUnitTest assembleOptimized. A interface fica em MainActivity.kt, o acesso USB em UsbController.kt, o protocolo em Protocol.kt, e os testes em app/src/test. Consulte [AGENTS.md](AGENTS.md), [ROADMAP.md](ROADMAP.md), [PROGRESS.md](PROGRESS.md) e [CHANGELOG.md](CHANGELOG.md) antes de continuar.

## Licença

GPL-3.0, conforme o repositório original. O protocolo e a documentação foram adaptados de its-danilo/OpenAurum, revisão 5d6a43f9840c139a7e28599c8043260920f754dd. Este projeto não é afiliado à Pichau.

Para criar a keystore pelo Termux, instale o OpenJDK no próprio Termux e execute os comandos abaixo. O primeiro solicita as senhas de forma interativa. Escolha senhas fortes e guarde-as juntamente com o arquivo. O segundo gera um arquivo de texto Base64 que contém material privado. Copie seu conteúdo somente para o segredo correspondente e apague a cópia temporária quando terminar.

```sh
pkg install openjdk-17
keytool -genkeypair -v -keystore openaurum-release.jks -storetype JKS -alias openaurum -keyalg RSA -keysize 3072 -validity 10000
base64 -w 0 openaurum-release.jks > openaurum-keystore-base64.txt
```

Use openaurum como AURUM_KEY_ALIAS e as senhas escolhidas nos outros segredos. Confira se a versão do OpenJDK disponível no Termux possui esse nome de pacote. Guarde uma cópia segura da keystore fora do celular antes de publicar qualquer versão.

## Teclados e hubs

Em Configurações, use Escala da interface. Desative Automática para ajustar de 70% a 130%. Solte o controle para salvar. Em paisagem, a navegação fica à esquerda e há dois painéis com rolagem independente quando a largura útil permite.

Em Configurações → Avançado, confira USB e Entradas do Android. O mesmo aparelho pode constar nas duas listas. Nome, fabricante e VID/PID dependem dos dados do sistema. A tecnologia de membrana não é inferida. Em Início → Teste rápido, toque em Testar teclas aqui ou abra Laboratório para selecionar o teclado físico. A tecla pisca ao pressionar e fica marcada enquanto estiver abaixada. O app não registra a digitação. Teclados genéricos ficam restritos à identificação e ao teste.

Repita o teste com cada hub. Comece pelo teclado, adicione o mouse e os demais periféricos e desconecte um de cada vez. Verifique F1–F12, Shift+A, setas e numérico. Troque de app e volte para conferir que os destaques foram apagados. Se vários dispositivos sumirem, verifique a alimentação e o cabo e teste o teclado direto no OTG. O Android pode ocultar HIDs ou reservar teclas. A compatibilidade física ainda precisa de validação.

O SEMICO 1A2C:6004 do usuário usa o desenho ABNT2 100%. O Aurum 36AE:FE9C usa o de 60%. Com mais de um teclado, selecione a entrada no teste em tela cheia. Para modelos desconhecidos, escolha o desenho manualmente. O tamanho é uma referência visual. Toque na tela para simular o piscar. Para testar teclas físicas, ative o teste. A tecla Fn pode ser tratada internamente pelo teclado.

Em Iluminação, desative Multicolorido e toque ou arraste dentro do círculo. A distância ao centro controla a saturação. A amostra, os valores RGB e a prévia local acompanham o gesto. Solte para salvar a cor no rascunho. Em Teclado, o mesmo gesto escolhe a tinta para pintar as teclas selecionadas. Aplicar continua sendo uma ação separada.

## Abertura e movimento em 0.3.3

O Android recebe a orientação sensorLandscape desde a janela inicial. O celular pode virar entre os dois lados horizontais. Multijanela, tablets e políticas do fabricante podem alterar a orientação. O layout estreito permanece disponível nesses casos. A abertura com o ícone do app desaparece sobre o painel já montado, sem espera adicional. A escala de 70% a 130% e o modo automático continuam em Configurações.

Um brilho lateral verde-água indica entrada de periférico, laranja indica remoção e violeta indica troca simultânea na lista. A opção do Android para remover animações desativa a abertura animada e os pulsos. A prévia de iluminação fica estática nesse modo. A comunicação com o teclado continua igual.

Para conferir a fluidez, abra Iluminação em modo demonstração, escolha Luz fixa sem Multicolorido e faça círculos rápidos e movimentos verticais. Verifique se o marcador acompanha o dedo, se a cor final permanece após soltar e se a rolagem continua funcionando fora do disco. Repita em Teclado. Teste a abertura com o aparelho inicialmente na vertical, alterne abas e repita com animações desativadas.

## Desempenho em 0.3.4

O APK de teste distribuído usa a variante optimized, com R8, depuração desativada e assinatura de diagnóstico. A compilação local mantém o certificado local anterior. O APK do Actions usa outra chave. Para reproduzir os testes e a compilação, use `./gradlew testDebugUnitTest testOptimizedUnitTest assembleOptimized`. O arquivo fica em `app/build/outputs/apk/optimized/app-optimized.apk`.

A troca de abas mostra a nova página imediatamente e usa uma translação curta, sem desenhar a anterior em paralelo. Durante o arraste, as cores do V60 e as legendas ficam em camadas separadas. O disco, o marcador e os valores dos canais também evitam trabalho repetido de layout. Ao soltar, os controles Material continuam disponíveis para ajustes individuais.

Compare com a 0.3.3 no mesmo aparelho e com a mesma escala. Arraste em círculos em Luz fixa, teste cada controle RGB depois de soltar, alterne rapidamente entre Início, Iluminação, Teclado e Configurações e confira a seleção de teclas após deslizar horizontalmente. O tamanho do APK não mede o tempo de quadro.

## Testes controlados do V60

Saia da demonstração, toque em Conectar e abra Configurações → Avançado → **Testes do Aurum V60**. InputDevice mostra a identificação como teclado. UsbManager deve informar exatamente um V60. Verifique permissão, abertura da conexão, interface 2 e leitura de firmware e modo. Cada teste abre e fecha sua sessão. Uma falha em qualquer passo é motivo para guardar o registro antes de tentar escrever.

Se as leituras funcionarem, escolha Vermelho, confirme uma vez e observe os LEDs. Responda à pergunta de confirmação visual na área avançada. Verde, azul, branco e respiração vermelha estão disponíveis separadamente. Cada gravação altera a memória persistente do teclado. Os testes não substituem o perfil local. Para reaplicar seu perfil, carregue-o e toque em Aplicar.

Em Configurações → Avançado → Diagnóstico, escolha copiar, compartilhar, TXT ou JSON. Exporte antes de sair ou limpar. Se o teclado sumir, teste a leitura diretamente no OTG e depois com o hub e os outros periféricos. Anote qual relatório corresponde a cada montagem. O usuário confirmou o RGB na versão anterior. Repita a verificação após a atualização e teste os dois hubs separadamente.
