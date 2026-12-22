# Mesa de Som

Mesa de áudio Android, nativa, offline e sem anúncios. Interface em português brasileiro. O som certo, na hora certa.

## Compilação

JDK 17, Android SDK 35 e Gradle 8.9. Execute `gradle :app:assembleDebug :app:testDebugUnitTest :app:lintDebug`, ou utilize **Actions → Android - validar e gerar APK → Run workflow**. O APK de teste fica no artefato `Mesa-de-Som-debug` após a compilação bem-sucedida. Android Studio é opcional. O projeto inicial usa uma versão explícita do Gradle no CI.

A versão de teste usa assinatura debug. Builds em máquinas diferentes podem usar chaves diferentes; não há garantia de atualização preservando dados até configurar assinatura estável. Não publique chaves privadas nem arquivos de áudio comerciais.

## Arquitetura

Um módulo Android: Kotlin, Jetpack Compose, Material 3, Room, Media3 e coroutines. Sem backend ou permissão de internet. Compatibilidade planejada: Android 8 ou superior (API 26).

Licença: MIT.

## Estado da versão 0.2.0 (prévia)

Código inicial disponível na branch `main`: criação/seleção de painéis, biblioteca local, importação em lote, botões com reprodução de trechos, ajuste manual e por slider, forma de onda real com cache, prévia, cores, emoji, volume, fades, loop, sobreposição, parada global e bloqueio de edição.

Novidades 0.2: temas claro/escuro/sistema, Material You (Android 12+), navegação inferior, busca, seções automáticas de músicas e efeitos, editor em tela inteira com zoom e edição na onda, prévia da faixa inteira e marcação, mini player e mixer, reorganização passo a passo por alça, desfazer exclusão de botões, feedback tátil e colunas configuráveis.

Pendentes: pinça para zoom, arraste livre entre múltiplas posições, grupos com nomes próprios, favoritos, indicação da rota real de áudio, backup .mds, assinatura estável, medição de desempenho, testes em Android e pré-carregamento. O áudio para quando o aplicativo deixa o primeiro plano. O limite inicial é de quatro reproduções simultâneas. A compilação e a validação em aparelho real precisam ocorrer antes de usar em eventos.
