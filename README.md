# OpenAurum Android

Versão 0.4.3 • Aplicativo experimental em Kotlin, Jetpack Compose e Material 3 para o Pichau Aurum V60. Adaptação do [OpenAurum de its-danilo](https://github.com/its-danilo/openaurum), GPL-3.0.

## Bateria dos periféricos

Em **Início**, selecione o teclado ou o mouse na central. O indicador também aparece na aba **Mouse**. Requer Android 12 ou superior e uma entrada que informe a carga ao Android. A leitura ocorre ao abrir a tela ou retomar o aplicativo, a cada minuto enquanto a tela estiver ativa e ao tocar em **Atualizar**. O Android pode fornecer dados em cache. Com até 20% de carga, o app destaca o nível baixo, exceto durante carregamento ou carga completa.

Se aparecer **Indisponível** com o receptor USB, tente parear o mouse pelo Bluetooth nas configurações do Android e selecione a nova entrada. Nem todo periférico transmite bateria, mesmo em Bluetooth. O app não faz pareamento, não pede novas permissões e não armazena histórico de carga.

## Menu Mouse e formatos de luz

Na barra de navegação, toque no ícone de mouse entre Teclado e Perfis. A aba **Mouse** mostra os dados disponíveis, inclusive VID/PID e números de entrada Android e USB. Se houver mais de um mouse, escolha a entrada pelo número. Um traço indica informação ausente ou associação incerta. A captura só começa quando você inicia o teste no Peripheral Lab. **Testar mouse** abre a atividade e **Calibrar DPI** abre a régua. A meta de DPI serve para comparação.

Em **Teclado → Formatos**, escolha Coração, Contorno (coração vazado), Estrela, Raio, Losango, Seta, X ou Moldura. A miniatura mostra a seleção completa. Mova o formato para a esquerda ou direita e ajuste a seleção tocando nas teclas maiores. A moldura acompanha as bordas e fica fixa.

Escolha uma cor e toque em **Pintar na prévia**, ou defina também a cor final e toque em **Prévia de gradiente estático**. Para iluminar só a figura, marque **Apagar as outras teclas** antes de pintar. Deixe a opção desligada para preservar as cores restantes do desenho local. Confira o resultado na prévia grande. Use **Aplicar no teclado** e confirme a gravação apenas quando quiser alterar o V60. Em Perfis você pode salvar o resultado pintado.

## Efeitos em português

Em **Iluminação**, escolha um efeito para ver como a luz se movimenta. **Giro (Spin)** tem a opção **Giro de uma cor • só na prévia**. Escolha a cor pelo círculo, controles RGB ou código HEX. A simulação pode ser salva em um perfil. O Spin físico do V60 é multicolorido. Para projetar um quadro parado no teclado, toque em **Pausar e escolher posição**, ajuste o ângulo e escolha **Preparar quadro fixo**. Confira a prévia de Cor por tecla antes de confirmar **Aplicar no teclado**. A conversão substitui o rascunho local. Salve o perfil animado antes se quiser manter os dois. Para uma única cor em movimento no V60, selecione onda horizontal ou vertical na mesma cor e confirme separadamente. Nenhuma das ondas faz rotação.

## Central e Peripheral Lab

Em **Início**, selecione o dispositivo pelo nome e número. Cada cartão mostra o que o Android informa. O produto pode ser o receptor. O app mantém as contagens USB e Android separadas porque um único aparelho pode gerar várias entradas ou ficar oculto no USB Host. Se dois receptores forem indistinguíveis, escolha a entrada Android pelo número. O nome do usuário para um modelo não substitui os descritores.

**Testar mouse e DPI → Atividade → Capturar mouse** oculta o ponteiro por até dois minutos. Pressione os botões, role e mova o mouse. O desenho genérico exibe os botões expostos pelo sistema. A seta mostra a direção e o gráfico mostra o deslocamento em janelas de 20 ms durante dois segundos. A trajetória usa até 256 amostras. Para encerrar use Esc, Voltar ou toque em Parar. Perda de foco cancela a captura. Se o Android recusar, escolha **Teste em tela**. Esse modo conta pixels e está sujeito às bordas e à velocidade do cursor.

CPS conta pressões de todos os botões no último segundo. Pares no mesmo botão em até 80 ms podem ser intencionais. Uma pausa de 80 a 499 ms após movimento rápido também pode ser voluntária. A taxa de eventos e as amostras agrupadas medem a entrega pelo Android. Esses números não determinam defeito ou polling físico.

No teclado, abra **Testar teclas**, toque na combinação alvo e mantenha as teclas pressionadas juntas. Confira ausentes, extras, pico e total. Teste também em outro app se o sistema reservar uma tecla. Os contadores e gráficos ficam no teste, sem histórico de digitação ou movimento.

## Mouse e DPI

Em **Calibrar DPI**, marque uma distância no mousepad, por exemplo 10 cm. Informe a distância de 1 a 200 cm e toque em **Medir DPI**. Espere o ponteiro sumir. Mova até a segunda marca sem levantar nem girar o mouse. Clique com o botão esquerdo ou toque em **Concluir**. Repita pelo menos três vezes. A estimativa usa até cinco medições e mostra uma margem indicativa que combina variação e uma hipótese de ±1 mm na régua. Não cobre todos os erros do Android, da superfície ou do sensor.

Para comparar os níveis, em **Mouse → Calibrar DPI** escolha uma meta como 400 ou 3200. Meça três vezes no mesmo nível. Se houver botão de DPI no mouse, mude fisicamente o nível entre séries e toque em **Novo nível**. Mantenha a mesma distância. O app compara apenas séries de três a cinco medições e avisa quando a margem deixa a escolha ambígua. Os números dos testes representam a ordem das medições. Volte ao ajuste desejado no próprio mouse e confira com a régua. A comparação é descartada ao mudar a distância ou sair do laboratório.

A meta de DPI é uma referência local. O app não lê nem grava a configuração interna do M348. Se houver um botão DPI no mouse, alterne o nível e meça novamente. O atalho do Android abre os ajustes do sistema, onde você pode procurar a velocidade do ponteiro. Ela só muda o cursor. Nenhum comando USB é enviado ao mouse ou dongle.

## Perfis, editor e backup

**Perfis** carrega oito cenas prontas e permite salvar, editar, duplicar, renomear, excluir e transferir perfis individuais. O botão Aplicar no V60 exige a confirmação de gravação. Em **Teclado** selecione uma região ou teclas, defina as duas cores e escolha **Prévia de gradiente estático**. O modo 16 usa a tabela existente do V60. Não há escrita contínua por quadro.

Em **Configurações**, personalize tema, destaque, gradiente, opacidade, reflexos de vidro e intensidade das transições. O contraste pode ajustar a cor. O backup completo em JSON inclui perfis, rascunho RGB, aparência, idioma, escala, demonstração e metas locais de DPI. O limite é 1 MiB com até 512 perfis e 512 metas. Restauração substitui dados locais após validação e confirmação e reinicia a tela. Não inclui logs, credenciais, permissões ou autorização de acesso exclusivo. Guarde uma cópia do estado anterior.

## Escolher uma cor por código HEX

Em **Iluminação**, escolha Luz fixa e desligue Multicolorido. Toque na amostra de cor ou no lápis ao lado do código. Digite ou cole `#8938DF` ou `#FF8938DF` e toque em **Usar cor**. O campo também aceita letras minúsculas e códigos sem #. No padrão Android `#AARRGGBB`, os dois primeiros dígitos são a opacidade. O V60 usa só RGB e o ajuste de brilho continua separado.

Em **Teclado**, selecione as teclas, escolha a cor do mesmo jeito e toque em **Pintar na prévia**. A edição é local. Para gravar, use **Aplicar no teclado** após a leitura do V60.

## Interface 2 ocupada no V60

Em Iluminação, desligue Demonstração, autorize o USB e escolha **Testar conexão • somente leitura**. Se o Android recusar a reserva normal da interface 2 e a configuração for compatível, o app oferece o acesso exclusivo. Toque em **Testar só leitura**. Se fechar a janela, use **Testar acesso exclusivo • somente leitura** para abrir de novo. Não é preciso abrir o Shizuku.

**Aplicar** fica disponível após uma leitura bem-sucedida de firmware e modo nesta conexão. A tentativa exclusiva anterior continua visível se você repetir o teste normal. O resultado também está no TXT. Veja a [análise estática do software oficial](docs/PICHAU_V60.md).

O Android poderá soltar o driver da interface 2 temporariamente. Não toque em Aplicar se o teste falhar. Exporte o TXT em Configurações → Diagnóstico antes de fechar. Se necessário, desconecte e reconecte o V60. A autorização adicional vale apenas para a conexão atual. Para revogar antes, toque em **Desativar acesso exclusivo**.

Depois de ler firmware e modo, teste Vermelho uma vez em Configurações → Testes do Aurum V60. Confirme a gravação e observe os LEDs e a digitação. A leitura da memória não comprova a cor dos LEDs.

## Atualização 0.3.7

A versão 0.3.6 podia fechar antes da primeira tela ao criar o diagnóstico. Instale a correção da mesma origem e com a mesma assinatura por cima da anterior. Se o Android recusar a atualização, preserve a instalação e os dados. Abra primeiro sem o hub e confira os perfis. Depois conecte o V60 e teste apenas a leitura. No GitHub Actions, o trabalho startup-android-17 verifica a abertura do APK otimizado em um emulador sem periféricos.

## Uso pelo celular

Na aba Actions do GitHub, abra uma execução verde de Android build, baixe o artefato OpenAurum-Android-0.4.3-optimized e extraia o APK. O GitHub pode exigir login. O artefato expira em 30 dias. O APK da sessão usa a chave local de diagnóstico. Os runners geram outras chaves de debug. Uma instalação assinada com outra chave não aceita atualização direta. Exporte seus perfis antes de mudar de assinatura.

Em Início, ligue Demonstração para explorar o app sem enviar comandos. A prévia é uma aproximação local. Em Iluminação escolha o modo e ajuste a cor, o brilho e a velocidade conforme disponíveis. Em Teclado, deslize horizontalmente, selecione teclas e pinte a prévia. As duas partes do Enter ISO compartilham a mesma cor. Em Perfis, crie um perfil pelo nome ou carregue, edite e salve com o mesmo nome. A importação carrega um rascunho e a exportação grava a prévia atual em JSON.

## Primeiro teste USB

1. Desative Demonstração. Conecte o V60 por OTG, abra Início e toque em Procurar novamente. Confira 36AE:FE9C.
2. No topo de Iluminação, toque em **Autorizar USB e testar V60** e aceite no Android. Se já autorizou, toque em **Testar conexão • somente leitura**. Espere o firmware e o modo. Se falhar, envie o diagnóstico antes de gravar.
3. Escolha Luz fixa em Iluminação, desative Multicolorido, defina verde e brilho máximo e confirme Aplicar no teclado. A gravação é persistente. Verifique a luz e teste a digitação em outro aplicativo.
4. Em Configurações, copie ou compartilhe o relatório, ou salve em TXT ou JSON. Ele inclui modelos, interfaces, endpoints e pacotes de configuração. Revise antes de enviar.
5. Desconecte e reconecte. Anote a versão do Android e se a permissão voltou a ser solicitada.

Android 8 ou superior, SDK alvo 35. Instalação do MVP anterior confirmada pelo usuário. A fase 2 ainda precisa de validação física, inclusive no Android 17. O Android pode ocultar dispositivos HID ou reservar interfaces. O app só usa USB Host sem root e tenta primeiro a reserva normal. Apenas a interface 2 do V60 admite o teste opcional descrito acima. Consulte [protocolo](docs/USB_PROTOCOL.md) e [progresso](PROGRESS.md).

## Publicar releases assinadas

Crie uma chave de assinatura de aplicativo em um ambiente seguro, faça cópia de segurança e guarde sua senha. O mesmo arquivo e alias devem ser usados em todas as versões. Perder ou trocar a chave impede atualizações normais.

No navegador do celular, abra o repositório e vá a **Settings → Secrets and variables → Actions → New repository secret**. Cadastre os quatro segredos abaixo.

- AURUM_KEYSTORE_BASE64 contém a keystore JKS ou PKCS12 em Base64.
- AURUM_STORE_PASSWORD contém a senha da keystore.
- AURUM_KEY_ALIAS contém o alias da chave.
- AURUM_KEY_PASSWORD contém a senha da chave.

É necessário obter esses valores em um gerenciador de keystores confiável. Sem computador, pode-se usar Termux com Java instalado para criar a keystore e gerar o Base64. Guarde os arquivos fora do repositório e não envie senhas em mensagens. Após revisar e mesclar o PR, atualize versionName, versionCode e CHANGELOG, crie uma tag correspondente como v0.4.3 e envie-a. O workflow testa, assina, verifica a assinatura e cria uma Release com o changelog. Sem os segredos a publicação falha.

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

Em Início, confira USB e Entradas do Android. O mesmo aparelho pode constar nas duas listas. Nome, fabricante e VID/PID dependem dos dados do sistema. A tecnologia de membrana não é inferida. Em Início, toque em Testar teclas aqui ou abra Teste em tela cheia para selecionar o teclado físico. A tecla pisca ao pressionar e fica marcada enquanto estiver abaixada. O app não registra a digitação. Teclados genéricos ficam restritos à identificação e ao teste.

Repita o teste com cada hub. Comece pelo teclado, adicione o mouse e os demais periféricos e desconecte um de cada vez. Verifique F1–F12, Shift+A, setas e numérico. Troque de app e volte para conferir que os destaques foram apagados. Se vários dispositivos sumirem, verifique a alimentação e o cabo e teste o teclado direto no OTG. O Android pode ocultar HIDs ou reservar teclas. A compatibilidade física ainda precisa de validação.

O workflow da criação da branch codex/battery prepara a prévia v0.4.3-beta.1 em Releases com APK otimizado e SHA-256. A chave temporária do runner difere da assinatura da sessão. A publicação de produção continua dependente dos quatro segredos.

O SEMICO 1A2C:6004 do usuário usa o desenho ABNT2 100%. O Aurum 36AE:FE9C usa o de 60%. Com mais de um teclado, selecione a entrada no teste em tela cheia. Para modelos desconhecidos, escolha o desenho manualmente. O tamanho é uma referência visual. Toque na tela para simular o piscar. Para testar teclas físicas, ative o teste. A tecla Fn pode ser tratada internamente pelo teclado.

Em Iluminação, desative Multicolorido e toque ou arraste dentro do círculo. A distância ao centro controla a saturação. A amostra, os valores RGB e a prévia local acompanham o gesto. Solte para salvar a cor no rascunho. Em Teclado, o mesmo gesto escolhe a tinta para pintar as teclas selecionadas. Aplicar no teclado continua sendo uma ação separada.

## Abertura e movimento em 0.3.3

O Android recebe a orientação sensorLandscape desde a janela inicial. O celular pode virar entre os dois lados horizontais. Multijanela, tablets e políticas do fabricante podem alterar a orientação. O layout estreito permanece disponível nesses casos. A abertura com o ícone do app desaparece sobre o painel já montado, sem espera adicional. A escala de 70% a 130% e o modo automático continuam em Configurações.

Um brilho lateral verde-água indica entrada de periférico, laranja indica remoção e violeta indica troca simultânea na lista. A opção do Android para remover animações desativa a abertura animada e os pulsos. A prévia de iluminação fica estática nesse modo. A comunicação com o teclado continua igual.

Para conferir a fluidez, abra Iluminação em modo demonstração, escolha Luz fixa sem Multicolorido e faça círculos rápidos e movimentos verticais. Verifique se o marcador acompanha o dedo, se a cor final permanece após soltar e se a rolagem continua funcionando fora do disco. Repita em Teclado. Teste a abertura com o aparelho inicialmente na vertical, alterne abas e repita com animações desativadas.

## Desempenho em 0.3.4

O APK de teste distribuído usa a variante optimized, com R8, depuração desativada e assinatura de diagnóstico. A compilação local mantém o certificado local anterior. O APK do Actions usa outra chave. Para reproduzir os testes e a compilação, use `./gradlew testDebugUnitTest testOptimizedUnitTest assembleOptimized`. O arquivo fica em `app/build/outputs/apk/optimized/app-optimized.apk`.

A troca de abas mostra a nova página imediatamente e usa uma translação curta, sem desenhar a anterior em paralelo. Durante o arraste, as cores do V60 e as legendas ficam em camadas separadas. O disco, o marcador e os valores dos canais também evitam trabalho repetido de layout. Ao soltar, os controles Material continuam disponíveis para ajustes individuais.

Compare com a 0.3.3 no mesmo aparelho e com a mesma escala. Arraste em círculos em Luz fixa, teste cada controle RGB depois de soltar, alterne rapidamente entre Início, Iluminação, Teclado e Configurações e confira a seleção de teclas após deslizar horizontalmente. O tamanho do APK não mede o tempo de quadro.

## Diagnóstico do V60

Ver o nome e o VID/PID comprova a enumeração USB. O Android precisa autorizar o aplicativo e disponibilizar a interface 2 para que a iluminação funcione. O teste de conexão só lê informações. Escolher uma cor altera a prévia. Para gravar, use **Aplicar no teclado** no topo de Iluminação ou Teclado e confirme. Depois do eco dos ajustes, o app consulta qual modo o V60 informa como ativo. Essa confirmação não mede a cor dos LEDs.

Se a permissão não aparecer, confira Demonstração, reconecte o teclado e tente o botão de autorização novamente. Se a interface estiver ocupada, não insista em gravações. Salve o TXT de Configurações → Diagnóstico. Se possível, faça um segundo teste somente de leitura com o teclado direto no adaptador OTG. Compare o firmware, o modo e a mensagem de erro.

## Testes controlados do V60

Em Configurações, desative a demonstração, autorize o USB e abra **Testes do Aurum V60**. InputDevice mostra a identificação como teclado. UsbManager deve informar exatamente um V60. Verifique permissão, abertura da conexão, interface 2 e leitura de firmware e modo. Cada teste abre e fecha sua sessão. Uma falha em qualquer passo é motivo para guardar o registro antes de tentar escrever.

Se as leituras funcionarem, escolha Vermelho, confirme uma vez e observe os LEDs. Responda à pergunta de confirmação visual no cartão de conexão. Verde, azul, branco e respiração vermelha estão disponíveis separadamente. Cada gravação altera a memória persistente do teclado. Os testes não substituem o perfil local. Para reaplicar seu perfil, carregue-o e confirme Aplicar no teclado.

Em Configurações → Diagnóstico, escolha copiar, compartilhar, TXT ou JSON. Exporte antes de sair ou limpar. Se o teclado sumir, teste a leitura diretamente no OTG e depois com o hub e os outros periféricos. Anote qual relatório corresponde a cada montagem. O usuário confirmou o RGB na versão anterior. Repita a verificação após a atualização e teste os dois hubs separadamente.
