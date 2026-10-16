---
name: reference_canhoto_toolchain_local
description: "Toolchain do Canhoto Digital nesta máquina — JDK 21 por sessão, Flutter 3.47 em C:\\flutter, Android SDK 36; JAVA_HOME global segue Java 8"
metadata: 
  node_type: memory
  type: reference
  originSessionId: 2135f41d-8416-4e55-8dd5-0f2c02e148ea
  modified: 2026-09-15T19:22:18.309Z
---

Ambiente instalado em 18/08/2026 nesta máquina para o [[project_canhoto_digital]]:

- **JDK 21 Temurin** em `C:\Program Files\Eclipse Adoptium\jdk-21.0.12.8-hotspot` — exigido pelo `pom.xml` (`<java.version>21`).
- **Flutter 3.47.0 / Dart 3.13.0** em `C:\flutter` (não existe pacote winget; baixado do `flutter_infra_release`).
- **Android SDK** em `C:\Users\ruanl\AppData\Local\Android\Sdk` — só command-line tools, sem Android Studio: platform 36, build-tools 36.0.0, platform-tools 37.0.1, licenças aceitas. `ANDROID_HOME` e o PATH do usuário já apontam para lá.

**Why:** o instalador do Temurin sobrescreveu o `JAVA_HOME` de máquina para o JDK 21, o que ameaçava os projetos Java Swing de migração e o NFS-e, que contam com o Java 8 global. A correção foi definir `JAVA_HOME` no escopo do **usuário** apontando para `C:\Program Files (x86)\Java\jdk1.8.0_311` — o valor de usuário vence o de máquina e não exige elevação (mudar o de máquina exige admin, e o valor 21 continua lá por baixo).

**How to apply:** nunca contar com o `JAVA_HOME` do ambiente para compilar o backend — exportar por sessão:
`export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-21.0.12.8-hotspot"`.
O Flutter não depende disso: o JDK 21 está fixado na config dele via `flutter config --jdk-dir`, então o `flutter build apk` funciona mesmo com o Java 8 no ambiente. Verificado: backend 10 testes verdes, `flutter test` 7 verdes, `flutter doctor` sem problemas, APK release gerado (arm64 18,2 MB).

**Como o esquecimento se disfarça (15/09/2026).** Rodar `./mvnw` sem exportar o JAVA_HOME usa o Java 8, que não entende *text block* (`"""`). O javac 8 não diz "versão errada": ele reporta `unclosed string literal`, `illegal start of expression` e `';' expected` **dentro do SQL** dos arquivos que usam text block (`DashboardService`, `AdminDtos`). Parece corrupção de encoding do arquivo — e não é. Nesta sessão isso me levou a reescrever um arquivo íntegro, comendo comentários de projeto, tirando acento de mensagem ao usuário e inserindo uma barra a mais na regex de região; tudo revertido no commit `2aa02ec`. **Erro de compilação que aponta para dentro de string/SQL: conferir o JDK antes de culpar o arquivo** (`./mvnw -v` mostra qual está em uso).
