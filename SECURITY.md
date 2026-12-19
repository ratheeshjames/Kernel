# Security Policy

## Sandboxed Execution Boundaries

Kernel is designed for strictly private, offline-first local execution:

- **No Root Required**: All workspace files, session histories, and runtime artifacts live strictly within the app-private sandbox root (default `/home/projects`).
- **No X11 or Display Server**: Graphical plots render headless to PNG/SVG payloads inspected inside the in-app `PlotViewerSheet`.
- **Path-Traversal Rejection**: Workspace operations and ZIP archive imports reject absolute paths, `..` traversal segments, null bytes, backslash separators, and invalid POSIX entry names before touching disk.
- **POSIX Shell Escaping**: Subprocess and package-installation commands apply strict POSIX single-quote escaping (`'...'` with safe `'\''` substitution) to prevent shell injection.
- **Manifest Integrity Verification**: Imported backups validate `workspace.manifest.json` (`schemaVersion = 1`) and verify `checksumSha256` digests before staging or applying changes, leaving existing projects untouched on validation failure.
- **Bounded Resource Usage**: Editor undo/redo stacks (100 snapshots), terminal command history (500 entries), scrollback buffers (10,000 lines default), and debug variable previews (512 chars) are capped to prevent memory exhaustion.

## Secret & Signing Key Policy

- Never commit `.jks`, `.keystore`, `.base64`, `.env`, or `local.properties` files to source control.
- All release signing credentials (`KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) must be stored exclusively in encrypted CI/CD repository secrets.
- Release builds generated without persistent secrets use ephemeral PKCS12 keys strictly for smoke verification and emit an explicit upgrade-compatibility warning.
- Verify sideloaded APK releases against the `SHA256SUMS.txt` published alongside each GitHub Release.

## Reporting a Vulnerability

If you discover a security vulnerability (such as archive traversal, command injection, or unintended data exposure):

1. Do **not** open a public issue containing exploit details or private signing material.
2. Submit a private report through repository security advisories (or contact the maintainers privately) with:
   - Affected Kernel version / commit SHA
   - Minimal reproduction steps
   - Expected vs. actual security boundary behavior
3. Maintainers will acknowledge reports promptly, validate the issue, and coordinate a patched release with updated `SHA256SUMS.txt`.
