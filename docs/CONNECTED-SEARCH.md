# Connected search contract — development candidate

This independent pure Kotlin contract is the first implementation slice for messages, local files, Dropbox, Google Drive, OpenCloud and additional approved Mesh adapters. It does not invoke Android providers, read messages/files, access accounts, make network requests or add a search UI. No new permissions or dependencies.

A trusted controller must independently establish Android grants and Mesh account/profile scopes, assign non-reused query and grant generations, apply explicit per-query remote-provider consent, then invoke only admitted requests with bounded time/cancellation. The contract rejects missing/duplicate/invalid grants, oversized/invalid queries and results, stale query responses, revoked or rotated grants, malformed opaque IDs, control characters and wrong source types. It assigns provenance itself. The future controller must retain issued requests/results, reject fabricated values, revalidate remote-query consent and current grants at delivery and open, and resolve opaque IDs only through the originating authorized adapter. This is an internal policy helper, not an authorization or authentication boundary.

Next: actual SAF document traversal with explicit user-selected roots and cancellation; approved SMS/MMS access only where Android restrictions and distribution permit; reviewed Mesh read-only provider adapters, scoped authentication, timeout/pagination and revocation; source selection UI and rendered mixed search tests. Search queries and sensitive results must not be logged or synchronized. Open Sync is mandatory for cloud application-state synchronization, not a mechanism for copying search results.

No message, file or cloud access yet; synthetic tests only.
