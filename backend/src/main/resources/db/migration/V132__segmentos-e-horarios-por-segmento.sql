-- Segmentos de ensino (Educação Infantil, Fundamental I, Fundamental II, Médio...).
--
-- O segmento é da série (o 7º ano é sempre Fundamental II); a turma chega a ele
-- por turma -> série -> segmento, sem coluna própria. Os horários passam a ser
-- de um segmento e de um turno: o Fundamental I da manhã e o da tarde têm
-- tempos diferentes. A grade da turma mostra os horários do segmento da série
-- dela no turno dela. Por enquanto os horários valem para todas as unidades.
--
-- Séries e horários que já existem ficam sem segmento (colunas anuláveis): a
-- escola classifica pelas telas ou pela planilha. Até lá a grade da turma
-- avisa que falta o segmento.

CREATE TABLE segmentos (
    id BIGSERIAL PRIMARY KEY,
    nome VARCHAR(100) NOT NULL,
    criado_em TIMESTAMPTZ,
    criado_por BIGINT,
    atualizado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    atualizado_por BIGINT,
    CONSTRAINT uq_segmentos_nome UNIQUE (nome)
);

CREATE TABLE segmentos_AUD (
    id BIGINT NOT NULL,
    rev INTEGER NOT NULL,
    revtype SMALLINT,
    nome VARCHAR(100),
    criado_em TIMESTAMPTZ,
    criado_por BIGINT,
    atualizado_em TIMESTAMPTZ,
    atualizado_por BIGINT,
    PRIMARY KEY (id, rev),
    CONSTRAINT fk_segmentos_aud_rev FOREIGN KEY (rev) REFERENCES revinfo(rev)
);

-- Os segmentos mais comuns já vêm cadastrados; a escola renomeia ou exclui.
INSERT INTO segmentos (nome, criado_em, atualizado_em) VALUES
    ('Educação Infantil', NOW(), NOW()),
    ('Ensino Fundamental I', NOW(), NOW()),
    ('Ensino Fundamental II', NOW(), NOW()),
    ('Ensino Médio', NOW(), NOW());

-- Série -> segmento
ALTER TABLE series ADD COLUMN segmento_id BIGINT;
ALTER TABLE series ADD CONSTRAINT fk_series_segmento FOREIGN KEY (segmento_id) REFERENCES segmentos(id);
CREATE INDEX idx_series_segmento ON series(segmento_id);
ALTER TABLE series_AUD ADD COLUMN segmento_id BIGINT;

-- Horário -> segmento + turno, e o tipo (AULA ou INTERVALO: o recreio aparece
-- na grade, mas não recebe aula).
ALTER TABLE horarios ADD COLUMN segmento_id BIGINT;
ALTER TABLE horarios ADD COLUMN turno VARCHAR(20);
ALTER TABLE horarios ADD COLUMN tipo VARCHAR(20) NOT NULL DEFAULT 'AULA';
ALTER TABLE horarios ADD CONSTRAINT fk_horarios_segmento FOREIGN KEY (segmento_id) REFERENCES segmentos(id);
CREATE INDEX idx_horarios_segmento_turno ON horarios(segmento_id, turno);
ALTER TABLE horarios_AUD ADD COLUMN segmento_id BIGINT;
ALTER TABLE horarios_AUD ADD COLUMN turno VARCHAR(20);
ALTER TABLE horarios_AUD ADD COLUMN tipo VARCHAR(20);

-- Telas de Segmentos (lista e cadastro), no mesmo lugar e com o mesmo teto das
-- de Séries. Convenção da seção 10 de docs/permissoes.md.
INSERT INTO telas (codigo, nome, rota, exibir_menu, criado_em) VALUES
    ('SEGMENTO_LISTA', 'Segmentos', '/segmento/lista', TRUE, NOW()),
    ('SEGMENTO_CADASTRO', 'Cadastro de segmento', '/segmento/cadastro', FALSE, NOW());

UPDATE telas SET modulo_id = (SELECT id FROM modulos WHERE codigo = 'ESTRUTURA_ESCOLAR')
WHERE codigo IN ('SEGMENTO_LISTA', 'SEGMENTO_CADASTRO');

INSERT INTO telas_perfis (tela_id, perfil_id)
SELECT t.id, p.id FROM telas t, perfis p
WHERE t.codigo IN ('SEGMENTO_LISTA', 'SEGMENTO_CADASTRO') AND p.nome IN ('ADMIN', 'DIRETOR');

-- Só os grupos padrão recebem tela nova; os personalizados foram restringidos
-- de propósito (seção 10).
INSERT INTO grupos_usuarios_telas (grupo_usuario_id, tela_id, criado_em)
SELECT g.id, tp.tela_id, NOW()
FROM grupos_usuarios g
JOIN telas_perfis tp ON tp.perfil_id = g.perfil_id
JOIN telas t ON t.id = tp.tela_id AND t.codigo IN ('SEGMENTO_LISTA', 'SEGMENTO_CADASTRO')
WHERE g.padrao = TRUE;

-- A grade da turma vira o jeito de cadastrar aulas: entra no menu.
UPDATE telas SET nome = 'Grade horária', exibir_menu = TRUE WHERE codigo = 'TURMA_DEFINIR_HORARIOS';
