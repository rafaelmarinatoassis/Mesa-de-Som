# Plano do Mesa de Som

## Princípios
Interface objetiva, operação offline, sem anúncios ou rastreamento. Arquivos locais preservados. Sem dependências de servidor. Separação entre UI, persistência e reprodução.

## Etapas
1. Fundação: Gradle, Compose, tema, ícone, pipeline Android.
2. Núcleo: importação em lote, cópia privada, hash, painéis, pads, trechos, volume, loop, reprodução simultânea, parada global.
3. Editor: forma de onda real, ajuste de limites, prévia, fade. Biblioteca, grupos e organização dos pads.
4. Confiabilidade: foco de áudio, perda de rota, modo apresentação, backup .mds com validação, testes em dispositivo.
5. Release: otimização, acessibilidade, assinatura estável e distribuição.

## Critérios de validação
- Importar arquivos reais e manter os dados após reiniciar, inclusive offline.
- Testar início/fim do trecho, loop, sobreposição, toques rápidos, stop e volume.
- Testar arquivos inválidos e pouco espaço, rotação, interrupções e Bluetooth.
- Medir inicialização, memória, tamanho do APK e latência com celular de referência.
- Testar uma sessão de pelo menos duas horas antes da versão 1.0.

Metas propostas: APK até 20 MB; inicialização até 2 s; latência interna de até 100 ms para áudio previamente preparado; quatro sons simultâneos. Metas, não resultados medidos. Bluetooth adiciona latência de hardware e codec.
