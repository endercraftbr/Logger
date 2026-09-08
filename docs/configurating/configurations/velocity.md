# Velocity Configuration

Located at `plugins/logger/config.yml` on your Velocity proxy instance.

Configures Velocity proxy events, `%proxy%` and `%server%` placeholders, and centralized logging.

To keep selected commands out of Discord while retaining their file and database audit logs, add regex patterns under `Player-Command.Discord-Commands-to-Ignore`:

```yaml
Player-Command:
  Discord-Commands-to-Ignore:
    - "(?i)^msg(?:\\s|$)"
    - "(?i)^login(?:\\s|$)"
```

Patterns are matched against the complete command without the leading `/`. Invalid patterns are skipped with a warning in the proxy log, and the setting is reloaded with `/loggerproxy reload`.
