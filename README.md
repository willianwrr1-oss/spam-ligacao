# Chamadas PRO (projeto Escudo)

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

## Edição do número, backup e rolagem (v1.3.0)
- No **Teclado**, toque em qualquer ponto do número digitado para posicionar o cursor; os dígitos entram ali e o apagar remove o dígito antes do cursor. Segurar o apagar limpa tudo.
- Em **Contatos**, cada contato fora do Google mostra onde está (Só no aparelho, Chip (SIM) ou o nome da outra conta). O cartão "Backup na conta Google" mostra se a sincronização está ligada, permite ativar e sincronizar agora, e **copia para o Google** os contatos que estão só no aparelho, no chip ou em outra conta. Filtros: Todos, No Google, Fora do Google.
- **Barra de rolagem rápida** na lista de contatos: aparece ao rolar; arraste para saltar, com a letra no centro da tela.
- Novas permissões (instalação automática): READ_SYNC_SETTINGS e WRITE_SYNC_SETTINGS.

## Recentes, bloqueio e contatos (v1.4.0)
- **Recentes**: tocar em um número abre o resumo do histórico dele (total de chamadas, recebidas/feitas/perdidas/recusadas, tempo falado, primeira e última chamada, região pelo DDD, ocorrências no filtro do Escudo e as últimas ligações) com os botões **Ligar**, **Editar antes de ligar** (leva o número para o Teclado), **Salvar nos contatos** e **Bloquear…**.
- **Bloquear…** oferece: só este número; números que começam igual (você escolhe quantos dígitos depois do DDD); todo o DDD; linhas parecidas (empresa com vários números); e, para números de fora, todas as internacionais. Dá para escolher Bloquear ou Silenciar. A regra aparece em Filtro → Regras.
- **Novo contato** pergunta onde salvar (conta Google ou só neste aparelho) e, se já houver contato com o mesmo número ou nome, avisa e oferece abrir o cadastro atual para editar.
- Nova permissão: GET_ACCOUNTS (para listar as contas Google do aparelho).

## Navegação e ícone (v1.5.0)
- O app abre sempre no **Teclado**; ao voltar de mais de 1 minuto fora dele, também volta ao Teclado.
- O botão **voltar** do Android retorna à tela anterior (Teclado → Contatos → Ajustes → voltar → Contatos…); só fecha o app quando não há tela anterior. Dentro de Filtro, voltar sai de Regras/Histórico para Início.
- Ícone do app: telefone branco sobre fundo verde (opção B). Para trocar, altere `ic_background` em `res/values/colors.xml` e `res/drawable/ic_launcher_foreground.xml`.
