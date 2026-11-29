# Escudo — telefone com filtro anti fraude (etapas 1 e 2)

App Android que funciona como **telefone padrão** (teclado, recentes, contatos, tela de chamada) e filtra ligações recebidas por regras: DDD, início do número, número exato, oculto, fora da agenda, números parecidos (empresas que trocam de número), insistência, parecido com o seu, horário, tipo de linha, internacional, verificação da operadora e expressão regular. Cada regra pode **bloquear**, **silenciar** ou **liberar**.

- Pacote: `com.willian.escudo` · minSdk 29 · targetSdk 34
- Stack: Kotlin 2.0.20, AGP 8.5.2, Gradle 8.9, JDK 17, Compose BOM 2024.09.00 (Material 3)
- Build: GitHub Actions (`.github/workflows/build-apk.yml`), artefato `Escudo-apk`
- Assinatura fixa: `app/escudo.jks` (alias `escudo`). Não trocar, senão o app não atualiza por cima.

## Como gerar o APK
1. Suba esta pasta para um repositório no GitHub (branch `main`).
2. Aba **Actions** → rodar **Build APK** (ou fazer um push).
3. Baixar o artefato `Escudo-apk`.

## Como ativar no celular
Abrir o app → **Ativar filtro de chamadas** → aceitar que o Escudo seja o app de identificação e filtro de chamadas. Depois, permitir Contatos e Notificações.

## Ordem de decisão
Filtro desligado → contato da agenda (se ligado) → regras **Liberar** → **Bloquear** → **Silenciar** → liberar.

## Limites conhecidos
- A regra "Verificação falhou" depende de a operadora enviar a verificação da chamada ao Android.
- Código entregue sem compilação local e sem teste em aparelho; o primeiro build no Actions mostra eventuais erros (procurar linhas `e: `).

## Etapa 2 — telefone padrão
- **Teclado** com colar número, sugestões da agenda e abertura por links `tel:` de outros apps.
- **Recentes** (registro de chamadas do aparelho): ligar de volta, salvar contato, bloquear número.
- **Contatos**: busca, ligar, mensagem, editar (editor do sistema), excluir e **novo contato salvo na conta Google** (sincroniza com Gmail/Contatos Google) ou só no aparelho.
- **Tela de chamada** própria (atender, recusar, recusar e bloquear, mudo, teclado DTMF, viva-voz, espera, segunda chamada) e notificação com Atender/Recusar/Desligar.
- Ative em Teclado ou Ajustes → **Definir como padrão**. O filtro de chamadas (etapa 1) continua independente e pode ficar ativo junto.
- Permissões: Contatos (ler/gravar), Registro de chamadas, Fazer ligações, Notificações.

## Dois chips (dual SIM)
- No **Teclado**, aparece uma linha com *Automático* e um botão por chip (ex.: "Chip 1 · Vivo"). A escolha vale para todas as ligações feitas pelo app (teclado, recentes, contatos) até você trocar.
- Nas **chamadas recebidas** (tela e notificação), o app informa em qual chip a ligação chegou, e o número do chip quando o Android o fornece.
- Precisa das permissões Telefone/Números de telefone; o teclado oferece o botão "Escolher o chip da ligação" quando elas faltam.
