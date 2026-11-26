-- Cor do sistema escolhida pela escola na tela Escola (/escola).
--
-- Guarda a cor que a escola escolheu, em #RRGGBB. Os outros tons (hover, fundo
-- claro, modo escuro) e o ajuste de contraste são calculados no frontend, ao
-- exibir. Fica aqui, ao lado do nome, e não no schema da escola, porque o
-- seletor de escola do login precisa dela antes de saber o schema. Toda escola
-- começa no azul Brain.
ALTER TABLE public.escolas ADD COLUMN cor VARCHAR(7) NOT NULL DEFAULT '#1E4BC8';
