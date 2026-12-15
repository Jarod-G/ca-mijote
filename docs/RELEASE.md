# Publier une version

Une version = un tag `vX.Y.Z`. La CI construit l'APK signé et crée la GitHub Release.

## 1. Générer le keystore (une seule fois)

```powershell
keytool -genkeypair -v -keystore ca-mijote.jks -alias ca-mijote `
  -keyalg RSA -keysize 4096 -validity 10000
```

Choisis un mot de passe pour le keystore et pour la clé. **Sauvegarde `ca-mijote.jks` et les mots de passe dans un gestionnaire de mots de passe** : si tu les perds, les utilisateurs ne pourront plus mettre à jour l'app sans la désinstaller. Ne commite jamais le fichier (`*.jks` est ignoré par Git).

## 2. Encoder en base64

PowerShell :

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("ca-mijote.jks")) | Set-Content -NoNewline keystore.b64
```

Linux / macOS :

```bash
base64 -w0 ca-mijote.jks > keystore.b64
```

## 3. Créer les secrets GitHub

Dépôt → Settings → Secrets and variables → Actions → New repository secret, ou avec `gh` :

```powershell
gh secret set KEYSTORE_BASE64 < keystore.b64
gh secret set KEYSTORE_PASSWORD
gh secret set KEY_ALIAS          # ca-mijote
gh secret set KEY_PASSWORD
```

Supprime ensuite `keystore.b64`.

| Secret | Contenu |
|---|---|
| `KEYSTORE_BASE64` | le fichier `.jks` encodé en base64 |
| `KEYSTORE_PASSWORD` | mot de passe du keystore |
| `KEY_ALIAS` | alias de la clé (`ca-mijote`) |
| `KEY_PASSWORD` | mot de passe de la clé |

## 4. Publier

```powershell
git tag v0.1.0
git push origin v0.1.0
```

Le workflow `release.yml` :

1. lance les tests ;
2. construit l'APK release signé, avec `versionName` = tag sans le `v` et `versionCode` = `major × 10000 + minor × 100 + patch` (`v0.1.0` → `100`, `v1.2.3` → `10203`) ;
3. le renomme `ca-mijote.apk` ;
4. crée la GitHub Release avec des notes générées automatiquement.

Le `versionCode` doit toujours augmenter : ne publie jamais un tag plus petit que le précédent.

## 5. Page de téléchargement

La page `docs/site/` est déployée par `pages.yml` à chaque modification sur `main`. Avant le premier déploiement : Settings → Pages → Source : **GitHub Actions**.

Le bouton de la page pointe vers `releases/latest/download/ca-mijote.apk` : il suit automatiquement la dernière release.

## Build local signé (optionnel)

```powershell
$env:KEYSTORE_PATH = "C:\chemin\ca-mijote.jks"
$env:KEYSTORE_PASSWORD = "..."
$env:KEY_ALIAS = "ca-mijote"
$env:KEY_PASSWORD = "..."
.\gradlew.bat assembleRelease "-PappVersionName=0.1.0"
```

Sans ces variables, `assembleRelease` produit un APK non signé.
