/// Centralized Gemini API key resolution for NavBuilding.
///
/// Priority:
/// 1. `GEMINI_API_KEY` supplied via `--dart-define` or
///    `--dart-define-from-file=env.json`.
/// 2. Shared public demo key authorized by the project owner for demo builds
///    and out-of-the-box local runs.
///
/// Never log or display the resolved key in UI, logs, or error messages.
abstract final class GeminiConfig {
  /// Default Gemini model verified with HTTP 200 for text & function calling
  /// (including `id` and `thoughtSignature` round-trip).
  static const String defaultModelName = 'gemini-3.5-flash-lite';

  static const String _envApiKey = String.fromEnvironment('GEMINI_API_KEY');

  /// Authorized shared public demo key (single source of truth).
  static const String _sharedDemoApiKey =
      'AQ.Ab8RN6Kmb6axvuGH8Hv4tLvyvD9agXFKQPpu3xttKsVzijKVUw';

  /// Resolves the active API key with `--dart-define` / `env.json` taking priority.
  static String resolveApiKey({
    String? envOverride,
    String defaultKey = _sharedDemoApiKey,
  }) {
    final candidate = (envOverride ?? _envApiKey).trim();
    if (candidate.isNotEmpty) {
      return candidate;
    }
    return defaultKey.trim();
  }

  /// Active API key used by default at runtime.
  static String get effectiveApiKey => resolveApiKey();
}
