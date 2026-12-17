-- External IdP login (accepted design 2026-12-07): bind an external identity-provider
-- identity to the local account. Both columns stay NULL for username/password accounts;
-- the pair is unique so one IdP identity can never bind to two accounts.
ALTER TABLE account ADD COLUMN IF NOT EXISTS oauth_provider VARCHAR(50) NULL;
ALTER TABLE account ADD COLUMN IF NOT EXISTS oauth_provider_id VARCHAR(255) NULL;

CREATE UNIQUE INDEX IF NOT EXISTS ux_account_oauth_identity
  ON account (oauth_provider, oauth_provider_id);
