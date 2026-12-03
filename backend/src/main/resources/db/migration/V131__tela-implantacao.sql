-- Tela Gestão Escolar › Implantação: a escola cadastra a estrutura (unidades,
-- séries, turmas, professores, grade) por planilha. Convenção da seção 10 de
-- docs/permissoes.md: tela, módulo, teto e grupos padrão.
--
-- Teto só do DIRETOR, igual ao routesConfig. O backend também aceita ADMIN em
-- /implantacao/** (SecurityConfigurations), como em /anos-letivos/**.

INSERT INTO telas (codigo, nome, rota, exibir_menu, criado_em)
VALUES ('GESTAO_IMPLANTACAO', 'Implantação', '/gestao-escolar/implantacao', TRUE, NOW());

UPDATE telas SET modulo_id = (SELECT id FROM modulos WHERE codigo = 'GESTAO_ESCOLAR')
WHERE codigo = 'GESTAO_IMPLANTACAO';

INSERT INTO telas_perfis (tela_id, perfil_id)
SELECT t.id, p.id FROM telas t, perfis p
WHERE t.codigo = 'GESTAO_IMPLANTACAO' AND p.nome = 'DIRETOR';

-- Só os grupos padrão recebem tela nova; os personalizados foram restringidos
-- de propósito (seção 10).
INSERT INTO grupos_usuarios_telas (grupo_usuario_id, tela_id, criado_em)
SELECT g.id, tp.tela_id, NOW()
FROM grupos_usuarios g
JOIN telas_perfis tp ON tp.perfil_id = g.perfil_id
JOIN telas t ON t.id = tp.tela_id AND t.codigo = 'GESTAO_IMPLANTACAO'
WHERE g.padrao = TRUE;
