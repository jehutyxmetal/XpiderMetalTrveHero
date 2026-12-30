# Publicar una versión

GitHub Actions pasa los tests y comprueba que compila. La versión se firma en el Mac: la clave nunca se sube a GitHub.

1. En `app/build.gradle.kts`, suma 1 a `versionCode` y cambia `versionName`.
2. Compila con `ANDROID_HOME` y un JDK 21 en `JAVA_HOME`:

   ```bash
   ./gradlew :app:testDebugUnitTest :app:assembleRelease
   ```

3. Alinea y firma `app/build/outputs/apk/release/app-release-unsigned.apk` con `zipalign -P 16 4` y `apksigner`. La clave y su
   contraseña están en `~/.android/trvehero-release/`: usa `--ks-pass file:…`, sin mostrarla. **Guarda una copia de esa carpeta fuera
   del Mac.** Si se pierde, nadie podrá actualizar la app sin desinstalarla.
4. Comprueba con `apksigner verify --print-certs` que el certificado (SHA-256) es siempre este:

   ```
   1819e46e03183b27ccb5432762bb55c0e5d7e9d5dfc6c390260dae1d66c884a3
   ```

5. Instala el APK firmado en un emulador y juega una canción.
6. Sube los cambios y espera a que Actions termine bien.
7. Crea el release en GitHub, ni borrador ni prerelease, sobre ese commit. Para Obtainium:
   - Etiqueta `v0.1.0`, con el `versionName`, y título `Xpider Metal Trve Hero 0.1.0`.
   - Un solo APK, `XpiderMetalTrveHero-0.1.0.apk`, y `SHA256SUMS.txt`.
   - Notas en español: novedades, cómo instalar y limitaciones.
