# Guia de Coerência — Stomo Engine (`framework.jar`)

## Fluxo de Dados em Tempo de Execução

1. **`/product/etc/assets/games_spoof.prop` (Padrão do Sistema):**
   - Contém o catálogo de perfis fixos (`[profile.*]`) e os vínculos iniciais (`[map]`).
   - Perfis fixos vindos desse arquivo ficam protegidos contra exclusão no app.
2. **Aplicativo Stomo Spoof (`/system/priv-app`):**
   - Carrega os perfis e vínculos padrão de `/product/etc/assets/games_spoof.prop`.
   - Permite que o usuário altere o perfil de qualquer app da lista, remova o spoof de apps pré-mapeados ou crie perfis temporários.
   - Salva as alterações em:
     1. **`Settings.Global` (`stomo_games_spoof_live_prop` e `stomo_games_spoof_user_state`)** — sobrevive à limpeza de dados do app quando instalado em `/product/priv-app` com `WRITE_SECURE_SETTINGS`.
     2. **`ContentProvider` (`content://com.android.stomo.spoofer.provider`)** — entrega ao vivo via `call("getPropsForPackage")` ou stream completo em `/raw`.

## Integração no `stomo-builder` (`framework.jar`)

No método que lê `/product/etc/assets/games_spoof.prop` dentro do `framework.jar`:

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

// 3) Fallback para o arquivo padrão /product/etc/assets/games_spoof.prop
```

## Confirmação ao Vivo na Aba Provedor (Opcional)

Para a aba **Provedor** confirmar que o `framework.jar` está executando os spoofs e exibir exatamente de qual fonte ele leu, grave estas chaves em `Settings.Global` logo após aplicar o perfil (quando o processo tiver permissão `WRITE_SECURE_SETTINGS`):

```java
// source: "settings_global" | "content_provider" | "product_prop"
ContentResolver cr = context.getContentResolver();
Settings.Global.putString(cr, "stomo_games_spoof_fw_status", "active");
Settings.Global.putString(cr, "stomo_games_spoof_fw_source", usedSource);
Settings.Global.putString(cr, "stomo_games_spoof_fw_last_pkg", packageName);
Settings.Global.putString(cr, "stomo_games_spoof_fw_last_profile", profileId);
Settings.Global.putString(cr, "stomo_games_spoof_fw_last_ts", String.valueOf(System.currentTimeMillis()));
```

