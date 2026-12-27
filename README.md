# Los Primos

<img src="app/src/main/res/drawable-nodpi/logo_los_primos.webp" height="180" alt="Los Primos">

Player de música para Android com o catálogo do YouTube Music.

## Recursos

- Toca músicas do YouTube e do YouTube Music, também em segundo plano
- Busca de músicas, vídeos, álbuns e playlists
- Download e cache para ouvir offline
- Letras sincronizadas e tradução de letras
- Pular silêncio, normalização de áudio, ajuste de velocidade e tom
- Login, Android Auto e status no Discord

## Compilar

Requer JDK 17 e Android SDK 35.

```
./gradlew assembleFossRelease
```

O APK sai sem assinatura em `app/build/outputs/apk/foss/release/`. Assine com `apksigner` antes de instalar.

## Android Auto

Se o app não aparecer no Android Auto, toque várias vezes na versão nas configurações dele, abra
"Configurações do desenvolvedor" e ative "Fontes desconhecidas".

## Licença

[GNU GPL v3](LICENSE). Origem do código e créditos em [CREDITOS.md](CREDITOS.md).

Este projeto não é afiliado, financiado, autorizado nem endossado pelo YouTube ou pela Google LLC. As
marcas citadas pertencem aos seus donos.
