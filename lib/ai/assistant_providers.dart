import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:http/http.dart' as http;

import '../core/constants/app_tabs.dart';
import '../data/building_providers.dart';
import '../positioning/positioning_providers.dart';
import '../routing/routing_providers.dart';
import '../ui/navigation/app_shell.dart';
import 'assistant_models.dart';
import 'gemini_config.dart';
import 'gemini_rest_client.dart';
import 'navigation_tool_executor.dart';
import 'offline_navigation_fallback.dart';

/// Resolves `GEMINI_API_KEY` (`--dart-define` / `env.json` first, otherwise the
/// centralized shared demo key). Overridable in tests; never logged or exposed.
final geminiApiKeyProvider = Provider<String>(
  (ref) => GeminiConfig.effectiveApiKey,
);

/// Injectable HTTP client for [GeminiRestClient] (overridable with MockClient in tests).
final assistantHttpClientProvider = Provider<http.Client>((ref) {
  final client = http.Client();
  ref.onDispose(client.close);
  return client;
});

final geminiRestClientProvider = Provider<GeminiRestClient>((ref) {
  return GeminiRestClient(
    apiKey: ref.watch(geminiApiKeyProvider),
    httpClient: ref.watch(assistantHttpClientProvider),
  );
});

/// Manages in-memory Assistant chat state, Gemini REST calls, offline fallback,
/// and route card activation. Survives tab switches inside the app session.
class AssistantChatNotifier extends Notifier<AssistantChatState> {
  int _messageSeq = 0;

  @override
  AssistantChatState build() {
    return AssistantChatState(
      messages: [
        AssistantMessage(
          id: 'welcome',
          source: AssistantSource.offlineFallback,
          text:
              'Halo! Saya asisten navigasi Tower 2 ITS. Contoh: "antar aku ke lab 904" atau "aku kebelet kencing".',
          timestamp: DateTime.now(),
        ),
      ],
    );
  }

  String _nextId() => 'msg_${++_messageSeq}';

  /// Stops active navigation and invalidates any in-flight route proposals.
  void stopActiveNavigation() {
    ref.read(routeSelectionProvider.notifier).clear();
    final clearedMessages =
        state.messages.map((m) => m.clearRouteProposal()).toList(growable: false);
    state = state.copyWith(
      messages: clearedMessages,
      navigationEpoch: state.navigationEpoch + 1,
    );
  }

  /// Sends a user message: tries Gemini REST when API key is configured,
  /// falling back cleanly to local alias/A* navigation on offline/API errors.
  Future<void> sendMessage(String rawInput) async {
    final text = rawInput.trim();
    if (text.isEmpty || state.isLoading) return;

    final building = ref.read(buildingDataProvider).asData?.value;
    final router = ref.read(aStarRouterProvider);
    if (building == null || router == null) {
      state = state.copyWith(
        lastError: 'Data gedung belum selesai dimuat.',
      );
      return;
    }

    final startEpoch = state.navigationEpoch;
    final userMessage = AssistantMessage(
      id: _nextId(),
      source: AssistantSource.user,
      text: text,
      timestamp: DateTime.now(),
    );

    state = state.copyWith(
      messages: [...state.messages, userMessage],
      isLoading: true,
      clearError: true,
    );

    final executor = NavigationToolExecutor(
      building: building,
      router: router,
      getCurrentPosition: () => ref.read(positioningProvider).position,
      onStopNavigation: stopActiveNavigation,
    );
    final client = ref.read(geminiRestClientProvider);

    // If API key is not configured, run local fallback directly and report status.
    if (!client.hasApiKey) {
      _applyOfflineFallback(
        input: text,
        executor: executor,
        building: building,
        startEpoch: startEpoch,
        notice:
            'GEMINI_API_KEY belum diatur (--dart-define-from-file=env.json). Mode pencarian lokal aktif.',
      );
      return;
    }

    try {
      // Never reuse raw protocol history/thoughtSignatures from a different model.
      final compatibleHistory =
          state.historyModelName == GeminiRestClient.modelName
              ? state.geminiHistory
              : const <Map<String, dynamic>>[];

      final result = await client.sendMessage(
        userMessage: text,
        history: compatibleHistory,
        executor: executor,
      );

      // Guard against stale response reactivating navigation stopped mid-flight.
      final isStaleNav =
          !result.stoppedNavigation && state.navigationEpoch != startEpoch;

      final assistantMsg = AssistantMessage(
        id: _nextId(),
        source: AssistantSource.gemini,
        text: result.replyText,
        timestamp: DateTime.now(),
        routeProposal: isStaleNav ? null : result.routeProposal,
      );

      state = state.copyWith(
        messages: [...state.messages, assistantMsg],
        geminiHistory: result.updatedHistory,
        historyModelName: GeminiRestClient.modelName,
        isLoading: false,
        clearError: true,
      );
    } on GeminiApiException catch (e) {
      if (e.shouldTriggerOfflineFallback) {
        _applyOfflineFallback(
          input: text,
          executor: executor,
          building: building,
          startEpoch: startEpoch,
          notice: e.userMessage,
        );
      } else {
        final errMsg = AssistantMessage(
          id: _nextId(),
          source: AssistantSource.systemError,
          text: e.userMessage,
          timestamp: DateTime.now(),
        );
        state = state.copyWith(
          messages: [...state.messages, errMsg],
          isLoading: false,
          lastError: e.userMessage,
        );
      }
    } catch (_) {
      _applyOfflineFallback(
        input: text,
        executor: executor,
        building: building,
        startEpoch: startEpoch,
        notice: 'Gagal menghubungi Gemini. Menggunakan pencarian lokal.',
      );
    }
  }

  void _applyOfflineFallback({
    required String input,
    required NavigationToolExecutor executor,
    required dynamic building,
    required int startEpoch,
    String? notice,
  }) {
    final fallback = OfflineNavigationFallback(
      building: building,
      executor: executor,
    );
    final res = fallback.handle(input);

    final isStaleNav =
        !res.stoppedNavigation && state.navigationEpoch != startEpoch;

    final reply = AssistantMessage(
      id: _nextId(),
      source: AssistantSource.offlineFallback,
      text: res.text,
      timestamp: DateTime.now(),
      routeProposal: isStaleNav ? null : res.routeProposal,
      clarificationOptions: res.clarificationOptions,
    );

    state = state.copyWith(
      messages: [...state.messages, reply],
      isLoading: false,
      lastError: notice,
      clearError: notice == null,
    );
  }

  /// Activates a [RouteProposal] by recalculating from the latest actual position
  /// and switching to Finder. Returns `false` if position is still unset.
  bool activateRouteProposal(RouteProposal proposal) {
    final building = ref.read(buildingDataProvider).asData?.value;
    final router = ref.read(aStarRouterProvider);
    final pos = ref.read(positioningProvider).position;

    if (building == null || router == null) return false;
    final dest = building.nodeById(proposal.placeId);
    if (dest == null) return false;

    // Always set destination so once user anchors on Map/Scan, route is ready.
    ref.read(routeSelectionProvider.notifier).setDestination(dest.id);

    if (pos == null) {
      return false;
    }

    // Recompute fresh guidance from latest actual position and open Finder.
    final guidance = computeFinderGuidance(
      building: building,
      router: router,
      position: pos,
      headingDeg: ref.read(positioningProvider).headingDeg,
      destination: dest,
    );
    if (guidance != null && guidance.route.nodes.isNotEmpty) {
      ref
          .read(routeSelectionProvider.notifier)
          .setOrigin(guidance.route.origin.id);
    }

    ref.read(selectedFloorProvider.notifier).selectFloor(pos.floor);
    ref.read(selectedTabProvider.notifier).select(AppTab.finder);
    return true;
  }
}

final assistantChatProvider =
    NotifierProvider<AssistantChatNotifier, AssistantChatState>(
  AssistantChatNotifier.new,
);
