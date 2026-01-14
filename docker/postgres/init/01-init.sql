-- ============================================================
-- Script de Inicialização do Banco de Dados GrowTask
--
-- Este script é executado automaticamente quando o container
-- PostgreSQL é iniciado pela primeira vez.
--
-- Autor: ericvod
-- Versão: 1.0
-- Data: 2026-01-13
-- ============================================================

-- Configurações de locale
SET client_encoding = 'UTF8';

-- ============================================================
-- Extensões necessárias
-- ============================================================
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- ============================================================
-- Comentário no banco de dados
-- ============================================================
COMMENT ON DATABASE growtask IS 'GrowTask - Sistema de Gerenciamento de Tarefas com OAuth 2.0';

-- ============================================================
-- Mensagem de confirmação
-- ============================================================
DO $$
BEGIN
    RAISE NOTICE '====================================================';
    RAISE NOTICE 'GrowTask Database initialized successfully!';
    RAISE NOTICE 'PostgreSQL version: %', version();
    RAISE NOTICE '====================================================';
END
$$;
