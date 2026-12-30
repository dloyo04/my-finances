CREATE TABLE bridge_session (
  slot INTEGER PRIMARY KEY CHECK (slot = 1),
  session_id TEXT NOT NULL,
  expires_at INTEGER NOT NULL,
  heartbeat INTEGER NOT NULL
);
--> statement-breakpoint
CREATE TABLE bridge_request (
  id TEXT PRIMARY KEY,
  session_id TEXT NOT NULL,
  tool TEXT NOT NULL,
  expires_at INTEGER NOT NULL,
  state TEXT NOT NULL CHECK (state IN ('pending','claimed','done')),
  response TEXT
);
--> statement-breakpoint
CREATE INDEX bridge_request_session ON bridge_request(session_id, state, expires_at);
