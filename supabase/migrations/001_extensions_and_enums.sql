-- ==============================================================================
-- ProEstate — Smart Real Estate Management System
-- Migration 001: Extensions and Domain Enums
-- ==============================================================================

-- 1. تفعيل الإضافات القياسية الضرورية
CREATE EXTENSION IF NOT EXISTS pgcrypto;
CREATE EXTENSION IF NOT EXISTS btree_gist;

-- 2. أدوار المستخدمين الخمسة داخل المؤسسة
DO $$ BEGIN
    CREATE TYPE org_role_enum AS ENUM (
        'ORG_ADMIN',
        'PROPERTY_MANAGER',
        'ACCOUNTANT',
        'MAINTENANCE_STAFF',
        'READ_ONLY'
    );
EXCEPTION
    WHEN duplicate_object THEN null;
END $$;

-- 3. أنواع العقارات
DO $$ BEGIN
    CREATE TYPE property_type_enum AS ENUM (
        'BUILDING',
        'VILLA',
        'COMPOUND',
        'COMMERCIAL_TOWER',
        'WAREHOUSE'
    );
EXCEPTION
    WHEN duplicate_object THEN null;
END $$;

-- 4. أنواع الوحدات العقارية
DO $$ BEGIN
    CREATE TYPE unit_type_enum AS ENUM (
        'RESIDENTIAL',
        'COMMERCIAL'
    );
EXCEPTION
    WHEN duplicate_object THEN null;
END $$;

-- 5. الحالة التشغيلية للوحدة
DO $$ BEGIN
    CREATE TYPE unit_operational_status_enum AS ENUM (
        'AVAILABLE',
        'UNDER_MAINTENANCE'
    );
EXCEPTION
    WHEN duplicate_object THEN null;
END $$;

-- 6. حالات عقود الإيجار
DO $$ BEGIN
    CREATE TYPE lease_status_enum AS ENUM (
        'DRAFT',
        'ACTIVE',
        'EXPIRED',
        'TERMINATED',
        'CANCELLED'
    );
EXCEPTION
    WHEN duplicate_object THEN null;
END $$;

-- 7. دورية سداد الأقساط
DO $$ BEGIN
    CREATE TYPE payment_frequency_enum AS ENUM (
        'MONTHLY',
        'QUARTERLY',
        'YEARLY'
    );
EXCEPTION
    WHEN duplicate_object THEN null;
END $$;

-- 8. حالات أقساط الإيجار
DO $$ BEGIN
    CREATE TYPE installment_status_enum AS ENUM (
        'UNPAID',
        'PARTIALLY_PAID',
        'PAID',
        'OVERDUE',
        'CANCELLED'
    );
EXCEPTION
    WHEN duplicate_object THEN null;
END $$;

-- 9. طرق الدفع
DO $$ BEGIN
    CREATE TYPE payment_method_enum AS ENUM (
        'CASH',
        'BANK_TRANSFER',
        'CHECK'
    );
EXCEPTION
    WHEN duplicate_object THEN null;
END $$;

-- 10. حالات الدفعات وسندات القبض
DO $$ BEGIN
    CREATE TYPE payment_status_enum AS ENUM (
        'POSTED',
        'VOIDED'
    );
EXCEPTION
    WHEN duplicate_object THEN null;
END $$;

-- 11. أولويات طلبات الصيانة
DO $$ BEGIN
    CREATE TYPE maintenance_priority_enum AS ENUM (
        'LOW',
        'MEDIUM',
        'HIGH',
        'URGENT'
    );
EXCEPTION
    WHEN duplicate_object THEN null;
END $$;

-- 12. حالات طلبات الصيانة
DO $$ BEGIN
    CREATE TYPE maintenance_status_enum AS ENUM (
        'OPEN',
        'IN_PROGRESS',
        'RESOLVED',
        'CLOSED'
    );
EXCEPTION
    WHEN duplicate_object THEN null;
END $$;

-- 13. أنواع الكيانات المرتبطة بالمرفقات
DO $$ BEGIN
    CREATE TYPE entity_type_enum AS ENUM (
        'LEASE',
        'PAYMENT',
        'MAINTENANCE',
        'EXPENSE'
    );
EXCEPTION
    WHEN duplicate_object THEN null;
END $$;

-- 14. أنواع إجراءات سجل التدقيق
DO $$ BEGIN
    CREATE TYPE audit_action_enum AS ENUM (
        'INSERT',
        'UPDATE',
        'VOID',
        'STATUS_CHANGE'
    );
EXCEPTION
    WHEN duplicate_object THEN null;
END $$;