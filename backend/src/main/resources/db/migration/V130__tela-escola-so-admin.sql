-- Tela Escola (/escola) só para o administrador (docs/permissoes.md, D58).
--
-- A V129 deu a tela a ADMIN e DIRETOR. Agora o teto é só o ADMIN, que não tem
-- grupo e a recebe direto do teto (RP4). Sai a linha do DIRETOR no teto e sai
-- a tela de todo grupo que a tinha, padrão, personalizado ou individual: a
-- consulta da seção 5 já a ignoraria fora do teto, mas a tela de grupos
-- mostraria uma concessão que não vale.
--
-- No routesConfig a tela fica só no menu do ADMIN, como item solto, sem
-- módulo: o modulo_id volta a nulo (seção 6.5).
--
-- Como no seed da V121, o catálogo não gera revisão no Envers. A retirada dos
-- grupos também não: é uma mudança de regra, e não de uma escola.

DELETE FROM grupos_usuarios_telas
WHERE tela_id = (SELECT id FROM telas WHERE codigo = 'ESCOLA');

DELETE FROM telas_perfis
WHERE tela_id = (SELECT id FROM telas WHERE codigo = 'ESCOLA')
  AND perfil_id IN (SELECT id FROM perfis WHERE nome <> 'ADMIN');

UPDATE telas SET modulo_id = NULL WHERE codigo = 'ESCOLA';
