import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../data/building_providers.dart';
import 'astar_router.dart';
import 'route_result.dart';

/// Currently selected floor shown on the Map screen.
class SelectedFloorNotifier extends Notifier<int> {
  @override
  int build() => 7;

  void selectFloor(int floor) {
    state = floor;
  }
}

final selectedFloorProvider = NotifierProvider<SelectedFloorNotifier, int>(
  SelectedFloorNotifier.new,
);

/// Selected origin and destination node IDs for routing.
class RouteSelection {
  const RouteSelection({this.originId, this.destinationId});

  final String? originId;
  final String? destinationId;

  bool get hasBoth => originId != null && destinationId != null;

  RouteSelection copyWith({
    String? originId,
    bool clearOrigin = false,
    String? destinationId,
    bool clearDestination = false,
  }) {
    return RouteSelection(
      originId: clearOrigin ? null : (originId ?? this.originId),
      destinationId: clearDestination
          ? null
          : (destinationId ?? this.destinationId),
    );
  }
}

class RouteSelectionNotifier extends Notifier<RouteSelection> {
  @override
  RouteSelection build() => const RouteSelection();

  void setOrigin(String? nodeId) {
    state = RouteSelection(
      originId: nodeId,
      destinationId: state.destinationId,
    );
  }

  void setDestination(String? nodeId) {
    state = RouteSelection(originId: state.originId, destinationId: nodeId);
  }

  void swap() {
    state = RouteSelection(
      originId: state.destinationId,
      destinationId: state.originId,
    );
  }

  void clear() {
    state = const RouteSelection();
  }
}

final routeSelectionProvider =
    NotifierProvider<RouteSelectionNotifier, RouteSelection>(
      RouteSelectionNotifier.new,
    );

/// Provides an [AStarRouter] once [buildingDataProvider] has loaded.
final aStarRouterProvider = Provider<AStarRouter?>((ref) {
  final buildingAsync = ref.watch(buildingDataProvider);
  return buildingAsync.whenData(AStarRouter.new).value;
});

/// Computes the active [RouteResult] for the current [routeSelectionProvider].
final activeRouteProvider = Provider<RouteResult?>((ref) {
  final router = ref.watch(aStarRouterProvider);
  final selection = ref.watch(routeSelectionProvider);
  if (router == null || !selection.hasBoth) {
    return null;
  }
  return router.findRoute(selection.originId!, selection.destinationId!);
});
