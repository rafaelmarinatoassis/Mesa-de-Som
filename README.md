# Mesa de Som

Mesa de áudio Android, nativa, offline e sem anúncios. Interface em português brasileiro. O som certo, na hora certa.

## Compilação

JDK 17, Android SDK 35 e Gradle 8.9. Execute `gradle :app:assembleDebug :app:testDebugUnitTest :app:lintDebug`, ou utilize **Actions → Android - validar e gerar APK → Run workflow**. O APK de teste fica no artefato `Mesa-de-Som-debug` após a compilação bem-sucedida. Android Studio é opcional. O projeto inicial usa uma versão explícita do Gradle no CI.

A versão de teste usa assinatura debug. Builds em máquinas diferentes podem usar chaves diferentes; não há garantia de atualização preservando dados até configurar assinatura estável. Não publique chaves privadas nem arquivos de áudio comerciais.

## Arquitetura

Um módulo Android: Kotlin, Jetpack Compose, Material 3, Room, Media3 e coroutines. Sem backend. A partir da versão 0.3, a permissão de internet é usada somente pelo módulo opcional de download. A reprodução continua offline. Compatibilidade planejada: Android 8 ou superior (API 26).

Licença: MIT.

## Estado da versão 0.3.0 (prévia)

Código inicial disponível na branch `main`: criação/seleção de painéis, biblioteca local, importação em lote, botões com reprodução de trechos, ajuste manual e por slider, forma de onda real com cache, prévia, cores, emoji, volume, fades, loop, sobreposição, parada global e bloqueio de edição.

Novidades 0.2: temas claro/escuro/sistema, Material You (Android 12+), navegação inferior, busca, seções automáticas de músicas e efeitos, editor em tela inteira com zoom e edição na onda, prévia da faixa inteira e marcação, mini player e mixer, reorganização passo a passo por alça, desfazer exclusão de botões, feedback tátil e colunas configuráveis.

Pendentes: pinça para zoom, arraste livre entre múltiplas posições, grupos com nomes próprios, favoritos, indicação da rota real de áudio, backup .mds, assinatura estável, medição de desempenho, testes em Android e pré-carregamento. O áudio para quando o aplicativo deixa o primeiro plano. O limite inicial é de quatro reproduções simultâneas. A compilação e a validação em aparelho real precisam ocorrer antes de usar em eventos.

## Importação por link (experimental)

Na mesa, toque em Importar > Por link. Cole um ou mais links de vídeos autorizados do YouTube e escolha MP3, M4A ou Opus. O mecanismo local usa yt-dlp e FFmpeg; o arquivo convertido é copiado para a biblioteca e para o painel ativo. Links compartilhados pelo YouTube abrem a mesma tela. Áudios compartilhados por outros apps podem ser importados. Não há servidor nem conta. O processamento é sequencial, com progresso e cancelamento; não há fila persistente ou serviço em segundo plano. Vídeos privados, restritos ou não autorizados não são suportados. Mudanças da plataforma podem impedir downloads. Use somente conteúdo cujo download seja permitido pela plataforma e pelo titular. Consulte [avisos de terceiros](docs/THIRD_PARTY.md) antes de redistribuir APKs.

## Releases automáticas

Após uma compilação bem-sucedida na branch `main` (incluindo testes unitários e Lint), o GitHub Actions prepara uma release para o `versionName` de `app/build.gradle.kts`. Exemplo: `0.3.0` gera `v0.3.0`, com APK de teste e SHA-256 para conferência. Uma release por versão; versões existentes não são sobrescritas. Incremente também o `versionCode` ao lançar uma nova versão.

Por padrão, as releases são criadas como rascunho de pré-lançamento para revisão. Antes de distribuir publicamente, revise os avisos e as obrigações das licenças de terceiros em `docs/THIRD_PARTY.md`, a assinatura e os testes em aparelho. Para permitir publicação automática das futuras versões, crie a variável de repositório `PUBLISH_RELEASES` com valor `true` em Settings > Secrets and variables > Actions > Variables. Rascunhos existentes podem ser publicados manualmente na página Releases. O APK continua sendo disponibilizado como artefato do workflow, independentemente dessa variável.
