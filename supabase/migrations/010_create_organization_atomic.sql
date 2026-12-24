-- ==============================================================================
-- ProEstate — Migration 010: Atomic create_organization_with_admin RPC
-- Problem: App inserts organization then membership separately; non-atomic and may fail
-- under RLS (memberships_admin_manage needs existing ORG_ADMIN; org_select needs membership).
-- Solution: Atomic SECURITY DEFINER RPC that creates org + admin membership in one transaction.
-- ==============================================================================

CREATE OR REPLACE FUNCTION public.create_organization_with_admin(
    p_name TEXT,
    p_default_currency VARCHAR(3) DEFAULT 'USD'
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, pg_temp
AS $$
DECLARE
    v_org_id UUID := gen_random_uuid();
    v_user_id UUID := auth.uid();
    v_membership_id UUID := gen_random_uuid();
BEGIN
    -- Validate input
    IF p_name IS NULL OR trim(p_name) = '' THEN
        RAISE EXCEPTION 'INVALID_NAME: Organization name is required';
    END IF;

    IF p_default_currency IS NULL OR length(trim(p_default_currency)) != 3 THEN
        RAISE EXCEPTION 'INVALID_CURRENCY: Currency must be a 3-letter code';
    END IF;

    IF v_user_id IS NULL THEN
        RAISE EXCEPTION 'UNAUTHENTICATED: User must be logged in';
    END IF;

    -- Insert organization
    INSERT INTO public.organizations (id, name, default_currency, created_at)
    VALUES (v_org_id, trim(p_name), upper(trim(p_default_currency)), now());

    -- Insert admin membership for the creator
    INSERT INTO public.organization_memberships (
        id,
        organization_id,
        user_id,
        role,
        is_active,
        created_at
    ) VALUES (
        v_membership_id,
        v_org_id,
        v_user_id,
        'ORG_ADMIN',
        true,
        now()
    );

    RETURN jsonb_build_object(
        'success', true,
        'organization_id', v_org_id,
        'name', trim(p_name),
        'default_currency', upper(trim(p_default_currency)),
        'membership_id', v_membership_id,
        'role', 'ORG_ADMIN',
        'created_at', now()
    );
END;
$$;

-- Grant execute to authenticated users only
REVOKE ALL ON FUNCTION public.create_organization_with_admin(TEXT, VARCHAR) FROM PUBLIC, anon;
GRANT EXECUTE ON FUNCTION public.create_organization_with_admin(TEXT, VARCHAR) TO authenticated;

-- Rollback note:
-- DROP FUNCTION IF EXISTS public.create_organization_with_admin(TEXT, VARCHAR);
-- App will fall back to separate inserts (current behavior).