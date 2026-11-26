# Glyph Control — Nothing Phone (1)

Aplicativo simples, em português, para controlar as cinco regiões Glyph do Nothing Phone (1). Sem root, anúncios, conta ou permissão de internet.

## Baixar e instalar

Baixe **Glyph-Control-Phone1-v1.0.0.apk** na [última versão](https://github.com/mateusfrmacedo/glyph-control-phone1/releases/latest). Abra no telefone e permita a instalação por essa fonte quando o Android solicitar.

**Requer Phone (1), Nothing OS original e Android 14 ou superior.** Esta primeira versão usa a chave `test` do SDK oficial e depende da ativação abaixo. Instalar o APK sozinho não libera as luzes.

## Liberar o Glyph pelo computador

1. Em Configurações → Sobre o telefone, toque repetidamente no número da versão para ativar as opções do desenvolvedor.
2. Ative **Depuração USB**, conecte o telefone por USB e aceite a autorização na tela.
3. Baixe o [Android Platform Tools oficial](https://developer.android.com/tools/releases/platform-tools), extraia e abra um terminal nessa pasta.
4. No PowerShell, execute:

```powershell
.\adb.exe devices
.\adb.exe shell settings put global nt_glyph_interface_debug_enable 1
```

O primeiro comando deve mostrar o telefone como `device`. Se aparecer `unauthorized`, desbloqueie o aparelho e aceite a depuração.

5. Ative a interface Glyph nas configurações do telefone e reabra o aplicativo.

**A autorização de teste expira em 48 horas.** Repita o segundo comando e reabra o app quando necessário. Para revogar manualmente, execute o mesmo comando com `0` no lugar de `1`.

## Usar

- Marque as regiões desejadas e toque em **Ligar selecionadas**.
- **Apagar tudo** interrompe o efeito e apaga os LEDs.
- **Pulsar** alterna as regiões selecionadas entre acesas e apagadas.
- **Sequência** percorre as regiões selecionadas.
- Ajuste o controle de velocidade para os efeitos.

As seleções ficam salvas. Durante a iluminação o app mantém a tela ligada; ao sair do app, interrompe os efeitos e fecha a sessão Glyph. O app não oferece funcionamento em segundo plano nem sincronização com notificações ou música. Não é um produto oficial da Nothing.

## Compilar

Use JDK 21 e Android SDK 36:

```powershell
.\gradlew.bat assembleDebug lintDebug
```

Configure `ANDROID_HOME` ou um `local.properties` com `sdk.dir`. O APK estará em `app/build/outputs/apk/debug/app-debug.apk`. A versão disponível para download é assinada com uma chave de desenvolvimento; guarde sua própria chave se for distribuir atualizações.

## SDK e validação

Integração com o [Glyph Developer Kit oficial](https://github.com/Nothing-Developer-Programme/Glyph-Developer-Kit), SDK `glyph-matrix-sdk-2.0.aar`, obtido do commit `8ee807a9312a640b0d43051450924e3446bc1d78`. O arquivo do SDK pertence à Nothing; este projeto não atribui uma licença própria a ele.

A compilação e o Android Lint foram verificados. O controle físico dos LEDs ainda precisa ser validado no seu Phone (1); uma compilação bem-sucedida não comprova o funcionamento no aparelho.
