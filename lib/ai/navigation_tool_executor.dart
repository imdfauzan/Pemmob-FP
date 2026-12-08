import '../data/models/building_data.dart';
import '../positioning/positioning_math.dart';
import '../positioning/positioning_providers.dart';
import '../positioning/positioning_state.dart';
import '../routing/astar_router.dart';
import 'assistant_models.dart';

/// Outcome of executing a single local navigation tool call.
class ToolExecutionOutcome {
  const ToolExecutionOutcome({
    required this.response,
    this.routeProposal,
    this.stoppedNavigation = false,
  });

  final Map<String, dynamic> response;
  final RouteProposal? routeProposal;
  final bool stoppedNavigation;
}

/// Executes the 5 PRD Section 10 navigation functions strictly against local
/// [BuildingData], [AStarRouter], and actual [UserPosition].
class NavigationToolExecutor {
  const NavigationToolExecutor({
    required this.building,
    required this.router,
    required this.getCurrentPosition,
    required this.onStopNavigation,
  });

  final BuildingData building;
  final AStarRouter router;
  final UserPosition? Function() getCurrentPosition;
  final void Function() onStopNavigation;

  static const Set<String> supportedTypes = {
    'class',
    'lab',
    'toilet',
    'lift',
    'stairs',
  };

  /// Official Gemini REST `generateContent` `functionDeclarations` schema.
  static List<Map<String, dynamic>> get functionDeclarations => [
        {
          'name': 'get_current_location',
          'description':
              'Mendapatkan lantai saat ini dan titik ruangan terdekat dari posisi aktual pengguna.',
          'parameters': {
            'type': 'OBJECT',
            'properties': <String, dynamic>{},
          },
        },
        {
          'name': 'list_places',
          'description':
              'Menampilkan daftar tempat nyata di Tower 2 ITS berdasarkan lantai dan/atau jenis tempat.',
          'parameters': {
            'type': 'OBJECT',
            'properties': {
              'floor': {
                'type': 'INTEGER',
                'description': 'Nomor lantai opsional (7 atau 9).',
              },
              'type': {
                'type': 'STRING',
                'description':
                    'Jenis tempat opsional: class, lab, toilet, lift, atau stairs.',
                'enum': ['class', 'lab', 'toilet', 'lift', 'stairs'],
              },
            },
          },
        },
        {
          'name': 'find_nearest',
          'description':
              'Mencari tempat terdekat berdasarkan jenis menggunakan rute A* dari posisi aktual pengguna.',
          'parameters': {
            'type': 'OBJECT',
            'properties': {
              'type': {
                'type': 'STRING',
                'description':
                    'Jenis tempat: class, lab, toilet, lift, atau stairs.',
                'enum': ['class', 'lab', 'toilet', 'lift', 'stairs'],
              },
            },
            'required': ['type'],
          },
        },
        {
          'name': 'start_navigation',
          'description':
              'Menyiapkan rute navigasi ke place_id tertentu dari building.json dan menampilkan kartu Mulai rute.',
          'parameters': {
            'type': 'OBJECT',
            'properties': {
              'place_id': {
                'type': 'STRING',
                'description':
                    'ID node tujuan yang valid dari building.json (mis. L9_904, L7_WC).',
              },
            },
            'required': ['place_id'],
          },
        },
        {
          'name': 'stop_navigation',
          'description': 'Menghentikan rute navigasi aktif saat ini.',
          'parameters': {
            'type': 'OBJECT',
            'properties': <String, dynamic>{},
          },
        },
      ];

  /// Validates and executes [functionName] with [args].
  ToolExecutionOutcome execute(
    String functionName,
    Map<String, dynamic> args,
  ) {
    return switch (functionName) {
      'get_current_location' => _getCurrentLocation(),
      'list_places' => _listPlaces(args),
      'find_nearest' => _findNearest(args),
      'start_navigation' => _startNavigation(args),
      'stop_navigation' => _stopNavigation(),
      _ => ToolExecutionOutcome(
          response: {
            'ok': false,
            'error': 'Fungsi "$functionName" tidak didukung.',
          },
        ),
    };
  }

  ToolExecutionOutcome _getCurrentLocation() {
    final pos = getCurrentPosition();
    if (pos == null) {
      return const ToolExecutionOutcome(
        response: {
          'ok': true,
          'has_position': false,
          'message':
              'Posisi pengguna belum diketahui. Minta pengguna menentukan posisi lewat Peta atau Scan papan ruangan.',
        },
      );
    }

    final floorPlaces = building
        .destinationNodes()
        .where((n) => n.floor == pos.floor)
        .toList(growable: false);

    BuildingNode? nearest;
    var bestDist = double.infinity;
    for (final node in floorPlaces) {
      final d = PositioningMath.distance2D(pos.x, pos.y, node.x, node.y);
      if (d < bestDist) {
        bestDist = d;
        nearest = node;
      }
    }

    return ToolExecutionOutcome(
      response: {
        'ok': true,
        'has_position': true,
        'floor': pos.floor,
        'x': double.parse(pos.x.toStringAsFixed(2)),
        'y': double.parse(pos.y.toStringAsFixed(2)),
        if (nearest != null) 'nearest_place_id': nearest.id,
        if (nearest != null) 'nearest_place_name': nearest.name ?? nearest.id,
        if (nearest != null)
          'distance_to_nearest_m': double.parse(bestDist.toStringAsFixed(1)),
      },
    );
  }

  ToolExecutionOutcome _listPlaces(Map<String, dynamic> args) {
    int? floorFilter;
    if (args.containsKey('floor') && args['floor'] != null) {
      final rawFloor = args['floor'];
      if (rawFloor is! num || rawFloor != rawFloor.roundToDouble()) {
        return const ToolExecutionOutcome(
          response: {
            'ok': false,
            'error': 'Argumen "floor" harus berupa angka lantai bulat (7 atau 9).',
          },
        );
      }
      floorFilter = rawFloor.toInt();
      if (!building.floors.contains(floorFilter)) {
        return ToolExecutionOutcome(
          response: {
            'ok': false,
            'error':
                'Lantai $floorFilter tidak tersedia. Lantai yang didukung: ${building.floors.join(", ")}.',
          },
        );
      }
    }

    NodeType? typeFilter;
    if (args.containsKey('type') && args['type'] != null) {
      final rawType = args['type'];
      if (rawType is! String ||
          !supportedTypes.contains(rawType.toLowerCase())) {
        return const ToolExecutionOutcome(
          response: {
            'ok': false,
            'error':
                'Argumen "type" tidak valid. Gunakan: class, lab, toilet, lift, atau stairs.',
          },
        );
      }
      typeFilter = _nodeTypeFromApiString(rawType.toLowerCase());
    }

    final places = building.destinationNodes().where((node) {
      if (floorFilter != null && node.floor != floorFilter) return false;
      if (typeFilter != null && node.type != typeFilter) return false;
      return true;
    }).map((node) {
      return {
        'id': node.id,
        'name': node.name ?? node.id,
        'floor': node.floor,
        'type': _apiStringFromNodeType(node.type),
      };
    }).toList(growable: false);

    return ToolExecutionOutcome(
      response: {
        'ok': true,
        'count': places.length,
        'places': places,
      },
    );
  }

  ToolExecutionOutcome _findNearest(Map<String, dynamic> args) {
    final rawType = args['type'];
    if (rawType is! String || !supportedTypes.contains(rawType.toLowerCase())) {
      return const ToolExecutionOutcome(
        response: {
          'ok': false,
          'error':
              'Argumen "type" wajib dan harus salah satu dari: class, lab, toilet, lift, stairs.',
        },
      );
    }

    final pos = getCurrentPosition();
    if (pos == null) {
      return const ToolExecutionOutcome(
        response: {
          'ok': false,
          'needs_position': true,
          'error':
              'Posisi pengguna belum diketahui. Minta pengguna set posisi lewat Peta atau Scan terlebih dahulu.',
        },
      );
    }

    final targetType = _nodeTypeFromApiString(rawType.toLowerCase());
    final candidates = building
        .destinationNodes()
        .where((n) => n.type == targetType)
        .toList(growable: false);

    if (candidates.isEmpty) {
      return ToolExecutionOutcome(
        response: {
          'ok': false,
          'error': 'Tidak ada tempat dengan jenis "$rawType" di data gedung.',
        },
      );
    }

    BuildingNode? bestNode;
    FinderGuidance? bestGuidance;
    var bestScore = double.infinity;

    for (final candidate in candidates) {
      final guidance = computeFinderGuidance(
        building: building,
        router: router,
        position: pos,
        headingDeg: 90.0,
        destination: candidate,
      );
      if (guidance == null) continue;
      // Compare using A* totalCost (respects lift/stairs preference) while
      // reporting walking distance without lift/stairs weights.
      final score = guidance.route.totalCost;
      if (score < bestScore) {
        bestScore = score;
        bestNode = candidate;
        bestGuidance = guidance;
      }
    }

    if (bestNode == null || bestGuidance == null) {
      return const ToolExecutionOutcome(
        response: {
          'ok': false,
          'error': 'Tidak ditemukan rute A* ke tempat tersebut.',
        },
      );
    }

    final via = bestGuidance.activeTransition?.from.name ??
        bestGuidance.activeTransition?.from.id;

    return ToolExecutionOutcome(
      response: {
        'ok': true,
        'place_id': bestNode.id,
        'name': bestNode.name ?? bestNode.id,
        'floor': bestNode.floor,
        'walking_distance_m':
            double.parse(bestGuidance.remainingWalkDistanceM.toStringAsFixed(1)),
        'via': ?via,
      },
    );
  }

  ToolExecutionOutcome _startNavigation(Map<String, dynamic> args) {
    final rawPlaceId = args['place_id'];
    if (rawPlaceId is! String || rawPlaceId.trim().isEmpty) {
      return const ToolExecutionOutcome(
        response: {
          'ok': false,
          'error': 'Argumen "place_id" wajib diisi dengan ID tempat yang valid.',
        },
      );
    }

    final target = building.nodeById(rawPlaceId.trim());
    if (target == null || target.type == NodeType.corridor) {
      return ToolExecutionOutcome(
        response: {
          'ok': false,
          'error':
              'Tempat dengan place_id "$rawPlaceId" tidak ditemukan di data gedung.',
        },
      );
    }

    final pos = getCurrentPosition();
    if (pos == null) {
      final proposal = RouteProposal(
        placeId: target.id,
        placeName: target.name ?? target.id,
        destinationFloor: target.floor,
        requiresPosition: true,
      );
      return ToolExecutionOutcome(
        routeProposal: proposal,
        response: {
          'ok': true,
          'place_id': target.id,
          'name': target.name ?? target.id,
          'floor': target.floor,
          'has_position': false,
          'message':
              'Tujuan valid, tetapi posisi pengguna belum diketahui. Minta pengguna set posisi lewat Peta atau Scan sebelum memulai navigasi.',
        },
      );
    }

    final guidance = computeFinderGuidance(
      building: building,
      router: router,
      position: pos,
      headingDeg: 90.0,
      destination: target,
    );
    if (guidance == null) {
      return const ToolExecutionOutcome(
        response: {
          'ok': false,
          'error': 'Rute A* ke tujuan tersebut tidak ditemukan.',
        },
      );
    }

    final walkDist =
        double.parse(guidance.remainingWalkDistanceM.toStringAsFixed(1));
    final via = guidance.activeTransition?.from.name ??
        guidance.activeTransition?.from.id;

    final proposal = RouteProposal(
      placeId: target.id,
      placeName: target.name ?? target.id,
      destinationFloor: target.floor,
      walkingDistanceM: walkDist,
      viaConnectorName: via,
      originFloor: pos.floor,
      requiresPosition: false,
    );

    return ToolExecutionOutcome(
      routeProposal: proposal,
      response: {
        'ok': true,
        'place_id': target.id,
        'name': target.name ?? target.id,
        'floor': target.floor,
        'origin_floor': pos.floor,
        'has_position': true,
        'walking_distance_m': walkDist,
        'via': ?via,
      },
    );
  }

  ToolExecutionOutcome _stopNavigation() {
    onStopNavigation();
    return const ToolExecutionOutcome(
      stoppedNavigation: true,
      response: {
        'ok': true,
        'message': 'Navigasi aktif telah dihentikan.',
      },
    );
  }

  static NodeType _nodeTypeFromApiString(String type) {
    return switch (type) {
      'class' => NodeType.classRoom,
      'lab' => NodeType.lab,
      'toilet' => NodeType.toilet,
      'lift' => NodeType.lift,
      'stairs' => NodeType.stairs,
      _ => throw ArgumentError.value(type, 'type'),
    };
  }

  static String _apiStringFromNodeType(NodeType type) {
    return switch (type) {
      NodeType.classRoom => 'class',
      NodeType.lab => 'lab',
      NodeType.toilet => 'toilet',
      NodeType.lift => 'lift',
      NodeType.stairs => 'stairs',
      NodeType.corridor => 'corridor',
    };
  }
}
