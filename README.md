# Glyph Control — Nothing Phone (1)

Controle da traseira por toque, efeitos de luz e reações a som, música e movimento. Interface em português, com a foto de referência dos LEDs apagados, recorte transparente e ícone fornecidos pelo proprietário deste projeto. Somente os títulos usam NDot 55, a fonte pontilhada da Nothing. Abas, botões e demais textos usam a fonte padrão do Android para leitura. A fonte mantém seu copyright original, conforme FONT-NOTICE.md.

## Instalar a versão 2.1

[**Baixar o APK mais recente**](https://github.com/mateusfrmacedo/glyph-control-phone1/releases/latest). Instale sobre a versão anterior para atualizar. Requer Nothing Phone (1), Android 14+ e a liberação do SDK Glyph abaixo.

## Liberar os LEDs

Ative as opções do desenvolvedor e a depuração USB no telefone. Conecte-o ao computador e aceite a autorização. Baixe o [Android Platform Tools oficial](https://developer.android.com/tools/releases/platform-tools), abra o PowerShell na pasta extraída e execute:

```powershell
.\adb.exe devices
.\adb.exe shell settings put global nt_glyph_interface_debug_enable 1
```

O aparelho deve aparecer como `device`, não `unauthorized`. Ative a interface Glyph nas configurações do telefone. Abra o app ou use **Configurações → Reconectar Glyph**.

Esta versão utiliza a chave de teste oficial `test`. A liberação expira em **48 horas**; repita o comando quando necessário. Para revogar, use `0` em vez de `1`. Não requer root.

## Controle

Toque nas faixas da fotografia para alternar as regiões: câmeras, diagonal, arco central, barra inferior e ponto. Há controles equivalentes por nome em Configurações, além de Ligar tudo, Apagar e ajuste de brilho. O arco usa quatro canais e a barra usa oito; as animações podem comandá-los separadamente. O ponto vermelho da câmera não faz parte do controle Glyph oferecido aqui.

Quando o SDK não está autorizado ou o aparelho não é compatível, a interface identifica a **prévia visual**. As luzes desenhadas indicam o comando solicitado, não uma leitura dos LEDs físicos.

## Efeitos

- **Luz:** respirar, órbita, cometa, encher a barra, batimento, chuva de luz, alternar e SOS.
- **Som ambiente:** intensidade e palmas, usando o microfone.
- **Música do celular:** equalizador de graves/médios/agudos e reação às batidas, usando captura do áudio interno.
- **Movimento:** nível, direção da inclinação e sacudir, usando o acelerômetro.

Velocidade, brilho e sensibilidade podem ser ajustados. Selecionar um efeito substitui o anterior. Tocar em uma faixa retorna ao controle manual.

### Reagir à música

Autorize o áudio e a solicitação de compartilhamento apresentada pelo Android. O app usa `AudioPlaybackCapture`, analisa o PCM na memória e não solicita imagens da tela. Em seguida, abra seu player e toque a música. Também funciona com fones quando o player permite a captura.

**Alguns aplicativos e conteúdos protegidos bloqueiam a captura.** Nesses casos, não há como garantir reação à música interna. O app informa ausência de sinal; Som ambiente é uma alternativa para música no alto-falante. O Android também pode encerrar a captura ao bloquear a tela, exigindo nova autorização. Cancelar ou revogar o compartilhamento encerra o efeito de música.

## Configurações → Flashes ocasionais

Ative **Flashes ocasionais**, com uma ou ambas as formas de disparo:

- **Por intervalo:** escolha um número fixo de minutos.
- **Sortear o intervalo:** escolha mínimo e máximo; um novo intervalo é sorteado após cada disparo por tempo.
- **Ao mover / sacudir:** movimentos rápidos disparam uma pequena sequência aleatória. Há 5 segundos de pausa entre disparos por movimento.

Os intervalos aceitam números inteiros de **1 a 1440 minutos**. Toque em **Salvar configurações** após editar; se o modo já estiver ativo, o ciclo é reiniciado com os novos valores. O primeiro disparo por tempo acontece depois do intervalo escolhido. O movimento não altera o horário do próximo disparo por tempo. Desativar o modo cancela os disparos e apaga as luzes. As preferências ficam salvas; os efeitos não reiniciam automaticamente após Forçar parada, encerramento pelo sistema ou reinicialização do telefone.

Esse é um modo próprio: ativar outro efeito substitui os flashes ocasionais.

### Personalizar cada disparo

Em **Configurações → Personalizar flashes**, escolha:

- **Regiões permitidas:** câmeras, diagonal, arco central, barra inferior e ponto. Nenhum efeito usa as regiões desmarcadas.
- **Combinação de regiões:** usar todas as marcadas ou sortear uma combinação não vazia em cada disparo.
- **Efeitos para sortear:** piscar juntas, respirar, alternar luzes, percorrer luzes e preencher luzes. É necessário marcar pelo menos um.
- **Duração de cada pulso:** 100 a 2000 ms.
- **Pausa entre pulsos:** 100 a 2000 ms.
- **Quantidade:** 1 a 10 pulsos por disparo.
- **Brilho próprio:** 1 a 100%, independente do brilho dos outros efeitos.

**O efeito também é sorteado a cada disparo**, tanto por tempo quanto por movimento. Enquanto o mesmo ciclo está ativo, duas ou mais opções evitam repetir o efeito anterior. A combinação sorteada de regiões permanece a mesma durante os pulsos desse disparo. A animação reinicia em cada pulso; use uma duração maior para ver melhor os percursos.

Toque em **Salvar** no diálogo para guardar essas opções. As alterações valem para os próximos disparos e encerram uma sequência que estiver em andamento, sem reiniciar o contador do intervalo.

**Testar flash agora** executa imediatamente uma sequência com as opções salvas e mostra a aba Controle. Se os flashes ocasionais já estiverem ativos, o agendamento continua; um disparo que vencer durante o teste aguarda o fim da sequência. Se estavam desativados, o teste termina apagando as luzes e encerrando o serviço. O teste substitui outro efeito que esteja ativo. O botão Parar também cancela o teste.

Exemplo: permita apenas arco e barra, marque Respirar e Percorrer luzes, defina 2 pulsos de 1000 ms, pausa de 300 ms e brilho de 40%. A cada intervalo, o app sorteia um desses efeitos respeitando essas escolhas.

## Continuar ao minimizar

**Manter ativo ao minimizar** vem ativado. Um serviço em primeiro plano com notificação e botão **Parar** mantém o motor de efeitos independente da tela do aplicativo. Ele foi verificado no emulador ao ir para a tela inicial. Sensores e efeitos usam um bloqueio parcial de CPU enquanto ativos; isso aumenta o consumo da bateria.

O Android e o Nothing OS podem impor restrições adicionais. O SDK oficial documenta uma limitação de primeiro plano, e os relatos no repositório variam por versão do sistema. Portanto, **o controle físico Glyph com a tela apagada ainda exige teste no seu Phone (1)**. Um serviço em execução não comprova que o sistema aceitou os comandos para os LEDs. Forçar parada ou parar o serviço pelo Android encerra sua execução. Se desativar Manter ativo ao minimizar, sair da tela encerra efeitos e sensores.

Para encerrar normalmente e apagar, use **Parar** no aplicativo ou na notificação.

## Privacidade e permissões

- Sem permissão de internet, anúncios, login ou envio de dados.
- Microfone somente nos modos de som; áudio interno somente após consentimento do Android nos modos de música.
- Áudio analisado na memória; nenhuma gravação ou imagem de tela é salva.
- Acelerômetro ativo apenas nos modos de movimento ou quando armado para os flashes ocasionais.
- Notificação e serviço em primeiro plano tornam visível a execução fora da tela.

## Compilar e verificar

Use JDK 21, Android SDK 36 e configure `ANDROID_HOME` ou `local.properties` com `sdk.dir`:

```powershell
.\gradlew.bat assembleDebug lintDebug testDebugUnitTest
```

APK: `app/build/outputs/apk/debug/app-debug.apk`. A Release usa a mesma chave de desenvolvimento local da versão 1.0, permitindo atualizar essa instalação. A chave privada não está no repositório. Os APKs gerados em outras máquinas ou pelo GitHub Actions usam suas próprias chaves de desenvolvimento e podem exigir desinstalar a instalação anterior.

Há testes de limites dos canais, silêncio, separação de frequências, máscara manual, inclinação, flashes e intervalos. Compilação, Lint e testes passaram. Verificações de interface e serviço foram feitas no emulador; **não estabelecem funcionamento dos LEDs, microfone, captura musical ou sensores em um telefone físico**.

## Referências

- [Glyph Developer Kit oficial](https://github.com/Nothing-Developer-Programme/Glyph-Developer-Kit). SDK incluído: `glyph-matrix-sdk-2.0.aar`, commit de origem `8ee807a9312a640b0d43051450924e3446bc1d78`.
- [Discussão de execução em segundo plano](https://github.com/Nothing-Developer-Programme/Glyph-Developer-Kit/issues/11).
- [Captura de áudio no Android](https://developer.android.com/media/platform/av-capture).
- [Tipos de serviço em primeiro plano](https://developer.android.com/develop/background-work/services/fgs/service-types).

Projeto independente, sem vínculo com a Nothing. O SDK e as imagens mantêm os direitos de seus respectivos titulares; nenhuma licença própria é atribuída a esses arquivos.
