-- A taxa e a unidade da taxa de um fornecedor deixam de ser obrigatórias.
-- A aplicação já o faz no arranque (DemandOptionalFieldsMigration); este script fica para
-- aplicar à mão, se preciso. Idempotente.

ALTER TABLE suppliers ALTER COLUMN rate_per_hour DROP NOT NULL;
ALTER TABLE suppliers ALTER COLUMN rate_unit DROP NOT NULL;
