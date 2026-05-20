-- SQL Server initialisation — creates the reporting database on first boot
IF NOT EXISTS (SELECT name FROM sys.databases WHERE name = 'staffsync_reports')
BEGIN
    CREATE DATABASE staffsync_reports;
END
GO

USE staffsync_reports;
GO

-- Hibernate (hbm2ddl=update) will create tables automatically.
-- This script only ensures the database exists.
PRINT 'staffsync_reports database ready.';
GO
