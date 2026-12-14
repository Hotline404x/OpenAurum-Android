# OpenAurum Android

Aplicativo Android para diagnosticar e configurar a iluminação do teclado Pichau Aurum V60. Esta primeira versão é um MVP de diagnóstico. O protocolo foi adaptado de [OpenAurum, de its-danilo](https://github.com/its-danilo/openaurum), sob GPL-3.0. Consulte [LICENSE](LICENSE), [protocolo](docs/USB_PROTOCOL.md) e [progresso](PROGRESS.md).

## Funcionalidades

- Detecta o VID/PID 36AE:FE9C, pede permissão USB e lista interfaces e endpoints dos dispositivos conectados.
- Lê informações pela interface HID 2 e permite testar cor estática com os comandos documentados no OpenAurum.
- Mostra e compartilha logs, oferece português do Brasil e inglês e acompanha o tema do sistema.

A comunicação no Android, a disponibilidade da interface e a digitação durante o acesso **ainda precisam de teste físico**. O aplicativo não precisa de root ou Shizuku. O SDK alvo é 35 (Android 15), a versão mínima é Android 8 e a compatibilidade com Android 17 precisa de teste. Ele só reivindica a interface 2 e não força sua liberação pelo sistema. Se Android recusar, o log informará isso.

## Instalar e testar

Na aba **Actions** do GitHub, abra uma execução verde de **Android build**, role até **Artifacts** e baixe **OpenAurum-Android-debug**. Descompacte o ZIP no celular, abra o APK e autorize a instalação de aplicativos dessa origem quando solicitado. Artefatos do GitHub podem exigir login e expiram após 30 dias.

1. Conecte o Aurum V60 por um adaptador USB OTG compatível.
2. Abra o app e confirme que ele foi detectado.
3. Toque em **Conceder permissão USB** e aceite a solicitação.
4. Toque em **Ler informações do teclado** e verifique se aparece a versão do firmware no log.
5. Escolha uma cor e toque em **Testar cor estática**. A confirmação alerta que o efeito e a cor serão gravados no teclado.
6. Se algo falhar, toque em **Compartilhar registro** ou **Copiar registro** e envie o texto. O log contém os pacotes USB, sem números de série.

O APK de diagnóstico é assinado com a chave de debug gerada no runner. Cada execução pode usar uma chave diferente, por isso atualizar esse APK pode exigir desinstalação. **Releases** usam uma chave própria persistente, descrita abaixo.

## Publicar releases assinadas

Crie uma chave de assinatura de aplicativo em um ambiente seguro, faça cópia de segurança e guarde sua senha. O mesmo arquivo e alias devem ser usados em todas as versões. Perder ou trocar a chave impede atualizações normais.

No navegador do celular, abra o repositório e vá a **Settings → Secrets and variables → Actions → New repository secret**. Cadastre os quatro segredos abaixo.

- AURUM_KEYSTORE_BASE64 contém a keystore JKS ou PKCS12 em Base64.
- AURUM_STORE_PASSWORD contém a senha da keystore.
- AURUM_KEY_ALIAS contém o alias da chave.
- AURUM_KEY_PASSWORD contém a senha da chave.

É necessário obter esses valores em um gerenciador de keystores confiável. Sem computador, pode-se usar Termux com Java instalado para criar a keystore e gerar o Base64. Guarde os arquivos fora do repositório e não envie senhas em mensagens. Após revisar e mesclar o PR, atualize versionName, versionCode e CHANGELOG, crie uma tag correspondente como v0.1.0 e envie-a. O workflow testa, assina, verifica a assinatura e cria uma Release com notas geradas. Sem os segredos a publicação falha.

## Desenvolvimento

Use JDK 17, Android SDK 35 e execute ./gradlew testDebugUnitTest assembleDebug. A interface fica em MainActivity.kt, o acesso USB em UsbController.kt, o protocolo em Protocol.kt, e os testes em app/src/test. Consulte [AGENTS.md](AGENTS.md), [ROADMAP.md](ROADMAP.md), [PROGRESS.md](PROGRESS.md) e [CHANGELOG.md](CHANGELOG.md) antes de continuar.

## Licença

GPL-3.0, conforme o repositório original. O protocolo e a documentação foram adaptados de its-danilo/OpenAurum, revisão 5d6a43f9840c139a7e28599c8043260920f754dd. Este projeto não é afiliado à Pichau.

Para criar a keystore pelo Termux, instale o OpenJDK no próprio Termux e execute os comandos abaixo. O primeiro solicita as senhas de forma interativa. Escolha senhas fortes e guarde-as juntamente com o arquivo. O segundo gera um arquivo de texto Base64 que contém material privado. Copie seu conteúdo somente para o segredo correspondente e apague a cópia temporária quando terminar.

```sh
pkg install openjdk-17
keytool -genkeypair -v -keystore openaurum-release.jks -storetype JKS -alias openaurum -keyalg RSA -keysize 3072 -validity 10000
base64 -w 0 openaurum-release.jks > openaurum-keystore-base64.txt
```

Use openaurum como AURUM_KEY_ALIAS e as senhas escolhidas nos outros segredos. Confira se a versão do OpenJDK disponível no Termux possui esse nome de pacote. Guarde uma cópia segura da keystore fora do celular antes de publicar qualquer versão.
