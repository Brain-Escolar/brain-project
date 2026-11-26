-- Tela Escola (/escola): nome da escola e cor do sistema (docs/permissoes.md, D56).
--
-- Teto: ADMIN e DIRETOR, como o Ano letivo. No routesConfig, a tela é um item
-- solto do menu do ADMIN e fica em Gestão Escolar no do DIRETOR; o módulo
-- gravado é o do DIRETOR, a única entrada com módulo (seção 6.5). Só o grupo
-- padrão do DIRETOR recebe a tela; o ADMIN não tem grupo e entra pelo teto.
--
-- O nome e a cor ficam em public.escolas (db/sistema/V2), não aqui: o login
-- precisa da cor antes de saber o schema. Como no seed da V121, o catálogo
-- não gera revisão no Envers.

INSERT INTO telas (codigo, nome, rota, exibir_menu, criado_em) VALUES
    ('ESCOLA', 'Escola', '/escola', TRUE, NOW());

UPDATE telas SET modulo_id = (SELECT id FROM modulos WHERE codigo = 'GESTAO_ESCOLAR')
WHERE codigo = 'ESCOLA';

INSERT INTO telas_perfis (tela_id, perfil_id)
SELECT t.id, p.id FROM telas t, perfis p
WHERE t.codigo = 'ESCOLA' AND p.nome IN ('ADMIN', 'DIRETOR');

-- Só os grupos padrão recebem tela nova; os personalizados foram restringidos
-- de propósito (seção 10).
INSERT INTO grupos_usuarios_telas (grupo_usuario_id, tela_id, criado_em)
SELECT g.id, tp.tela_id, NOW()
FROM grupos_usuarios g
JOIN telas_perfis tp ON tp.perfil_id = g.perfil_id
JOIN telas t ON t.id = tp.tela_id AND t.codigo = 'ESCOLA'
WHERE g.padrao = TRUE;
