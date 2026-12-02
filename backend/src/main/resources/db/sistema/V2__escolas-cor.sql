-- Cor do sistema escolhida pela escola na tela Escola (/escola).
--
-- Guarda a chave da paleta (br.com.brain.escola.CorEscola); os tons de cada
-- cor ficam no frontend. Fica aqui, ao lado do nome, e não no schema da
-- escola, porque o seletor de escola do login precisa dela antes de saber o
-- schema. Toda escola começa no azul Brain.
ALTER TABLE public.escolas ADD COLUMN cor VARCHAR(20) NOT NULL DEFAULT 'AZUL';
