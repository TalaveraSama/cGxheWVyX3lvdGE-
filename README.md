# NovaTV — Reproductor IPTV para Android

App para Android (Jetpack Compose + Kotlin) inspirada en las capturas de
[OwnTV](https://github.com/ahXN00/OwnTV), que reproduce contenido de proveedores
IPTV mediante tres protocolos:

- **Xtream Codes / XUI.One** (`player_api.php`)
- **Listas M3U / M3U8**
- **Stalker / MAG** (portal Infomir `load.php`)

Diseñada con un tema oscuro tipo TV (barra de navegación lateral en pantallas
anchas, inferior en móviles), soporta Live TV con EPG (now/next), Películas (VOD)
y Series con temporadas/episodios, reproducción con ExoPlayer (Media3) y gestión
de varias listas/perfiles guardadas en el dispositivo.

## Pantallas (mapeo con las capturas de referencia)

| Captura OwnTV            | Pantalla NovaTV                              |
|--------------------------|---------------------------------------------|
| `Home.png`               | `HomeScreen` (inicio + estadísticas)        |
| `LiveTV_with_PreviewON`  | `LiveScreen` + `PlayerScreen`               |
| `EPG_loaded.png`         | EPG now/next en cada canal del `LiveScreen` |
| `Movies.png`             | `MoviesScreen` (catálogo de películas)      |
| (detalle de película)    | `MovieDetailScreen`                         |
| `Series_Episodes.png`    | `SeriesScreen` + `SeriesDetailScreen`       |
| `Playlist.png`           | `LoginScreen` (alta de lista)               |
| `Profile_Selection.png`  | gestión de listas en `SettingsScreen`       |
| `Settings_Main.png`      | `SettingsScreen`                            |
| `Downloads.png`          | _(fuera del alcance inicial)_               |

## Arquitectura

```
app/src/main/java/com/nova/iptv/
├── NovaApp / MainActivity / AppContainer      # arranque y contenedor de dependencias
├── data
│   ├── model/                                # Playlist, PortalType, modelos de dominio
│   │   ├── xtream/  stalker/  m3u/           # modelos crudos de cada API
│   ├── remote/                               # clientes de red (sin framework de DI)
│   │   ├── XtreamClient / StalkerClient / M3uClient
│   │   ├── XtreamApi / StalkerApi / M3uParser
│   │   └── PortalClient.kt                   # interfaz común unificada
│   ├── local/PlaylistStore.kt               # persistencia con DataStore
│   ├── repository/PortalRepository.kt        # cliente activo + gestión de listas
│   └── PlayerBridge.kt                       # puente hacia el reproductor
└── ui/
    ├── theme/  components/  navigation/      # tema, componentes y rutas
    ├── screens/                              # splash, login, home, live, movies,
    │                                         #   series, settings, player
    └── viewmodel/                            # ViewModels por pantalla
```

La UI nunca conoce el protocolo: habla con `PortalClient`, y el repositorio
construye el cliente correcto (`XtreamClient`, `StalkerClient` o `M3uClient`)
según el tipo de `Playlist`.

## Construir

> ⚠️ Este proyecto se escribió en un entorno sin JDK/SDK de Android, por lo que
> no se compiló aquí. Ábrelo en **Android Studio** (Giraffe o superior) para
> sincronizar y generar el APK.

Requisitos:
- Android Studio Hedgehog/Giraffe o superior
- JDK 17
- minSdk 21, targetSdk 34
- Gradle 8.9 (se genera con `gradle wrapper` o lo aporta Android Studio)

Pasos:
1. `git clone` / abre la carpeta en Android Studio.
2. Deja que sincronice Gradle.
3. `Build → Make Project` (o `./gradlew assembleDebug`).
4. Conecta un dispositivo/emulador y `Run`.

Para generar el wrapper desde la línea de comandos (si tienes Gradle instalado):
```bash
gradle wrapper --gradle-version 8.9
./gradlew assembleDebug
```

## Uso

1. Al abrir la app, ve a **Ajustes → Agregar otra lista** (o la pantalla de
   bienvenida).
2. Elige el tipo:
   - **Xtream Codes / XUI**: `http://servidor:puerto`, usuario y contraseña.
   - **M3U**: URL de la lista.
   - **Stalker / MAG**: URL del portal y la MAC del dispositivo.
3. Pulsa **Probar y guardar**; si la conexión es correcta, la lista queda
   activa y puedes navegar por TV en vivo, Películas y Series.
4. Pulsa cualquier canal/película/episodio para reproducir (ExoPlayer).

## Notas sobre los proveedores

- **Xtream/XUI**: usa las rutas estándar `player_api.php` y construye las URLs de
  stream `/live`, `/movie`, `/series`.
- **Stalker/MAG**: la API es stateful. Se hace `handshake` para obtener el token
  y luego se envía `token` + `mac` en cada llamada. Los endpoints y la forma de
  las respuestas varían entre proveedores, así que el parser es defensivo y
  tolera campos opcionales.
- **M3U**: se trata como canales de TV agrupados por `group-title`. VOD/Series
  no aplican a una M3U simple.

## Permisos

`INTERNET` y `ACCESS_NETWORK_STATE`. Se habilita `usesCleartextTraffic` porque la
mayoría de los servidores IPTV sirven por HTTP.
