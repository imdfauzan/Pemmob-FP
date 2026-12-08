import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:permission_handler/permission_handler.dart';

import '../core/constants/app_tabs.dart';
import '../core/permissions/permission_service.dart';
import '../ui/navigation/app_shell.dart';
import 'models/sensor_readings.dart';
import 'sensor_platform_client.dart';

/// Provides the platform channel client for Android hardware sensors.
final sensorClientProvider = Provider<SensorPlatformClient>(
  (ref) => const SensorPlatformClient(),
);

/// Queries hardware availability of all six required sensors.
final sensorAvailabilityProvider = FutureProvider<SensorAvailability>((ref) {
  return ref.watch(sensorClientProvider).getAvailability();
});

/// Tracks whether the Flutter app is currently in the foreground/resumed state.
class AppResumedNotifier extends Notifier<bool> {
  @override
  bool build() => true;

  void setResumed(bool resumed) {
    if (state != resumed) {
      state = resumed;
    }
  }
}

final isAppResumedProvider = NotifierProvider<AppResumedNotifier, bool>(
  AppResumedNotifier.new,
);

/// True only when the Debug screen is visible and the app is resumed,
/// ensuring sensor listeners turn off whenever not in use.
final debugSensorsActiveProvider = Provider<bool>((ref) {
  final isDebugTab = ref.watch(selectedTabProvider) == AppTab.debug;
  final isResumed = ref.watch(isAppResumedProvider);
  return isDebugTab && isResumed;
});

/// Accumulated step count observed by the step detector stream.
class StepCountNotifier extends Notifier<int> {
  @override
  int build() => 0;

  void increment() => state = state + 1;

  void reset() => state = 0;
}

final stepCountProvider = NotifierProvider<StepCountNotifier, int>(
  StepCountNotifier.new,
);

final stepDetectorStreamProvider = StreamProvider.autoDispose<StepEvent>((ref) {
  final hasPermission = ref.watch(
    permissionsProvider.select((s) => s.activityRecognition.isGranted),
  );
  if (!hasPermission) {
    return const Stream<StepEvent>.empty();
  }
  return ref.watch(sensorClientProvider).stepDetectorStream().map((event) {
    ref.read(stepCountProvider.notifier).increment();
    return event;
  });
});

final gameRotationStreamProvider =
    StreamProvider.autoDispose<GameRotationReading>((ref) {
  return ref.watch(sensorClientProvider).gameRotationVectorStream();
});

final rotationVectorStreamProvider =
    StreamProvider.autoDispose<RotationReading>((ref) {
  return ref.watch(sensorClientProvider).rotationVectorStream();
});

final pressureStreamProvider =
    StreamProvider.autoDispose<PressureReading>((ref) {
  return ref.watch(sensorClientProvider).pressureStream();
});

final accelerometerStreamProvider =
    StreamProvider.autoDispose<AccelerometerReading>((ref) {
  return ref.watch(sensorClientProvider).accelerometerStream();
});

final magneticFieldStreamProvider =
    StreamProvider.autoDispose<MagneticFieldReading>((ref) {
  return ref.watch(sensorClientProvider).magneticFieldStream();
});
