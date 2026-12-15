# Delibera API for Windows

This x64 bundle runs the Delibera API locally with its included Java 21 runtime. Maven and a separate Java installation are not required.

1. Extract the entire ZIP to a writable folder.
2. Run `Run-API.bat`.
3. Keep the console window open while using Delibera.

The API listens only on `127.0.0.1:4000`. Check that it is ready at
`http://127.0.0.1:4000/health`.

The database is created under `data/` beside the launcher and persists between
runs. Do not copy or share that folder if it contains real student data. The
JWT signing secret is generated locally and stored in `data/.jwt-secret`.

This bundle enables the fictional demonstration accounts. Their shared demo
password is `Delibera@2026`. Use the deployment files in the repository's
`deploy/` directory for a network-accessible server; do not expose this local
bundle directly to a network.
