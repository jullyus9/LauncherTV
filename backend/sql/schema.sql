CREATE TABLE IF NOT EXISTS admins (
  id BIGSERIAL PRIMARY KEY, email TEXT UNIQUE NOT NULL, password_hash TEXT NOT NULL,
  active BOOLEAN NOT NULL DEFAULT TRUE, created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE TABLE IF NOT EXISTS clients (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(), name TEXT NOT NULL,
  contact TEXT, notes TEXT, active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE TABLE IF NOT EXISTS device_groups (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(), name TEXT NOT NULL UNIQUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE TABLE IF NOT EXISTS devices (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(), client_id UUID REFERENCES clients(id),
  name TEXT NOT NULL, device_secret_hash TEXT, pairing_code_hash TEXT,
  pairing_expires_at TIMESTAMPTZ, group_id UUID REFERENCES device_groups(id),
  active BOOLEAN NOT NULL DEFAULT TRUE, last_seen_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE TABLE IF NOT EXISTS apps (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(), name TEXT NOT NULL,
  package_name TEXT NOT NULL, icon_url TEXT, category TEXT,
  visible BOOLEAN NOT NULL DEFAULT TRUE, sort_order INTEGER NOT NULL DEFAULT 0,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(), updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE TABLE IF NOT EXISTS app_targets (
  id BIGSERIAL PRIMARY KEY,
  app_id UUID NOT NULL REFERENCES apps(id) ON DELETE CASCADE,
  device_id UUID REFERENCES devices(id) ON DELETE CASCADE,
  group_id UUID REFERENCES device_groups(id) ON DELETE CASCADE,
  CHECK ((device_id IS NOT NULL AND group_id IS NULL) OR (device_id IS NULL AND group_id IS NOT NULL))
);
CREATE UNIQUE INDEX IF NOT EXISTS idx_app_targets_device ON app_targets(app_id,device_id) WHERE device_id IS NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS idx_app_targets_group ON app_targets(app_id,group_id) WHERE group_id IS NOT NULL;
CREATE TABLE IF NOT EXISTS credit_wallets (
  client_id UUID PRIMARY KEY REFERENCES clients(id) ON DELETE CASCADE,
  balance INTEGER NOT NULL DEFAULT 0 CHECK (balance >= 0)
);
CREATE TABLE IF NOT EXISTS credit_ledger (
  id BIGSERIAL PRIMARY KEY, client_id UUID NOT NULL REFERENCES clients(id),
  delta INTEGER NOT NULL CHECK (delta <> 0), reason TEXT NOT NULL,
  admin_id BIGINT REFERENCES admins(id), created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE TABLE IF NOT EXISTS licenses (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(), client_id UUID NOT NULL REFERENCES clients(id),
  device_id UUID REFERENCES devices(id), starts_at TIMESTAMPTZ NOT NULL,
  expires_at TIMESTAMPTZ NOT NULL, status TEXT NOT NULL DEFAULT 'active'
    CHECK (status IN ('active','suspended','expired')),
  credits_spent INTEGER NOT NULL DEFAULT 1 CHECK (credits_spent = 1),
  admin_id BIGINT NOT NULL REFERENCES admins(id), created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  CHECK (expires_at > starts_at)
);
CREATE TABLE IF NOT EXISTS config_versions (
  id BIGSERIAL PRIMARY KEY, revision BIGINT NOT NULL UNIQUE,
  payload JSONB NOT NULL, published_by BIGINT REFERENCES admins(id),
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE TABLE IF NOT EXISTS audit_logs (
  id BIGSERIAL PRIMARY KEY, admin_id BIGINT REFERENCES admins(id),
  device_id UUID REFERENCES devices(id), action TEXT NOT NULL,
  entity_type TEXT NOT NULL, entity_id TEXT, details JSONB NOT NULL DEFAULT '{}',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_devices_client ON devices(client_id);
CREATE INDEX IF NOT EXISTS idx_licenses_expiry ON licenses(expires_at);
CREATE INDEX IF NOT EXISTS idx_audit_created ON audit_logs(created_at DESC);
