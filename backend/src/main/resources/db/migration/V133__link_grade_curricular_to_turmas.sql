ALTER TABLE turmas
    ADD COLUMN grade_curricular_id BIGINT;

ALTER TABLE turmas
    ADD CONSTRAINT fk_turmas_grade_curricular
        FOREIGN KEY (grade_curricular_id) REFERENCES grades_curriculares(id);

CREATE INDEX idx_turmas_grade_curricular_id ON turmas(grade_curricular_id);

ALTER TABLE turmas_AUD
    ADD COLUMN grade_curricular_id BIGINT;
