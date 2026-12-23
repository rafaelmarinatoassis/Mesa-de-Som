# Efeitos sonoros integrados (0.3.7)

Os arquivos em `app/src/main/assets/starter_effects/` estão sob [CC0 1.0 Universal](https://creativecommons.org/publicdomain/zero/1.0/). As páginas individuais foram verificadas em 23/12/2026. Créditos são fornecidos por transparência mesmo quando não obrigatórios.

As fontes BigSoundBank foram baixadas em WAV original; as fontes Freesound foram baixadas na prévia pública HQ em MP3, sem alegar qualidade lossless. Os trechos foram recortados, tratados com fades suaves, remoção de DC, normalização conservadora do nível ativo e margem de pico, e codificados em Ogg Vorbis q5 a 44,1 kHz, preservando os canais. Silêncio cômico usa um pedido breve de silêncio seguido de pausa. Os 18 arquivos foram decodificados via FFmpeg e verificados quanto ao pico e duração.

| Efeito | Autor | Fonte individual (CC0) | Trecho (s) | Duração | Pico decodificado |
|---|---|---|---:|---:|---:|
| Aplausos | Joseph SARDIN | [clap](https://bigsoundbank.com/applause-from-40-people-7-s3523.html) | 0.30–5.40 | 5.100s | -3.20 dBFS |
| Risadas | mglennsound | [laugh](https://freesound.org/people/mglennsound/sounds/678669/) | 0.10–2.35 | 2.250s | -2.83 dBFS |
| Rufar de tambores | Joseph SARDIN | [drum](https://bigsoundbank.com/drum-roll-1-s-s2400.html) | 0.00–3.00 | 3.000s | -2.88 dBFS |
| Grilos | Joseph SARDIN | [cricket](https://bigsoundbank.com/field-cricket-s1020.html) | 0.12–4.45 | 4.330s | -6.62 dBFS |
| Vitória | Fupicat | [win](https://freesound.org/people/Fupicat/sounds/521644/) | 0.00–3.62 | 3.620s | -6.24 dBFS |
| Fracasso | Wagna | [fail](https://freesound.org/people/Wagna/sounds/242208/) | 0.00–2.80 | 2.800s | -4.07 dBFS |
| Resposta errada | KevinVG207 | [wrong](https://freesound.org/people/KevinVG207/sounds/331912/) | 0.00–0.50 | 0.494s | -17.36 dBFS |
| Impacto | zazz.sound.design | [hit](https://freesound.org/people/zazz.sound.design/sounds/754420/) | 0.00–3.50 | 3.500s | -2.41 dBFS |
| Campainha | Dorian CLAIR | [bell](https://bigsoundbank.com/doorbell-6-s2365.html) | 0.00–3.50 | 3.500s | -2.63 dBFS |
| Comemoração | DenisChardonnet | [party](https://bigsoundbank.com/shouts-and-applauses-of-teens-2-s0237.html) | 0.00–4.90 | 4.900s | -2.17 dBFS |
| Record scratch | Joseph SARDIN | [scratch](https://bigsoundbank.com/vinyl-scratch-11-s2868.html) | 0.07–0.98 | 0.915s | -6.75 dBFS |
| Contagem regressiva | makkuzu | [count](https://freesound.org/people/makkuzu/sounds/653956/) | 0.00–4.65 | 4.650s | -4.97 dBFS |
| Ba dum tss | SimonLacelle | [joke](https://bigsoundbank.com/battery-joke-s0433.html) | 0.00–2.10 | 2.100s | -2.47 dBFS |
| Transição | Joseph SARDIN | [sweep](https://bigsoundbank.com/whoosh-8-s1801.html) | 0.25–0.80 | 0.550s | -6.04 dBFS |
| Fanfarra | Fupicat | [fanfare](https://freesound.org/people/Fupicat/sounds/521639/) | 0.00–3.62 | 3.620s | -3.59 dBFS |
| Silêncio cômico | Joseph SARDIN | [silence](https://bigsoundbank.com/hush-short-man-s1075.html) | 0.32–0.68 | 2.200s | -13.40 dBFS |
| Resposta certa | Joseph SARDIN | [right](https://bigsoundbank.com/counter-bell-3-s2531.html) | 0.07–1.50 | 1.430s | -2.75 dBFS |
| Suspense | BaDoink | [suspense](https://freesound.org/people/BaDoink/sounds/554785/) | 0.00–4.80 | 4.800s | -6.78 dBFS |

## SHA-256 dos arquivos tratados

```
61ad37c219c669a1d796396b773ae42b0562aa4b829e222f6557d36307e61ab1  clap.ogg
32ba1db73a17f5b66a21270ae110138a495cee91eb95ef3a11b4064a9692ae9b  laugh.ogg
3cb262d89d8fd3b6d06d39b0cce55b52e61eb6e2f4446045c3e16e7148b9adf9  drum.ogg
51f3a5eb58ce802f182fce21896db8dade376fb11c77eb4c8a5d674f289e73d6  cricket.ogg
9c0c985d8143cb026fc1d5b77296662f88fd142a362642ce2f2f8eaf77daa3f0  win.ogg
7f916b8e1fecc705bc41a75921e68f86f0976c61cccee7b0e0ef97966ee9e791  fail.ogg
bdd148b5f5dce36f157d3b83d381c285b567d1f9f0e46a0a79955aa3313a6855  wrong.ogg
7437abe1ad87c2c2241ff589ecfd63ce6a868394641ca42ac173d40d9cddcf6a  hit.ogg
f9aeef2b31d2255b04e5f5476f460720f1e83ef9434b9cc221a747011dd884dc  bell.ogg
68e3523dd582af6ea7ca5f97c9797f22c0b642dbd5526a4285eb08fb2450fde5  party.ogg
b6de31fd44dd4c47fced7e27c16116d6cc7c5b921022c903d390d9f37c429e31  scratch.ogg
034655f7e9745ccc344e616f6e4b152605ab143dbbe9f57fcc62ece214b08a34  count.ogg
9eed27a7b28010512624ac8aaa492c498a2d99cbe18cf73a6bd7a33a8271405e  joke.ogg
af54c948c19fb847f481eaa8d1a9409f989eac8c83dbc18ecea6a5421aaf0f48  sweep.ogg
e1dcdf71aec91b7a6a75b6c98765f0f56d4a642605591838ce92bcfe369426fb  fanfare.ogg
bad071e48d1ea6b67aaf67c479e5f675ef54339c15d1406160beaaca14c4cbf8  silence.ogg
b796a5893d6f64bcff28dcbc55365aee13c5a145f4bdb4d5c4a327f4ec31a3b9  right.ogg
9044de82947056ff76cc3e397070132d2fe520456f0fb44b44b8afb6531e2c8d  suspense.ogg
```
