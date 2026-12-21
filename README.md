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

## Edição completa de contatos (v1.6.0)
- Em **Contatos**, tocar em um contato e em **Editar** abre uma tela cheia dentro do app: prefixo, nome, nome do meio, sobrenome, sufixo, apelido, empresa e cargo, vários telefones, e-mails, endereços e sites (cada um com tipo), aniversário, notas, favorito e **toque personalizado** do contato. Também tem **Excluir contato**. Ao sair com alterações não salvas, o app pergunta se deseja descartar.
- Cada número do contato ganhou o botão **Editar antes de ligar** (leva o número para o Teclado).
- Edita o cadastro da conta Google (ou do aparelho, se não houver Google). Foto e grupos não são mexidos. Se o contato for só de mensageiro (WhatsApp etc.), abre o editor do sistema.

## Exemplo prático nas regras (v1.7.0)
- Em **Filtro → Regras**, ao criar ou editar uma regra, aparece o cartão **Exemplo prático** com números de verdade (ex.: (19) 99860-0853) mostrando o que a regra pega (✓) e o que não pega (✗).
- O exemplo muda ao vivo conforme você mexe nos campos: DDDs, início do número, dígitos iguais, quantidade, janela de minutos, horário, tipo de linha, expressão regular e a ação escolhida (bloquear, silenciar ou liberar).
- Código em `ui/RuleExample.kt` (`exemploRegra`).

## Chip nas chamadas (v1.8.0)
- Em **Recentes** (e nas "Últimas chamadas" do resumo do número), cada ligação mostra em qual chip foi recebida ou feita, ex.: "Recebida · 1m 20s · Chip 2". Só aparece em aparelho com 2 chips e se o registro da chamada trouxer a conta (chamadas antigas ou de outro app podem vir sem chip).
- No **Teclado**, os botões de chip mostram o número de cada um (ex.: "Chip 1 · (19) 99999-9999"). Se o Android não informar o número, aparece o botão **Informar o número de cada chip** para digitar uma vez; fica salvo no app.

## v1.8.1
- Em Recentes e no resumo do número, o chip da chamada agora vem com o número do chip (ou, se ele não for conhecido, a operadora): "Recebida · 1m 20s · Chip 2 · (19) 99999-9999".

## v1.8.2
- Ajustes → **Sobre** completo, como nos outros apps: versão, última atualização (data do build, `BuildConfig.BUILD_DATE`), compatibilidade, desenvolvedor Willian R Rocha, contato willian.wrr1@gmail.com com botão **Enviar e-mail**, novidades da versão e proteção de dados.

## Origem da chamada (v1.9.0)
- A tela de chamada recebida, a notificação e o resumo do número em Recentes mostram **"Origem provável: Campinas e região (SP)"**, deduzida só do DDD (offline, `PhoneUtil.origem` / `regiaoDoDdd`). É uma indicação aproximada: celular pode ter sido portado ou a pessoa pode estar em outra cidade. Números internacionais e ocultos não mostram origem.

## Análise da chamada recebida (v1.10.0)
- Com o telefone tocando, a tela mostra o cartão **Análise** (`ui/AnaliseChamada.kt`), só com dados do próprio aparelho: tipo de linha (celular, fixo, internacional, oculto), nome informado pela rede (CNAP, se vier), verificação da operadora (verificado / falhou / não informada), se está na agenda, histórico do número (total, atendidas, perdidas, última vez), números parecidos nas últimas 24 h, ocorrências no filtro e se começa igual ao seu número. Os **sinais de alerta** ficam no topo e o cartão fica vermelho quando há algum.
- Novo botão **Recusar e bloquear tudo que começa com (DDD + 5 dígitos)** que cria uma regra de início do número.
- Não consulta nenhum servidor nem base externa de pessoas.

## Chips no teclado (v1.11.0)
- Os botões de chip no teclado agora cabem na tela: cada um tem duas linhas (**Chip 1** em cima; embaixo o nome ou o número) e dividem a largura, sem cortar o texto.
- Em **Nome e número dos chips** (botão sob os chips) dá para digitar, por chip, o **nome** (ex.: Vivo, Claro) e/ou o **número**. Regra de exibição: se houver nome, mostra só o nome; sem nome, mostra o número; sem nenhum dos dois, mostra a operadora que o Android informar. Vale também em Recentes ("Chip 2 · Vivo") e na tela de chamada.

## v1.11.1
- Teclado: novo botão **Copiar número** ao lado do Colar (aparece quando há número digitado). Copia o número formatado, ex.: (19) 99860-0853, e mostra "Número copiado".

## Backup e restauração (v1.12.0)
- **Ajustes → Backup**: *Salvar backup* grava um arquivo `.json` (você escolhe onde, inclusive Google Drive) com as regras do filtro, o histórico do filtro e todos os ajustes (tema, cor, chips, rótulos e números dos chips, meu número, opções de proteção).
- *Restaurar* lê o arquivo e pergunta: **Substituir tudo** (troca regras, histórico e ajustes) ou **Mesclar regras** (acrescenta só as regras que ainda não existem, sem mexer em ajustes e histórico). Arquivo que não seja do Chamadas PRO é recusado.
- Não inclui contatos (ficam na conta Google). Código em `data/BackupRepo.kt`; `Store.substituirTudo` e `Store.mesclarRegras`.

## Máscara para escolher o grupo de dígitos (v1.13.0)
- Novo componente `ui/MascaraNumero.kt`: mostra o número com os dígitos fixos em destaque e o resto como **X** (ex.: (19) 99860-XXXX), um **controle deslizante** para escolher quantos dígitos ficam fixos e um **exemplo claro** do que a regra pega e do que não pega.
- Usado em **Bloquear…** (Recentes): "Números que começam igual" e "Linhas parecidas"; e no editor de regras: **Por início do número** (campo "Ou digite um número e escolha o grupo"), **Números parecidos** e **Parecido com o meu**. O exemplo prático do editor continua atualizando ao vivo.

## 1.13.1
- Ajustes de compatibilidade na máscara de números similares (arredondamento do controle e nome de variável).

## 1.13.2
- Corrige o build: faltava o import de TextButton na tela de Ajustes (diálogo de restaurar backup).

## 1.14.0
- Backup automático diário às 0h00 em pasta escolhida (lembrada pelo app), mantém os 7 últimos; botão "Fazer agora".

## 1.14.1
- Chamada recebida abre em tela cheia (também com tela bloqueada): a tela abre direto pelo serviço de chamadas; canal e notificação públicos na tela de bloqueio; Ajustes pede as permissões de tela cheia e sobreposição.

## 1.14.2
- Selo HD / Wi-Fi na tela da chamada e no Recentes (lê o que o Android registrou na chamada).

## 1.15.0
- Ajustes > Testar: simular ligação recebida (notificação, tela cheia e chamada atendida), com opção de esperar 10 s para testar com a tela bloqueada.

## 1.16.0
- Inteligência: avisa sobre ligações suspeitas que caem logo (pontuador que aprende, prefixos suspeitos, rajadas). Pergunta antes de bloquear; cada IA pode ser configurada para agir sozinha em Ajustes (desligado por padrão).

## 1.16.1
- Simulador: o botão Notificação não aparecia (o Android recusa o estilo de chamada sem tela cheia); agora usa notificação comum com Recusar/Atender e mostra erro se falhar.

## 1.16.2
- Simulador: vibração no ritmo de toque (para ao atender/recusar/fechar) e espera de 10 s corrigida com tela bloqueada (mantém o processador acordado).

## 1.17.0
- Novo visual da chamada (fundo roxo em degradê, ondas animadas ao redor da foto do contato, barra de deslizar para atender/recusar, grade de controles) mantendo origem, análise e bloqueios; Recentes com foto, busca e dia da semana.

## 1.18.0
- Teclado: chip Chip 1 / Chip 2 em barra no topo (sem Automático), botão Ligar com o chip escolhido, 4 estilos de teclado à escolha em Ajustes. Tela de ligação preta no modo noturno.

## 1.18.1
- Ajustes de compatibilidade de compilação (intervalo Long, vibrador, referência a seloDe).

## 1.18.2
- Corrige import de Column em Ajustes (erro de compilação).

## 1.19.0
- Aviso de golpe integrado à tela de chamada: faixa vermelha "Possível golpe" enquanto toca (só com sinais já conhecidos: grupo bloqueado, prefixo ruim, rajada) e, quando a ligação cai logo depois de atendida, a pergunta "Deseja bloquear?" aparece na própria tela de chamada (se ela já tiver fechado, volta a janelinha + notificação).
- Simulador mostra os dois avisos de exemplo (faixa ao tocar; cartão ao tocar em Desligar).

## 1.20.0
- Contatos redesenhado (opção C): faixa de Favoritos no topo, busca em pílula, botão flutuante para novo contato, menu dos três pontinhos (Conta Google e backup, Sincronizar agora, Atualizar lista). O cartão grande de backup virou uma faixa que só aparece quando há algo a resolver.
- Chamada rápida: botões 1 e 2 em cada contato (chip); ao tocar, pergunta "Ligar direto" ou "Editar número antes de ligar".
- Contatos que começam com número agora ficam no fim da lista, com ícone de pessoa.

## 1.21.0
- Detalhes do contato em tela cheia (perfil clássico): avatar grande, ações circulares (ligar, mensagem, vídeo, e-mail), telefones com botões de chip 1/2, informações e excluir.
- Editar contato com campos que se abrem: só nome, sobrenome e telefones aparecem de início; os demais entram pelos botões "+ Empresa, E-mail, Endereço, Site, Aniversário, Notas, Mais nomes, Toque". Tipo do telefone/e-mail ao lado do campo; botão Salvar preenchido.

## 1.21.1
- Editar contato: campos de nome (prefixo, meio, sufixo, apelido) só aparecem quando preenchidos ou escolhidos pelos botões "+".
- Detalhes: "Mensagem" pergunta SMS ou WhatsApp (abre a conversa com o número); novo botão "WhatsApp" com conversa, chamada de voz e chamada de vídeo (usa a ligação que o WhatsApp registra no contato; se não houver, abre a conversa).

## 1.21.2
- Editar contato fiel ao layout "campos que se abrem": sem títulos de seção, tipo do telefone/e-mail em caixa própria ao lado do campo, botões "+" quebrando linha, remover só aparece quando há mais de um telefone.

## 1.21.3
- Corrige erro de compilação (import indevido) na tela de editar contato.

## 1.22.0
- Contatos no layout "Painel com abas": abas Todos/Favoritos/No Google/Fora, busca e novo contato no cabeçalho, cada contato em cartão que expande com Chip 1, Chip 2, WhatsApp, SMS e Detalhes. Removidos a faixa de favoritos e o botão flutuante.

## 1.22.1
- Recentes: o canto direito mostra data e horário (dd/MM e HH:mm) em vez de dia da semana.

## 1.23.0
- Filtro (Início) no layout "Escudo central": escudo grande com anel e status "Protegido", interruptor logo abaixo, contadores compactos centralizados e gráfico de 7 dias reduzido.

## 1.23.1
- Contatos: removida a seta que expandia o cartão; tocar no contato abre direto a tela de detalhes.

## 1.24.0
- Novo tema "Cyber" (Ajustes > Aparência): escuro azulado com destaque ciano.
- Barra inferior flutuante com cantos arredondados e sombra; o Teclado fica no centro, em destaque (ordem: Recentes, Contatos, Teclado, Filtro, Ajustes).

## 1.25.0
- Filtro no visual novo: abas Início/Regras/Histórico em barra segmentada, escudo com ondas de radar animadas (quando ativo), atalhos "Nova regra" e "Histórico" e contagem de ameaças neutralizadas hoje.

## 1.25.1 – corrige import da animação do radar (animateFloat)

## 1.26.0 – Recentes no novo estilo: filtros por tipo (com contagem), grupos Hoje/Ontem, cartões arredondados e botão de ligar direto na linha

## 1.27.0 – Regras no novo estilo: resumo (ativas/ocorrências/total), filtros por ação, cartões com faixa colorida

## 1.28.0 – Ajustes no novo estilo (cartão de abertura, rótulos de seção, cartões mais arredondados); workflow: checkout@v5 e setup-java@v5

## 1.29.0 – Teclado: novo estilo "Moderno" (cartões arredondados com contorno suave), escolhido em Ajustes > Teclado do discador; os 4 estilos anteriores continuam

## 1.30.0 – Tela de chamada: novo visual "Cyber" (fundo azul-escuro, ondas e destaques ciano, botões arredondados), escolhido em Ajustes > Tela de chamada; o roxo clássico continua como padrão

## 1.31.0 – Início, Motor de regras e Ajustes refeitos seguindo o protótipo: Início com cabeçalho e engrenagem, radar com varredura (toque liga/desliga), pílulas Simular/Nova regra/Discar, painel Bloqueios 7d + Eficiência + Motor IA; Regras com botão Criar e "Testar um número"; Ajustes com Nível de rigor (Equilibrado/Rigoroso/Fortaleza), backup no topo e status dos serviços

## 1.31.1 – Regras: devolvido o ícone do tipo em cada cartão; Backup: removido o botão manual "Salvar backup" (fica o automático diário às 0h00, Fazer agora e Restaurar)

## 1.31.2 – Visual da tela de chamada: miniaturas de Roxo/Cyber em Ajustes, Cyber mais marcante (fundo azul-petróleo e anel ciano na foto) e a simulação mostra qual visual está em uso

## 1.31.3 – Simulação de chamada agora usa o mesmo layout da tela real (avatar, textos, análise, botões de recusar/bloquear, grade de controles e teclado); só aparece o rótulo "SIMULAÇÃO" no topo

## 1.31.4 – Início: o radar agora gira a volta inteira (o gradiente angular ficava parado e só aparecia em 1/4 do círculo; agora gira junto com o arco)

## 1.32.0 – Ajustes: botão "Organizar" no topo; cada bloco ganha setas ▲▼ para mudar de posição, com "Restaurar ordem padrão". A ordem fica salva (entra no backup) e "Sobre" permanece no fim

## 1.33.0 – Três tipos novos de regra: "Já liguei para o número" (libera retorno de quem você ligou nos últimos N dias, via registro de chamadas), "Faixa de números" (de um número até outro) e "Por chip" (bloqueia/silencia ligações recebidas no chip 1 ou 2, com opção de valer também para contatos). Todos entram no exemplo prático, no Testar e no backup

## 1.33.1 – Recentes: segurar o número no resumo da chamada copia o número (só dígitos, com aviso). Nome do contato: quando o registro de chamadas não traz o nome, o app procura na agenda (inclusive contatos salvos com 0 na frente, ex.: 035999462921); a mesma busca vale para o filtro saber se o número é da agenda

## 1.33.2 – Recentes abre na hora de novo: a lista aparece direto do registro e os nomes que faltam (contatos salvos com 0 etc.) são completados depois, em segundo plano, com cache de 2 minutos

## 1.33.3 – Recentes: nomes da agenda guardados no aparelho (NomesCache). A lista abre na hora já com os nomes da última vez e a agenda é conferida em segundo plano, atualizando de 25 em 25 linhas

## 1.34.0 – Regras: tipos com mais de uma regra aparecem agrupados num cartão recolhível (nome do tipo, quantas regras, quantas ativas e ocorrências); tocar abre/fecha. Tipos com uma só regra continuam como cartão normal

## 1.34.1 – Notificação de chamada sem banner quando o celular está em uso: usa um canal discreto (importância baixa), só visível ao puxar a cortina; com a tela bloqueada ou apagada continua o canal alto com tela cheia. A tela de chamada em si não mudou

## 1.34.2 – Chamada recebida: com o celular em uso (desbloqueado e tela ligada) aparece só o banner da notificação com Atender/Recusar (não toma a tela, útil durante outra ligação como a do WhatsApp); tocar no banner abre a tela cheia. Com a tela bloqueada ou apagada abre a tela cheia. Ligações feitas pelo app continuam abrindo a tela de chamada direto. Chamada em andamento fica só na cortina

## 1.34.3 – Filtro > Histórico e Atividade recente (Início) mostram o nome do contato da agenda (com o número ao lado do motivo); a busca usa o NomesCache e roda em segundo plano. O resumo ao tocar numa chamada do histórico também mostra o nome

## 1.35.0 – "Fora da agenda" por chip
- A regra "Fora da agenda" ganhou a escolha do chip: **Ambos**, **Chip 1** ou **Chip 2**. Com um chip escolhido, só as ligações recebidas nele de números fora da agenda são bloqueadas/silenciadas; no outro chip tudo continua chegando normalmente.
- Regras antigas continuam valendo para os dois chips (o padrão é "Ambos").

## 1.35.1 – Chamada recebida só como notificação
- Toda chamada recebida aparece só na notificação do Android (banner com o celular desbloqueado, tela de bloqueio quando bloqueado), com Atender e Recusar. Não abre mais a tela cheia sozinha, nem com o celular bloqueado.
- A tela cheia abre ao tocar na notificação ou ao desbloquear o celular com a chamada ainda tocando/em andamento (uma vez por chamada). Chamadas feitas por você continuam abrindo a tela cheia direto.

## 1.35.2 – Banner da chamada recebida voltou a aparecer
- Na 1.35.1 a notificação de chamada recebida deixou de ser exibida: o Android recusa o estilo "CallStyle" de chamada recebida quando não há tela cheia nem serviço em primeiro plano, e o erro era engolido. Agora a chamada recebida usa uma notificação comum de prioridade alta, com os botões Recusar e Atender.

## 1.35.3 – Banner da chamada recebida fica até atender/recusar
- Com o celular desbloqueado, o banner sumia em poucos segundos (o Android só mantém o banner fixo quando a notificação tem intent de tela cheia). Agora, com o celular em uso, a chamada recebida volta ao estilo de chamada com intent de tela cheia: o Android não abre a tela cheia (aparelho em uso), mostra o banner e o mantém até você atender ou recusar.
- Com o celular bloqueado ou a tela apagada continua a notificação comum, sem tela cheia automática.

## 1.36.0 – Update pelas Releases do GitHub
- Novo item **Atualização** em Ajustes, com o botão **Update**: abre a página com a versão instalada, a última verificação, "Verificar agora", a nova versão (data, tamanho e novidades) com **Atualizar agora**, **Agora não** e **Ignorar esta versão** (depois vira "Voltar a avisar"), e a **Busca automática** (só quando eu pedir, ao abrir o app, uma vez por dia ou por semana, com horário).
- Quando há versão nova (e não ignorada), um selo verde com "!" amarelo e halo que pulsa aparece no item Ajustes da barra e no cartão (parado se as animações do Android estiverem desligadas).
- "Atualizar agora" baixa o APK dentro do app (só https, com barra de progresso) e abre o instalador do Android. Antes, o app confere o pacote, a versão e a assinatura. Se falhar, mostra o motivo e oferece "Baixar pelo navegador".
- A primeira instalação com este recurso precisa ser manual (a 1.36.0 baixada pelo navegador ou pelo Actions). As seguintes passam a ser dentro do app. O Android pede uma vez a permissão "Instalar apps desconhecidos" para o Chamadas PRO e sempre a confirmação final.
- Novas permissões: INTERNET e REQUEST_INSTALL_PACKAGES. O resto do app continua funcionando sem internet; ela é usada só para o Update.
- Workflow: depois de compilar, publica uma Release `v<versionName>-<versionCode>` (ex.: v1.36.0-70) com `ChamadasPRO.apk` e as novidades desta seção do README, tenta o Gradle até 4 vezes e imprime o SHA-256 da assinatura no resumo.
- Regras do Update: o **versionCode precisa sempre crescer** a cada versão; o applicationId não muda; **a chave de assinatura (`app/escudo.jks`) nunca pode ser trocada**; o repositório precisa ser público para o app ler a Release sem login. Fazer a atualização também na cópia da Pasta Segura, se houver.

## 1.36.1 – Update: limpeza e avisos
- O APK baixado (`cache/update/ChamadasPRO.apk`) é apagado toda vez que o app abre (só se não houver download em andamento), valendo para instalação concluída e para desistência. Um APK rejeitado na conferência (outro pacote, versão não mais nova, assinatura diferente) é apagado na hora.
- A barra de progresso passa a atualizar no máximo a cada ~250 ms.
- A página Update ganhou o cartão "Bom saber": download dentro do app, primeira instalação manual, confirmação final do Android e a cópia separada da Pasta Segura.

## 1.36.2 – Chamada com a tela bloqueada e rótulo do filtro em Recentes
- Com o celular bloqueado ou a tela apagada, a chamada recebida volta a abrir em tela cheia por cima do bloqueio (acende a tela). Na 1.35.x só havia a notificação comum, que no bloqueio vibra mas não acende a tela nem aparece como popup. Com o celular desbloqueado nada muda: banner fixo com Atender/Recusar, e a tela cheia abre ao tocar.
- Recentes: chamadas que o filtro bloqueou ou silenciou agora aparecem como "Bloqueada pelo filtro" / "Silenciada pelo filtro" (cruzando o histórico do filtro, mesmo número e horário próximo). O Android registra a chamada rejeitada pelo filtro como "Recusada", o que parecia ligação recebida.

## 1.36.3 – Regra por chip: identificação mais robusta
- O chip da chamada passa a ser descoberto por `SimRepo.slotDe`: chave completa da conta, depois id/subscrição conhecidos e, por fim, a subscrição direto no Android (`getSubscriptionId` + `getActiveSubscriptionInfo`). Antes só valia a chave completa.
- Quando há regra por chip ativa e o Android não informa de qual chip veio a chamada, o Histórico do filtro registra "Nenhuma regra aplicada (chip da chamada não identificado)", para deixar claro por que a regra não agiu.

## 1.36.4 – Correção de compilação
- Corrigido o erro de compilação em `RecentsScreen.kt` (rótulo "Bloqueada/Silenciada pelo filtro") que quebrou a 1.36.2 e a 1.36.3. O conteúdo da 1.36.3 (identificação do chip) segue igual.
