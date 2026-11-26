-- Tela de Usuários: ações de login — docs/permissoes.md, D53 a D55.
--
-- 1. Último acesso (D55): gravado a cada login, por senha ou Google. Fora do
--    Envers (cada login geraria uma revisão), então o _AUD não muda. Quem não
--    entrou desde esta versão fica com nulo: a tela mostra "Sem registro".
-- 2. O controle de login passa a cobrir o e-mail pessoal, para onde vão os
--    links de senha, e o reenvio da verificação vira a redefinição única (D53).

ALTER TABLE dados_autenticacao ADD COLUMN ultimo_acesso TIMESTAMP;

UPDATE controles
SET descricao = 'Desativar e reativar o login, enviar o link de senha e corrigir o e-mail pessoal para onde ele vai.'
WHERE codigo = 'USUARIO.LOGIN.GERENCIAR';
