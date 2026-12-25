# Mesa de Som

<img src="branding/logo.svg" alt="Monograma M do Mesa de Som" width="112" />

Mesa de áudio Android, nativa, offline e sem anúncios. Interface em português brasileiro. O som certo, na hora certa.

## Compilação

JDK 17, Android SDK 35 e Gradle 8.9. Execute `gradle :app:assembleDebug :app:testDebugUnitTest :app:lintDebug`, ou utilize **Actions → Android - validar e gerar APK → Run workflow**. O APK de teste fica no artefato `Mesa-de-Som-debug` após a compilação bem-sucedida. Android Studio é opcional. O projeto inicial usa uma versão explícita do Gradle no CI.

A versão de teste usa assinatura debug. Builds em máquinas diferentes podem usar chaves diferentes; não há garantia de atualização preservando dados até configurar assinatura estável. Não publique chaves privadas nem arquivos de áudio comerciais.

## Arquitetura

Um módulo Android: Kotlin, Jetpack Compose, Material 3, Room, Media3 e coroutines. Sem backend. A partir da versão 0.3, a permissão de internet é usada somente pelo módulo opcional de download. A reprodução continua offline. Compatibilidade planejada: Android 8 ou superior (API 26).

Licença: MIT.

## Estado da versão 0.3.8 (prévia)

Código inicial disponível na branch `main`: criação/seleção de painéis, biblioteca local, importação em lote, botões com reprodução de trechos, ajuste manual e por slider, forma de onda real com cache, prévia, cores, emoji, volume, fades, loop, sobreposição, parada global e bloqueio de edição.

Novidades 0.2: temas claro/escuro/sistema, Material You (Android 12+), navegação inferior, busca, seções automáticas de músicas e efeitos, editor em tela inteira com zoom e edição na onda, prévia da faixa inteira e marcação, mini player e mixer, reorganização passo a passo por alça, desfazer exclusão de botões, feedback tátil e colunas configuráveis.

Novidades 0.3.8: ícones vetoriais Rounded Outline com geometria centralizada, traço de 2 dp e fundo de cor suave; cartões reservam duas linhas de título e a posição da duração e do progresso. Navegação com símbolos distintos. Mantém temas e dados existentes.

Pendentes: pinça para zoom, arraste livre entre múltiplas posições, grupos com nomes próprios, favoritos, indicação da rota real de áudio, backup .mds, assinatura estável, medição de desempenho, testes em Android e pré-carregamento. O áudio para quando o aplicativo deixa o primeiro plano. O limite inicial é de quatro reproduções simultâneas. A compilação e a validação em aparelho real precisam ocorrer antes de usar em eventos.

## Importação por link (experimental)

Na mesa, toque em Importar > Por link. Cole um ou mais links de vídeos autorizados do YouTube e toque em Baixar e importar. O padrão é MP3 a 192 kbps; M4A, Opus e outras taxas de MP3 são opcionais, em Opções avançadas. O mecanismo local usa yt-dlp e FFmpeg. Desde 0.3.1, ao iniciar um lote de downloads, o aplicativo verifica automaticamente o canal estável do yt-dlp se a última verificação bem-sucedida ocorreu há pelo menos 24 horas. Se a consulta falhar, tenta baixar com o mecanismo local e só volta a verificar após uma hora, em outro lote. Não há consultas ao abrir o aplicativo, durante reprodução offline ou tarefas de atualização em segundo plano; não atualiza FFmpeg nem o APK automaticamente. O mecanismo de atualização é o fornecido pela biblioteca upstream; não há verificação criptográfica independente adicionada pelo Mesa de Som. O download é opcional e destinado a material autorizado. Após a conversão, o arquivo convertido é copiado para a biblioteca e para o painel ativo. Links compartilhados pelo YouTube abrem a mesma tela. Áudios compartilhados por outros apps podem ser importados. Não há servidor nem conta. O processamento é sequencial, com progresso e cancelamento; não há fila persistente ou serviço em segundo plano. Vídeos privados, restritos ou não autorizados não são suportados. Mudanças da plataforma podem impedir downloads. Use somente conteúdo cujo download seja permitido pela plataforma e pelo titular. Consulte [avisos de terceiros](docs/THIRD_PARTY.md) antes de redistribuir APKs.

## Releases automáticas

Após uma compilação bem-sucedida na branch `main` (incluindo testes unitários e Lint), o GitHub Actions prepara uma release para o `versionName` de `app/build.gradle.kts`. Exemplo: `0.3.0` gera `v0.3.0`, com APK de teste e SHA-256 para conferência. Uma release por versão; versões existentes não são sobrescritas. Incremente também o `versionCode` ao lançar uma nova versão.

Por padrão, as releases são criadas como rascunho de pré-lançamento para revisão. Antes de distribuir publicamente, revise os avisos e as obrigações das licenças de terceiros em `docs/THIRD_PARTY.md`, a assinatura e os testes em aparelho. Para permitir publicação automática das futuras versões, crie a variável de repositório `PUBLISH_RELEASES` com valor `true` em Settings > Secrets and variables > Actions > Variables. Rascunhos existentes podem ser publicados manualmente na página Releases. O APK continua sendo disponibilizado como artefato do workflow, independentemente dessa variável.

## Princípios de experiência do usuário

- Pronto para usar desde a primeira abertura, sem configuração obrigatória.
- Padrões sensatos: tema claro branco, azul da marca como cor-base, grade adaptativa, painel inicial automático, MP3 a 192 kbps e reprodução imediata após importar.
- Formato, qualidade, fades, loop, volume individual e preferências detalhadas ficam recolhidos em opções avançadas. O usuário mantém controle explícito do trecho e de música versus efeito; não classificamos automaticamente sons por duração, para evitar interrupções inesperadas durante eventos.
- Nenhuma configuração de rede, conta ou atualização manual para o mecanismo de download. Não ler a área de transferência automaticamente: o botão Colar é acionado pelo usuário.
- Preservar personalizações existentes; restaurar padrões somente por ação explícita e sem apagar painéis ou áudios.

## Identidade visual

A marca oficial é o monograma M multicolorido sobre branco, com dois faders. Consulte [branding/](branding/) para o SVG editável e as diretrizes. A interface permanece discreta, Material 3, com tema claro/escuro/sistema e cores dinâmicas opcionais. O Mesa de Som é um projeto independente, sem afiliação ao Google ou à Apple.

## Abertura animada

A inicialização normal a frio utiliza a SplashScreen do Android e uma transição vetorial em Compose de aproximadamente 1,5 segundo na escala de animação padrão. O M se forma com as duas metades e os faders deslizam; nome e slogan surgem suavemente. O tema acompanha a interface. Sem som, rede, GIF ou vídeo. Não repete a animação personalizada ao retomar, girar a tela ou receber um compartilhamento. A escala de animações do Android é respeitada; quando desativadas, a abertura é omitida. Não espera operações de rede ou um temporizador de carregamento adicional.

## Personalização de cores

Novas instalações abrem no tema claro branco com azul da marca (#4285F4) como cor-base. A interface deriva tons com contraste adequado para os componentes, de acordo com o tema. Em Configurações > Aparência, o usuário pode escolher tema escuro/automático, uma cor predefinida ou qualquer cor RGB/HEX. Escolher uma cor manual desativa as cores dinâmicas; as preferências são persistidas. Instalações existentes preservam o tema já salvo. A marca e o ícone do aplicativo não mudam com a personalização.

## Efeitos integrados

Na primeira instalação, uma mesa chamada Minha primeira mesa é criada com 18 efeitos editáveis e configurados para sobrepor músicas. A partir da versão 0.3.7, os efeitos são gravações e produções sonoras disponibilizadas sob CC0, selecionadas e tratadas em Ogg Vorbis, 44,1 kHz, com áudio mono ou estéreo conforme a fonte. Funcionam offline, sem downloads. Instalações existentes atualizam somente os arquivos sintéticos exatos da versão 0.3.6, mantendo configurações dos botões e sem apagar os arquivos antigos. O menu Importar > Efeitos sonoros recupera ou adiciona efeitos sem duplicar o mesmo arquivo no painel. Consulte [origens e licenças](docs/STARTER_EFFECTS.md). A qualidade auditiva e reprodução em aparelho real ainda precisam ser avaliadas.
