-- Migration : ajoute une adresse e-mail (nullable) aux clients existants.
-- À exécuter une seule fois sur une base déjà inicialisée avec demo.sql.
ALTER TABLE clients ADD COLUMN email VARCHAR(255) NULL AFTER first_name;
