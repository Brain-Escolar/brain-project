-- A cor do sistema passa a ser livre, em #RRGGBB, e não mais a chave de uma
-- paleta fechada (tela Escola, docs/permissoes.md, D56). A V2 criou a coluna
-- para a chave e já rodou em banco local, então não pode mudar (o Flyway
-- confere o checksum): a troca vem aqui.
--
-- Cada chave vira o hex da cor dela, o mesmo das sugestões do frontend
-- (styles/coresEscola.ts), e a escola continua com a mesma cor. Um hex já
-- gravado fica, em maiúsculas; qualquer outra coisa volta ao azul Brain.
ALTER TABLE public.escolas ALTER COLUMN cor DROP DEFAULT;

UPDATE public.escolas SET cor = CASE
    WHEN cor LIKE '#______' THEN UPPER(cor)
    WHEN cor = 'AZUL_MARINHO' THEN '#1E3A8A'
    WHEN cor = 'INDIGO' THEN '#4F46E5'
    WHEN cor = 'ROXO' THEN '#7E22CE'
    WHEN cor = 'VINHO' THEN '#9F1239'
    WHEN cor = 'LARANJA' THEN '#C2410C'
    WHEN cor = 'VERDE' THEN '#15803D'
    WHEN cor = 'VERDE_AGUA' THEN '#0F766E'
    WHEN cor = 'GRAFITE' THEN '#3F3F46'
    ELSE '#1E4BC8'
END;

ALTER TABLE public.escolas ALTER COLUMN cor TYPE VARCHAR(7);
ALTER TABLE public.escolas ALTER COLUMN cor SET DEFAULT '#1E4BC8';
