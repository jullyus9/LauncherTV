# LauncherTV Remote API — fundação inicial

Serviço Node.js + PostgreSQL e painel web inicial. Esta é uma base de desenvolvimento, ainda não uma implantação pública pronta para clientes.

## Recursos presentes nesta etapa
- Login administrativo com senha armazenada em hash bcrypt e token JWT de curta duração.
- Proteção de cabeçalhos, limite de tentativas de login, CORS por origem e validação de entrada básica.
- Cadastro/listagem de clientes e catálogo de aplicativos.
- Carteira administrativa de créditos e registro de movimentações.
- Endpoint transacional para conceder exatamente 30 dias a um dispositivo, consumindo um crédito.
- Registro de auditoria para ações administrativas.
- Endpoint de configuração/licença para dispositivos já autenticados.

## Executar localmente
1. Instale Docker e Docker Compose.
2. Copie `.env.example` para `.env` e defina valores fortes e exclusivos.
3. Defina também `POSTGRES_PASSWORD` no ambiente do Compose.
4. Execute `docker compose up --build`.
5. Publique somente atrás de proxy HTTPS. O painel ficará em `/admin`.

Não exponha a porta do PostgreSQL. Não publique `.env`, tokens, senhas ou chaves. Use um domínio e certificados TLS antes de conectar dispositivos reais.

## Antes de produção
Esta fundação ainda requer: fluxo seguro de pareamento e emissão/rotação de credenciais por dispositivo; endpoints de gestão de grupos, atribuição de aplicativos e publicação de configuração; telas de concessão de créditos/licenças; migrações versionadas; testes automatizados; política de backup; proteção CSRF adequada ao método de sessão escolhido; monitoramento; revisão de segurança; e testes de carga/compatibilidade. O endpoint de configuração exige token de dispositivo, mas o provisionamento completo do token ainda não foi habilitado. Portanto, não conectar TVs reais nesta etapa.
