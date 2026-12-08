import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:navbuilding/core/permissions/permission_service.dart';
import 'package:navbuilding/main.dart';
import 'package:navbuilding/sensors/models/sensor_readings.dart';
import 'package:navbuilding/sensors/sensor_platform_client.dart';
import 'package:navbuilding/sensors/sensor_providers.dart';
import 'package:permission_handler/permission_handler.dart';

class _FakePermissionGateway extends PermissionGateway {
  const _FakePermissionGateway();

  @override
  Future<PermissionStatus> status(Permission permission) async {
    return PermissionStatus.granted;
  }

  @override
  Future<Map<Permission, PermissionStatus>> requestAll(
    List<Permission> permissions,
  ) async {
    return {
      for (final permission in permissions) permission: PermissionStatus.granted,
    };
  }
}

class _FakeSensorClient extends SensorPlatformClient {
  const _FakeSensorClient();

  @override
  Future<SensorAvailability> getAvailability() async {
    return const SensorAvailability(
      stepDetector: true,
      gameRotationVector: true,
      rotationVector: true,
      pressure: true,
      accelerometer: true,
      magneticField: true,
    );
  }

  @override
  Stream<StepEvent> stepDetectorStream() => const Stream.empty();

  @override
  Stream<GameRotationReading> gameRotationVectorStream() =>
      const Stream.empty();

  @override
  Stream<RotationReading> rotationVectorStream() => const Stream.empty();

  @override
  Stream<PressureReading> pressureStream() => const Stream.empty();

  @override
  Stream<AccelerometerReading> accelerometerStream() => const Stream.empty();

  @override
  Stream<MagneticFieldReading> magneticFieldStream() => const Stream.empty();
}

void main() {
  testWidgets('Navigates across 5 screens and loads building & permissions',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      ProviderScope(
        overrides: [
          permissionGatewayProvider.overrideWithValue(
            const _FakePermissionGateway(),
          ),
          sensorClientProvider.overrideWithValue(const _FakeSensorClient()),
        ],
        child: const NavBuildingApp(),
      ),
    );
    await tester.pumpAndSettle();

    expect(
      find.text('Layar Peta (OSM & denah lantai 7 / 9) — belum diisi.'),
      findsOneWidget,
    );

    await tester.tap(find.text('Finder'));
    await tester.pumpAndSettle();
    expect(
      find.text('Layar Finder (panah & jarak) — belum diisi.'),
      findsOneWidget,
    );

    await tester.tap(find.text('Scan'));
    await tester.pumpAndSettle();
    expect(
      find.text('Layar Scan papan ruangan (OCR) — belum diisi.'),
      findsOneWidget,
    );

    await tester.tap(find.text('Asisten'));
    await tester.pumpAndSettle();
    expect(find.text('Layar Asisten chat — belum diisi.'), findsOneWidget);

    await tester.tap(find.text('Debug'));
    await tester.pumpAndSettle();
    expect(find.text('Debug & Kalibrasi'), findsOneWidget);
    expect(
      find.textContaining('Data: Tower 2 ITS • Lantai 7, 9 • 26 node • 28 edge'),
      findsOneWidget,
    );
    expect(find.text('CAMERA: Diizinkan'), findsOneWidget);
    expect(find.text('ACTIVITY_RECOGNITION: Diizinkan'), findsOneWidget);
  });
}
