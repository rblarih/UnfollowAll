# Unfollow All (Android) - projeto inicial

Este é um projeto-fonte Android em Kotlin, preparado para abrir no Android Studio.

## O que já está incluído
- Interface Android simples.
- Importação separada dos arquivos JSON de seguidores e seguindo exportados pelo Instagram.
- Comparação de seguidores x seguindo.
- Lista selecionável e ação "Selecionar todos".
- Serviço de acessibilidade experimental com limite de 10 ações por sessão.

## Limitações importantes
- Este projeto é um protótipo-fonte, não um APK compilado.
- Importe os dois arquivos JSON separadamente: primeiro seguidores (por exemplo, `followers_1.json`) e depois seguindo (por exemplo, `following.json`). Se o Instagram dividir seguidores em vários arquivos (`followers_1.json`, `followers_2.json` etc.), esta versão inicial importa apenas um arquivo por categoria.
- A interface do Instagram muda frequentemente. O serviço de acessibilidade é experimental e pode não reconhecer os controles em todas as versões, idiomas ou layouts.
- O serviço não rola a lista automaticamente e não tenta contornar limites, CAPTCHA, bloqueios ou mecanismos de segurança.
- O uso de automação pode contrariar regras do Instagram e gerar restrições temporárias ou permanentes. Use por sua conta e confira as ações.
- A permissão de acessibilidade é poderosa. Ative-a somente para este app se confiar no código e desative-a ao terminar.
- Não insira sua senha do Instagram neste app. Ele não pede nem armazena senha.

## Como abrir e compilar
1. Instale Android Studio no computador.
2. Abra a pasta `UnfollowAllAndroid`.
3. Aguarde a sincronização do Gradle.
4. Compile em Build > Build APK(s).
5. Instale o APK no Android e ative o serviço em Configurações > Acessibilidade > Apps instalados.

Como você só tem celular, este projeto pode ser compilado usando um ambiente Android de compilação na nuvem, mas a configuração é um passo separado. O ZIP contém o código-fonte, não um APK pronto.

## Formato dos dados
O Instagram permite baixar uma cópia das suas informações pela Central de Contas. Solicite seguidores e seguindo em formato JSON. O exportador do Instagram pode gerar arquivos como `followers_1.json` e `following.json`.
