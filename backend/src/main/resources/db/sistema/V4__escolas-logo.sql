-- Logomarca da escola (tela Escola, docs/permissoes.md, D58). Guarda a chave
-- do arquivo no S3, e não a URL: quem lê recebe um link temporário. Nula
-- quando a escola não enviou logomarca; aí o sistema mostra só o nome.
ALTER TABLE public.escolas ADD COLUMN logo_chave VARCHAR(255);
