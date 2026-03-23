-- ─────────────────────────────────────────────────────────────────────────────
-- DPI System — PostgreSQL initialisation
-- Runs once on first container boot via /docker-entrypoint-initdb.d/
-- Creates one database per service + grants all privileges to dpi_user
-- ─────────────────────────────────────────────────────────────────────────────

-- dpi-engine
CREATE DATABASE enginedb;
GRANT ALL PRIVILEGES ON DATABASE enginedb TO dpi_user;

-- signature-service
CREATE DATABASE signaturedb;
GRANT ALL PRIVILEGES ON DATABASE signaturedb TO dpi_user;

-- firewall-service
CREATE DATABASE firewalldb;
GRANT ALL PRIVILEGES ON DATABASE firewalldb TO dpi_user;

-- alert-service
CREATE DATABASE alertdb;
GRANT ALL PRIVILEGES ON DATABASE alertdb TO dpi_user;

-- notification-service
CREATE DATABASE notificationdb;
GRANT ALL PRIVILEGES ON DATABASE notificationdb TO dpi_user;

-- audit-service
CREATE DATABASE auditdb;
GRANT ALL PRIVILEGES ON DATABASE auditdb TO dpi_user;

-- ─────────────────────────────────────────────────────────────────────────────
-- Grant schema-level privileges so Hibernate can CREATE/ALTER tables
-- on first run (ddl-auto=update) or validate on subsequent runs
-- ─────────────────────────────────────────────────────────────────────────────
\connect enginedb
GRANT ALL ON SCHEMA public TO dpi_user;

\connect signaturedb
GRANT ALL ON SCHEMA public TO dpi_user;

\connect firewalldb
GRANT ALL ON SCHEMA public TO dpi_user;

\connect alertdb
GRANT ALL ON SCHEMA public TO dpi_user;

\connect notificationdb
GRANT ALL ON SCHEMA public TO dpi_user;

\connect auditdb
GRANT ALL ON SCHEMA public TO dpi_user;