<div align="center">

# Stomo Spoof

**Provedor dinâmico de perfis e spoof de propriedades em tempo de execução para o Stomo Engine.**

![Android](https://img.shields.io/badge/Android-API%2024--37-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203%20%7C%20Monet-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![Package](https://img.shields.io/badge/package-com.android.stomo.spoofer-0EA5E9?style=for-the-badge)

</div>

---

O **Stomo Spoof** substitui a dependência exclusiva de um arquivo estático na partição `/product` (somente leitura) por um provedor dinâmico de propriedades integrado ao **Stomo Engine** (`stomo-builder`). Ele lê os perfis fixos e vínculos iniciais de `/product/etc/assets/games_spoof.prop`, permite alterar vínculos por aplicativo, criar perfis temporários e publicar tudo ao vivo via `ContentProvider` e `Settings.Global` — **sem root** e sobrevivendo inclusive à limpeza de dados do próprio app quando instalado em `/product/priv-app/`.

## Recursos

- **Catálogo de sistema protegido:** lê `/product/etc/assets/games_spoof.prop` diretamente (com fallback embutido em `games_spoof_default.prop`). Perfis marcados como fixos (`[profile.*]`) ficam bloqueados contra exclusão ou sobrescrita.
- **Perfis temporários ilimitados:** duplique qualquer perfil fixo ou crie um novo perfil temporário com todos os campos de `Build.*` (`manufacturer`, `brand`, `device`, `model`, `name`, `board`, `build_id`, `incremental`, `type`, `tags`, `fingerprint`, `security_patch`, `release` e `device_initial_sdk_int`).
- **Vínculos dinâmicos por app:** pré-carrega o bloco `[map]` padrão e permite vincular, trocar ou remover o spoof de qualquer app instalado (`QUERY_ALL_PACKAGES`) ou pacote digitado manualmente.
- **Persistência resistente a limpeza de dados:** sincroniza automaticamente o payload completo em `Settings.Global` (`stomo_games_spoof_live_prop` e `stomo_games_spoof_user_state`) quando instalado como app privilegiado.
- **Visual moderno:** Jetpack Compose + Material 3 com **Monet (Dynamic Color)** no Android 12+, cards translúcidos (`GlassCard`) com brilho ambiente desfocado, tipografia nativa do sistema (`FontFamily.Default`) e layout adaptativo (`NavigationBar` / `NavigationRail`).
- **Multi-idioma:** inglês como padrão universal (`values`), português (`values-pt`) e espanhol (`values-es`), com suporte a seleção de idioma por app no Android 13+ (`locales_config.xml`).
- **Teste IPC e importação/exportação `.prop`:** consulta ao provedor em tempo real, edição bruta do `.prop`, importação/exportação via Storage Access Framework e cópia do snippet Java.

## Arquitetura e Fluxo de Dados

```text
/product/etc/assets/games_spoof.prop   (perfis fixos + vínculos iniciais)
                 │
                 ▼
     ┌───────────────────────┐
     │     Stomo Spoof       │  com.android.stomo.spoofer
     │  (Apps/Perfis/Edição) │
     └───────────┬───────────┘
                 │  sincronização instantânea
      ┌──────────┴──────────┐
      ▼                     ▼
Settings.Global      ContentProvider IPC
stomo_games_spoof_   content://com.android.stomo.spoofer.provider
  live_prop          • call("getPropsForPackage", pkg)
  user_state         • openFile("/raw") / query(...)
      │                     │
      └──────────┬──────────┘
                 ▼
       framework.jar (Stomo Engine)
   (fallback final: /product/etc/assets/games_spoof.prop)
```

## Instalação no Sistema (ROM / `/product`)

| Arquivo | Destino na ROM |
| :--- | :--- |
| `StomoSpoof-release.apk` | `/product/priv-app/StomoSpoof/StomoSpoof.apk` |
| `privapp-permissions-com.android.stomo.spoofer.xml` | `/product/etc/permissions/privapp-permissions-com.android.stomo.spoofer.xml` |
| `games_spoof.prop` | `/product/etc/assets/games_spoof.prop` |

Conteúdo do arquivo de permissões (disponível em [`system-config/privapp-permissions-com.android.stomo.spoofer.xml`](system-config/privapp-permissions-com.android.stomo.spoofer.xml)):

```xml
<?xml version="1.0" encoding="utf-8"?>
<permissions>
    <privapp-permissions package="com.android.stomo.spoofer">
        <permission name="android.permission.WRITE_SECURE_SETTINGS" />
        <permission name="android.permission.WRITE_SETTINGS" />
    </privapp-permissions>
</permissions>
```

> `QUERY_ALL_PACKAGES` é uma permissão normal de instalação e não precisa constar na allowlist de `priv-app`.

## Contrato do `ContentProvider`

- **Authority:** `content://com.android.stomo.spoofer.provider`
- **Exportado:** `true` (acessível pelo `framework.jar` sem root)

| Tipo | Endpoint / Método | Retorno |
| :--- | :--- | :--- |
| `call()` | `getPropsForPackage` (arg: `packageName`) | `Bundle` com `matched`, `profile`, todas as chaves `Build.*` e aliases (`product`, `id`) |
| `call()` | `getRawProp` | `Bundle` com `content` (`.prop` completo), `profiles_count` e `mappings_count` |
| `call()` | `ping` | `Bundle` com `ready`, `source`, contadores e `last_updated` |
| `query()` | `/app/<packageName>` | `Cursor` com colunas `key`, `value`, `profile_id` |
| `query()` | `/profiles` | `Cursor` com todos os perfis (fixos e temporários) |
| `query()` | `/map` | `Cursor` com `package_name` e `profile_id` |
| `query()` / `openFile()` | `/raw` | Texto puro / stream UTF-8 do `.prop` dinâmico ativo |

## Integração com o Stomo Engine (`framework.jar`)

Consulte o guia completo em [`FRAMEWORK_PATCH_GUIDE.md`](FRAMEWORK_PATCH_GUIDE.md). Ordem recomendada dentro do método que lê `games_spoof.prop`:

```java
// 1) Leitura direta de Settings.Global (instantânea e sobrevive limpeza de dados)
String liveProp = Settings.Global.getString(
    context.getContentResolver(),
    "stomo_games_spoof_live_prop"
);
if (liveProp != null && !liveProp.isEmpty()) {
    parseAndApplyFromString(liveProp, packageName);
    return;
}

// 2) Consulta IPC ao vivo direto do provedor do app
try {
    Bundle props = context.getContentResolver().call(
        Uri.parse("content://com.android.stomo.spoofer.provider"),
        "getPropsForPackage",
        packageName,
        null
    );
    if (props != null && props.getBoolean("matched", false)) {
        applyBundleToBuildFields(props);
        return;
    }
} catch (Throwable ignored) {}

// 3) Fallback para /product/etc/assets/games_spoof.prop
```

## Publicação Automática de Release (GitHub Actions)

O repositório conta com dois workflows em `.github/workflows/`:

1. **[`release.yml`](.github/workflows/release.yml) — Publicação automática da release:**
   - Dispara automaticamente a cada **push** na branch `main`/`master` (atualiza a release `latest`), a cada **tag `v*`** (cria uma release versionada, ex: `v1.0.0`) ou **manualmente** via aba *Actions → Publish Release APK → Run workflow*.
   - Executa os testes unitários/Robolectric (`:app:testDebugUnitTest`).
   - Compila `:app:assembleRelease`.
   - Publica na aba **Releases** do GitHub:
     - `StomoSpoof-release.apk`
     - `privapp-permissions-com.android.stomo.spoofer.xml`
     - `StomoSpoof-release.apk.sha256`
2. **[`android-build.yml`](.github/workflows/android-build.yml) — CI para Pull Requests:**
   - Executa os testes e gera o APK de debug em PRs ou disparo manual.

### Assinatura permanente de release (recomendado)

Adicione em *Settings → Secrets and variables → Actions* uma das opções abaixo (prioridade na ordem listada):

**Opção 1 — Platform Key da ROM (recomendado para `/product/priv-app`):**

| Secret | Valor |
| :--- | :--- |
| `PLATFORM_PK8` | Chave privada `platform.pk8` em Base64 (DER ou PEM) |
| `PLATFORM_X509_PEM` | Certificado `platform.x509.pem` em Base64 (ou PEM puro) |

**Opção 2 — Keystore JKS/PKCS12:**

| Secret | Valor |
| :--- | :--- |
| `KEYSTORE_BASE64` | Sua keystore PKCS12/JKS (alias `upload`) convertida em Base64 (`base64 -w0 my-upload-key.jks`) |
| `STORE_PASSWORD` | Senha da keystore |
| `KEY_PASSWORD` | Senha da chave (`upload`) |

Sem Secrets configurados, o workflow gera uma chave temporária automaticamente para não quebrar a publicação.

### Criar uma release versionada

```bash
git tag v1.0.0
git push origin v1.0.0
```

## Compilação Local

```bash
# Testes unitários e Robolectric
./gradlew :app:testDebugUnitTest

# APK Debug
./gradlew :app:assembleDebug

# APK Release (defina KEYSTORE_PATH, STORE_PASSWORD e KEY_PASSWORD)
./gradlew :app:assembleRelease
```

## Idiomas Suportados

| Código | Idioma | Arquivo |
| :--- | :--- | :--- |
| Padrão (`en`) | English (fallback global) | `app/src/main/res/values/strings.xml` |
| `pt` | Português | `app/src/main/res/values-pt/strings.xml` |
| `es` | Español | `app/src/main/res/values-es/strings.xml` |

## Estrutura Principal

```text
├── .github/workflows/
│   ├── android-build.yml         # CI de PRs (testes + debug APK)
│   └── release.yml               # Release automática (testes + release APK + XML + SHA-256)
├── system-config/
│   └── privapp-permissions-com.android.stomo.spoofer.xml
├── app/src/main/
│   ├── java/com/example/
│   │   ├── MainActivity.kt       # Navegação adaptativa e MonetAmbientBackdrop
│   │   ├── data/                 # Parser .prop, SystemPropReader, SettingsGlobalBridge, SpoofRepository
│   │   ├── provider/             # SpoofPropProvider (ContentProvider exportado)
│   │   └── ui/                   # ViewModel, GlassComponents, Theme e telas Apps/Perfis/Provedor
│   └── res/
│       ├── raw/games_spoof_default.prop
│       ├── values{,-pt,-es}/strings.xml
│       └── xml/locales_config.xml
└── FRAMEWORK_PATCH_GUIDE.md      # Guia de integração com o framework.jar
```
