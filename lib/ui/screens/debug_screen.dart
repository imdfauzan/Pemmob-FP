import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:material_ui/material_ui.dart';
import 'package:permission_handler/permission_handler.dart';

import '../../core/permissions/permission_service.dart';
import '../../core/theme/app_theme.dart';
import '../../data/building_providers.dart';
import '../../sensors/models/sensor_readings.dart';
import '../../sensors/sensor_providers.dart';

/// Screen 5: Live sensor telemetry, availability, step counter, and magnetic warning.
class DebugScreen extends ConsumerWidget {
  const DebugScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final isSensorsActive = ref.watch(debugSensorsActiveProvider);
    final buildingAsync = ref.watch(buildingDataProvider);
    final permissions = ref.watch(permissionsProvider);
    final availabilityAsync = ref.watch(sensorAvailabilityProvider);

    return SafeArea(
      bottom: false,
      child: ListView(
        padding: const EdgeInsets.fromLTRB(16, 16, 16, 112),
        children: [
          Text(
            'Debug & Kalibrasi',
            style: Theme.of(context).textTheme.headlineSmall?.copyWith(
                  fontWeight: FontWeight.w700,
                ),
          ),
          const SizedBox(height: 4),
          Text(
            isSensorsActive
                ? 'Listener sensor aktif (otomatis mati saat pindah tab / background)'
                : 'Listener sensor nonaktif',
            style: Theme.of(context).textTheme.bodySmall?.copyWith(
                  color: Theme.of(context).colorScheme.onSurfaceVariant,
                ),
          ),
          const SizedBox(height: 12),
          _SystemStatusCard(
            buildingAsync: buildingAsync,
            permissions: permissions,
            onRequestPermissions: () {
              final notifier = ref.read(permissionsProvider.notifier);
              if (permissions.anyPermanentlyDenied) {
                notifier.openSettings();
              } else {
                notifier.requestAll();
              }
            },
          ),
          const SizedBox(height: 12),
          if (isSensorsActive)
            _LiveSensorsSection(
              availability: availabilityAsync.asData?.value,
              availabilityError: availabilityAsync.error,
              hasActivityPermission: permissions.activityRecognition.isGranted,
            )
          else
            const GlassPill(
              borderRadius: 20,
              padding: EdgeInsets.all(16),
              child: Text(
                'Listener dimatikan karena layar Debug tidak sedang dibuka.',
              ),
            ),
        ],
      ),
    );
  }
}

class _SystemStatusCard extends StatelessWidget {
  const _SystemStatusCard({
    required this.buildingAsync,
    required this.permissions,
    required this.onRequestPermissions,
  });

  final AsyncValue<dynamic> buildingAsync;
  final AppPermissionsState permissions;
  final VoidCallback onRequestPermissions;

  @override
  Widget build(BuildContext context) {
    return GlassPill(
      borderRadius: 24,
      padding: const EdgeInsets.all(16),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Text(
            'Status Sistem & Izin',
            style: Theme.of(context).textTheme.titleSmall?.copyWith(
                  fontWeight: FontWeight.w700,
                ),
          ),
          const SizedBox(height: 6),
          buildingAsync.when(
            data: (data) => Text(
              'Data: ${data.building.name} • Lantai ${data.floors.join(", ")} '
              '• ${data.nodes.length} node • ${data.edges.length} edge',
            ),
            loading: () => const Text('Data: memuat building.json...'),
            error: (err, _) => Text('Data gagal dimuat: $err'),
          ),
          const SizedBox(height: 6),
          Text(
            'ACTIVITY_RECOGNITION: ${_labelStatus(permissions.activityRecognition)}',
          ),
          Text('CAMERA: ${_labelStatus(permissions.camera)}'),
          if (!permissions.allGranted) ...[
            const SizedBox(height: 10),
            FilledButton(
              onPressed: permissions.isRequesting ? null : onRequestPermissions,
              child: Text(
                permissions.anyPermanentlyDenied
                    ? 'Buka Pengaturan Izin'
                    : 'Minta Izin Android',
              ),
            ),
          ],
        ],
      ),
    );
  }

  static String _labelStatus(PermissionStatus status) {
    if (status.isGranted) return 'Diizinkan';
    if (status.isPermanentlyDenied) return 'Ditolak permanen';
    if (status.isDenied) return 'Belum diizinkan';
    if (status.isRestricted) return 'Dibatasi';
    if (status.isLimited) return 'Terbatas';
    return status.name;
  }
}

class _LiveSensorsSection extends ConsumerWidget {
  const _LiveSensorsSection({
    required this.availability,
    required this.availabilityError,
    required this.hasActivityPermission,
  });

  final SensorAvailability? availability;
  final Object? availabilityError;
  final bool hasActivityPermission;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final stepCount = ref.watch(stepCountProvider);
    final stepAsync = ref.watch(stepDetectorStreamProvider);
    final gameRotAsync = ref.watch(gameRotationStreamProvider);
    final rotVecAsync = ref.watch(rotationVectorStreamProvider);
    final pressureAsync = ref.watch(pressureStreamProvider);
    final accelAsync = ref.watch(accelerometerStreamProvider);
    final magAsync = ref.watch(magneticFieldStreamProvider);

    final magReading = magAsync.asData?.value;

    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        if (availabilityError != null) ...[
          _WarningBanner(
            title: 'Status sensor tidak dapat dibaca',
            message: '$availabilityError',
            isError: true,
          ),
          const SizedBox(height: 12),
        ],
        if (magReading != null && magReading.isDisturbed) ...[
          _WarningBanner(
            title: 'Gangguan Medan Magnet Terdeteksi',
            message:
                'Kuat medan ${magReading.magnitudeUt.toStringAsFixed(1)} µT '
                'berada di luar rentang normal 25–65 µT. '
                'Pembacaan kompas dapat melenceng.',
            isError: true,
          ),
          const SizedBox(height: 12),
        ] else if (magReading != null) ...[
          _WarningBanner(
            title: 'Medan Magnet Normal',
            message:
                'Kuat medan ${magReading.magnitudeUt.toStringAsFixed(1)} µT '
                '(dalam rentang 25–65 µT).',
            isError: false,
          ),
          const SizedBox(height: 12),
        ],
        _SensorTile(
          title: 'Step Detector (TYPE_STEP_DETECTOR)',
          available: availability?.stepDetector,
          trailing: TextButton(
            onPressed: () => ref.read(stepCountProvider.notifier).reset(),
            child: const Text('Reset'),
          ),
          body: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                'Langkah terhitung: $stepCount',
                style: Theme.of(context).textTheme.titleMedium?.copyWith(
                      fontWeight: FontWeight.w700,
                    ),
              ),
              const SizedBox(height: 4),
              if (!hasActivityPermission)
                const Text(
                  'Menunggu izin ACTIVITY_RECOGNITION agar penghitung langkah aktif.',
                )
              else
                _AsyncReadingText(
                  asyncValue: stepAsync,
                  loadingText: 'Menunggu langkah pertama...',
                  builder: (e) =>
                      'Event terakhir: ${e.value.toStringAsFixed(0)} (ts ${e.timestampNs})',
                ),
            ],
          ),
        ),
        const SizedBox(height: 10),
        _SensorTile(
          title: 'Game Rotation Vector (Yaw Searah Jarum Jam)',
          available: availability?.gameRotationVector,
          body: _AsyncReadingText(
            asyncValue: gameRotAsync,
            builder: (r) =>
                'Yaw: ${r.yawDeg.toStringAsFixed(1)}°\n'
                'Pitch: ${r.pitchDeg.toStringAsFixed(1)}°  •  '
                'Roll: ${r.rollDeg.toStringAsFixed(1)}°',
          ),
        ),
        const SizedBox(height: 10),
        _SensorTile(
          title: 'Rotation Vector (Azimuth Kompas)',
          available: availability?.rotationVector,
          body: _AsyncReadingText(
            asyncValue: rotVecAsync,
            builder: (r) =>
                'Azimuth: ${r.azimuthDeg.toStringAsFixed(1)}°  •  '
                'Akurasi: ${r.accuracy}',
          ),
        ),
        const SizedBox(height: 10),
        _SensorTile(
          title: 'Barometer (TYPE_PRESSURE)',
          available: availability?.pressure,
          body: _AsyncReadingText(
            asyncValue: pressureAsync,
            builder: (r) => 'Tekanan: ${r.hpa.toStringAsFixed(2)} hPa',
          ),
        ),
        const SizedBox(height: 10),
        _SensorTile(
          title: 'Accelerometer (TYPE_ACCELEROMETER)',
          available: availability?.accelerometer,
          body: _AsyncReadingText(
            asyncValue: accelAsync,
            builder: (r) =>
                'X: ${r.x.toStringAsFixed(2)}  Y: ${r.y.toStringAsFixed(2)}  '
                'Z: ${r.z.toStringAsFixed(2)} m/s²\n'
                'Magnitudo: ${r.magnitude.toStringAsFixed(2)} m/s²',
          ),
        ),
        const SizedBox(height: 10),
        _SensorTile(
          title: 'Magnetometer (TYPE_MAGNETIC_FIELD)',
          available: availability?.magneticField,
          body: _AsyncReadingText(
            asyncValue: magAsync,
            builder: (r) =>
                'X: ${r.x.toStringAsFixed(1)}  Y: ${r.y.toStringAsFixed(1)}  '
                'Z: ${r.z.toStringAsFixed(1)} µT\n'
                'Kuat medan |B|: ${r.magnitudeUt.toStringAsFixed(1)} µT  '
                '(Akurasi: ${r.accuracy})',
          ),
        ),
      ],
    );
  }
}

class _SensorTile extends StatelessWidget {
  const _SensorTile({
    required this.title,
    required this.available,
    required this.body,
    this.trailing,
  });

  final String title;
  final bool? available;
  final Widget body;
  final Widget? trailing;

  @override
  Widget build(BuildContext context) {
    final statusLabel = switch (available) {
      true => 'Tersedia',
      false => 'Tidak tersedia',
      null => 'Memeriksa...',
    };
    final statusColor = switch (available) {
      true => Colors.green.shade700,
      false => Colors.red.shade700,
      null => Theme.of(context).colorScheme.onSurfaceVariant,
    };

    return GlassPill(
      borderRadius: 20,
      padding: const EdgeInsets.all(14),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Expanded(
                child: Text(
                  title,
                  style: Theme.of(context).textTheme.titleSmall?.copyWith(
                        fontWeight: FontWeight.w700,
                      ),
                ),
              ),
              ?trailing,
              Container(
                padding:
                    const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                decoration: BoxDecoration(
                  borderRadius: BorderRadius.circular(999),
                  color: statusColor.withValues(alpha: 0.12),
                ),
                child: Text(
                  statusLabel,
                  style: Theme.of(context).textTheme.labelSmall?.copyWith(
                        color: statusColor,
                        fontWeight: FontWeight.w700,
                      ),
                ),
              ),
            ],
          ),
          const SizedBox(height: 8),
          if (available == false)
            const Text('Sensor perangkat keras tidak tersedia di HP ini.')
          else
            body,
        ],
      ),
    );
  }
}

class _AsyncReadingText<T> extends StatelessWidget {
  const _AsyncReadingText({
    required this.asyncValue,
    required this.builder,
    this.loadingText = 'Menunggu data sensor...',
  });

  final AsyncValue<T> asyncValue;
  final String Function(T value) builder;
  final String loadingText;

  @override
  Widget build(BuildContext context) {
    return asyncValue.when(
      data: (value) => Text(builder(value)),
      loading: () => Text(loadingText),
      error: (err, _) => Text(
        'Error sensor: $err',
        style: TextStyle(color: Theme.of(context).colorScheme.error),
      ),
    );
  }
}

class _WarningBanner extends StatelessWidget {
  const _WarningBanner({
    required this.title,
    required this.message,
    required this.isError,
  });

  final String title;
  final String message;
  final bool isError;

  @override
  Widget build(BuildContext context) {
    final accent = isError ? Colors.orange.shade800 : Colors.green.shade700;
    final icon = isError ? Icons.warning_amber_rounded : Icons.check_circle;

    return Container(
      padding: const EdgeInsets.all(14),
      decoration: BoxDecoration(
        borderRadius: BorderRadius.circular(20),
        color: accent.withValues(alpha: 0.12),
        border: Border.all(color: accent.withValues(alpha: 0.45)),
      ),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Icon(icon, color: accent),
          const SizedBox(width: 10),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  title,
                  style: Theme.of(context).textTheme.titleSmall?.copyWith(
                        color: accent,
                        fontWeight: FontWeight.w700,
                      ),
                ),
                const SizedBox(height: 2),
                Text(message),
              ],
            ),
          ),
        ],
      ),
    );
  }
}
