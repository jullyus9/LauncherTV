# Administração remota da LauncherTV

## Objetivo

Criar um painel web privado, controlado exclusivamente pelo proprietário, para administrar uma rede de dispositivos LauncherTV sem precisar operar cada TV localmente.

## Regras já definidas

- O administrador é o único que pode criar/adicionar créditos e conceder licenças.
- O cliente não compra, adiciona ou libera créditos dentro da launcher.
- 1 crédito corresponde a 30 dias de licença.
- Após confirmar o pagamento fora do aplicativo, o administrador escolhe o cliente/dispositivo e concede 30 dias, consumindo manualmente 1 crédito.
- Registrar cada concessão, administrador responsável, dispositivo, data de início, vencimento e saldo de créditos.
- O administrador pode cadastrar aplicativos, definir nome/ícone/pacote, organizar categorias e decidir em quais dispositivos ou grupos o aplicativo aparece.
- A launcher sincroniza a configuração autorizada e atualiza a tela sem exigir edição local.
- Aplicativos de terceiros já instalados podem ser listados e iniciados. Instalação, remoção ou bloqueio forçado de apps exigem permissões compatíveis com Android Enterprise/Device Owner ou MDM; não prometer controle silencioso em aparelhos comuns.

## Componentes planejados

1. **Painel web do proprietário:** autenticação forte, cadastro de clientes, dispositivos, grupos, catálogo de aplicativos e configurações de layout.
2. **Serviço/API:** autenticação por dispositivo, entrega de configuração assinada, validação de licença e registro de eventos.
3. **Banco de dados:** clientes, dispositivos, aplicativos, grupos, créditos, licenças, concessões e auditoria.
4. **Aplicativo Android:** identificação do dispositivo, pareamento seguro, sincronização periódica, cache da última configuração válida e apresentação apenas dos aplicativos autorizados.
5. **Controle de licença:** estado ativo/suspenso/expirado, vencimento e tolerância de indisponibilidade definida pelo administrador.

## Segurança obrigatória

- Não colocar senha mestra, chave privada ou segredo administrativo dentro do APK.
- Cada dispositivo deve possuir credencial própria revogável.
- API exclusivamente HTTPS; tokens com escopo e rotação.
- Ações administrativas devem ser autorizadas no servidor, não apenas escondidas na interface Android.
- Toda concessão ou alteração deve gerar histórico imutável.
- O dispositivo deve rejeitar configurações inválidas e preservar a última configuração válida.

## Implementação iniciada — branch feature/remote-admin-foundation

A primeira fundação técnica foi adicionada em `backend/`:
- API Node.js/Express com PostgreSQL e painel web inicial em `/admin`.
- Login administrativo com bcrypt/JWT, rate limit e restrição de origem.
- Cadastro de clientes, catálogo de apps, dispositivos e grupos.
- Pareamento de dispositivo por código de uso único com validade de 15 minutos.
- Direcionamento de aplicativos por dispositivo/grupo e publicação de revisão de configuração.
- Carteira de créditos; concessão transacional de 30 dias consumindo 1 crédito; trilha de auditoria.
- Workflow GitHub Actions para validar sintaxe e arquivos essenciais do backend.

**Limites atuais:** ainda não há implantação em domínio/servidor, integração do APK Android com o endpoint, tela completa de gestão de clientes/dispositivos, rotação de credenciais de dispositivo ou testes de segurança/produção. O pareamento gera token JWT por 30 dias; a gestão de tokens e revogação individual ainda precisa ser reforçada. Não usar com clientes ou TVs reais até concluir essas tarefas e uma revisão de segurança.

## Etapas de implementação

- **Etapa 1 — concluída nesta versão 1.2:** remover a descrição do aplicativo selecionado na área de destaque e manter ícone, nome e realce visual.
- **Etapa 2 — fundação criada em branch:** API, banco, autenticação administrativa, clientes, dispositivos, grupos e pareamento inicial; falta provisionar servidor/domínio e endurecer a gestão de credenciais.
- **Etapa 3 — base inicial criada:** painel com catálogo, categorias, clientes, grupos, direcionamento e publicação; faltam refinamentos de interface e gestão completa.
- **Etapa 4:** integrar a launcher Android à API, implementar pareamento no dispositivo, sincronização periódica, cache e atualização remota.
- **Etapa 5 — endpoints iniciais criados:** carteira, adição manual de créditos, concessão transacional de 30 dias e auditoria; faltam telas completas de histórico/licenças e testes.
- **Etapa 6:** testes em diferentes TV Boxes e validação das permissões disponíveis para instalação/remoção remota.

## Limite desta entrega

A versão 1.2 não contém ainda servidor, painel web, cadastro remoto de aplicativos ou licenciamento online. Esses recursos dependem da escolha e configuração de um backend seguro. Este documento registra o escopo para a implementação seguinte sem simular uma administração remota que ainda não existe.
