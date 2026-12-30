# NoMoney private Sites bridge (read-only slice)

The existing on-device MCP server is unchanged. This Worker implements the Sites MCP 2026-07-28 discovery and a bounded, device-initiated HTTPS session. The device pins its current profile; two tools are available (accounts and balances). No writes are exposed, including when the existing LAN MCP write toggle is enabled. No database replication.

## Deployment (private Site only)
1. Register or select a private Sites project. Copy `worker/index.mjs` to `dist/server/index.js`, include `drizzle/0000_bridge.sql` in the build output, and declare `{"project_id":"<private-project-id>","capabilities":["mcp"],"d1":"DB"}` in `.openai/hosting.json`. Follow the Sites build/deployment workflow; never publish a public Site.
2. Open the authenticated root endpoint and obtain its Site-scoped owner ID. Set native runtime secrets `OWNER_USER_ID` (that ID) and `DEVICE_KEY` (a unique random high-entropy secret, at least 32 characters). Do not use your local NoMoney MCP key for this. Do not commit either secret or include it in logs.
3. On the device, open the MCP settings screen. Enter the private HTTPS Site URL, the Sites service access bearer (passed in the platform-specific header), and the separate device key. Start only while the desired profile is selected. Credentials are held in memory for a session and are not persisted.
4. First verify with the built-in demo mode and the private plugin: call accounts and balances. Then test an explicitly selected **synthetic** NoMoney profile before opting into real data. Stop, switch profile, lock the device, and check unavailable behavior; never interpret an error as zero balance. The first slice is foreground-screen only, maximum 15 minutes. Android background and write/approval flows require a separate reviewed slice.

The database holds short-lived request metadata and authenticated-encrypted responses, pruned during requests; successful/error MCP calls remove the request. If connection fails unexpectedly, expired rows are inaccessible and pruned on the next authorized request. Sites/ChatGPT still process authorized result data; this is not entirely offline. Do not enable external visitors, and do not put credentials in support screenshots.

## Test
`node --test tools/sites-mcp/test/bridge.test.mjs` from repository root (Node 24+).
