# Pipelines APK + Windows (React Native) — mise en place

## 1. Emplacement
Copier `.github/workflows/build-apps.yml` à la racine du dépôt de l'app React Native
(celui qui contient `package.json`, `android/` et `windows/`).
Si l'app est dans un sous-dossier (monorepo), ajouter `defaults.run.working-directory: mobile`
dans chaque job et adapter les chemins `android/…` et `windows/…`.

## 2. Prérequis dans le projet
- Un `package-lock.json` (le workflow utilise `npm ci`; pour yarn/pnpm, adapter `cache` et l'install).
- Windows : si le dossier `windows/` n'existe pas encore :
  `npx react-native-windows-init --overwrite`
  Puis régler `APP_NAME` dans le workflow (nom de `windows/<APP_NAME>.sln`).
- Android : ajouter dans `android/app/build.gradle`, bloc `android { … }` :

```groovy
signingConfigs {
    release {
        def ksPath = System.getenv("ANDROID_KEYSTORE_PATH")
        if (ksPath) {
            storeFile file(ksPath)
            storePassword System.getenv("ANDROID_KEYSTORE_PASSWORD")
            keyAlias System.getenv("ANDROID_KEY_ALIAS")
            keyPassword System.getenv("ANDROID_KEY_PASSWORD")
        }
    }
}
buildTypes {
    release {
        signingConfig System.getenv("ANDROID_KEYSTORE_PATH") ? signingConfigs.release : signingConfigs.debug
    }
}
```
Sans keystore, l'APK est signé avec la clé debug (installable, mais pas publiable sur le Play Store).

## 3. Secrets (Settings > Secrets and variables > Actions) — tous optionnels
| Nom | Contenu |
|---|---|
| ANDROID_KEYSTORE_BASE64 | `base64 -w0 release.keystore` |
| ANDROID_KEYSTORE_PASSWORD / ANDROID_KEY_ALIAS / ANDROID_KEY_PASSWORD | infos du keystore |
| WINDOWS_CERT_PFX_BASE64 | `[Convert]::ToBase64String([IO.File]::ReadAllBytes("cert.pfx"))` |
| WINDOWS_CERT_PASSWORD | mot de passe du .pfx |

Variable (pas secret) : `API_URL` = URL du serveur de l'API, si l'app la lit au build.

Générer un keystore : `keytool -genkeypair -v -keystore release.keystore -alias delibera -keyalg RSA -keysize 2048 -validity 10000`

## 4. Lancer
- Test : onglet Actions > « Build apps » > Run workflow (les fichiers sont dans « Artifacts »).
- Release : `git tag v0.2.0 && git push --tags` -> APK et zip Windows attachés à la GitHub Release.

## 5. Points d'attention
- **Windows** : react-native-windows produit un paquet **MSIX** (sideload), pas un .exe autonome.
  Dans le zip, lancer `Add-AppDevPackage.ps1` (installe aussi le certificat si auto-signé).
  Le `Publisher` du `Package.appxmanifest` doit correspondre au sujet du certificat utilisé.
  Si un vrai installateur .exe est exigé, il faut une étape supplémentaire (ex. Inno Setup) ou un autre framework.
- **API** : `Start-API.ps1` force `DELIBERA_SERVER_ADDRESS=127.0.0.1`. Un téléphone ne pourra pas
  l'atteindre : prévoir une adresse réseau/HTTPS pour `API_URL` (et `usesCleartextTraffic` si HTTP en démo).
- Ne pas versionner l'API avec `target/`, `release/` (130 Mo) ni `data/` : les ajouter au `.gitignore`.
