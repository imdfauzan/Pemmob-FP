import 'dart:math' as math;

import '../data/models/building_data.dart';
import 'route_result.dart';

class _NeighborEdge {
  const _NeighborEdge({
    required this.targetId,
    required this.kind,
    required this.walkDistanceM,
    required this.routingCost,
  });

  final String targetId;
  final EdgeKind kind;
  final double walkDistanceM;
  final double routingCost;
}

/// A* pathfinder operating on [BuildingData] graph according to PRD Section 9.
///
/// - `walk` edges use horizontal Euclidean distance as both routing cost and
///   walking distance.
/// - `lift` (default 20) and `stairs` (default 35) edges use their configured
///   weight for routing decisions while contributing `0` meters to
///   [RouteResult.walkingDistanceM].
/// - Heuristic is the horizontal Euclidean distance to the goal node.
class AStarRouter {
  AStarRouter(this.data) : _adjacency = _buildAdjacency(data);

  static const double _defaultLiftCost = 20.0;
  static const double _defaultStairsCost = 35.0;

  final BuildingData data;
  final Map<String, List<_NeighborEdge>> _adjacency;

  static Map<String, List<_NeighborEdge>> _buildAdjacency(BuildingData data) {
    final adj = <String, List<_NeighborEdge>>{
      for (final node in data.nodes) node.id: <_NeighborEdge>[],
    };

    for (final edge in data.edges) {
      final fromNode = data.nodeById(edge.from);
      final toNode = data.nodeById(edge.to);
      if (fromNode == null || toNode == null) {
        continue;
      }

      final double walkDist;
      final double cost;
      switch (edge.kind) {
        case EdgeKind.walk:
          walkDist = _horizontalDistance(fromNode, toNode);
          cost = walkDist;
        case EdgeKind.lift:
          walkDist = 0.0;
          cost = edge.cost ?? _defaultLiftCost;
        case EdgeKind.stairs:
          walkDist = 0.0;
          cost = edge.cost ?? _defaultStairsCost;
      }

      adj[edge.from]!.add(
        _NeighborEdge(
          targetId: edge.to,
          kind: edge.kind,
          walkDistanceM: walkDist,
          routingCost: cost,
        ),
      );
      adj[edge.to]!.add(
        _NeighborEdge(
          targetId: edge.from,
          kind: edge.kind,
          walkDistanceM: walkDist,
          routingCost: cost,
        ),
      );
    }

    return adj;
  }

  static double _horizontalDistance(BuildingNode a, BuildingNode b) {
    final dx = a.x - b.x;
    final dy = a.y - b.y;
    return math.sqrt(dx * dx + dy * dy);
  }

  /// Finds the lowest-cost route from [originId] to [destinationId], or `null`
  /// if either node does not exist or no path connects them.
  RouteResult? findRoute(String originId, String destinationId) {
    final origin = data.nodeById(originId);
    final goal = data.nodeById(destinationId);
    if (origin == null || goal == null) {
      return null;
    }
    if (originId == destinationId) {
      return RouteResult(
        origin: origin,
        destination: goal,
        nodes: [origin],
        steps: const [],
        walkingDistanceM: 0.0,
        totalCost: 0.0,
      );
    }

    final openSet = <String>{originId};
    final closedSet = <String>{};
    final cameFromNode = <String, String>{};
    final cameFromEdge = <String, _NeighborEdge>{};
    final gScore = <String, double>{originId: 0.0};
    final fScore = <String, double>{
      originId: _horizontalDistance(origin, goal),
    };

    while (openSet.isNotEmpty) {
      final currentId = _lowestFScore(openSet, fScore);
      if (currentId == destinationId) {
        return _reconstruct(
          origin: origin,
          goal: goal,
          cameFromNode: cameFromNode,
          cameFromEdge: cameFromEdge,
        );
      }

      openSet.remove(currentId);
      closedSet.add(currentId);

      final currentG = gScore[currentId] ?? double.infinity;
      final neighbors = _adjacency[currentId] ?? const <_NeighborEdge>[];
      for (final edge in neighbors) {
        if (closedSet.contains(edge.targetId)) {
          continue;
        }
        final tentativeG = currentG + edge.routingCost;
        final existingG = gScore[edge.targetId] ?? double.infinity;
        if (tentativeG < existingG) {
          cameFromNode[edge.targetId] = currentId;
          cameFromEdge[edge.targetId] = edge;
          gScore[edge.targetId] = tentativeG;
          final neighborNode = data.nodeById(edge.targetId)!;
          fScore[edge.targetId] =
              tentativeG + _horizontalDistance(neighborNode, goal);
          openSet.add(edge.targetId);
        }
      }
    }

    return null;
  }

  String _lowestFScore(Set<String> openSet, Map<String, double> fScore) {
    late String bestId;
    var bestF = double.infinity;
    for (final id in openSet) {
      final f = fScore[id] ?? double.infinity;
      if (f < bestF) {
        bestF = f;
        bestId = id;
      }
    }
    return bestId;
  }

  RouteResult _reconstruct({
    required BuildingNode origin,
    required BuildingNode goal,
    required Map<String, String> cameFromNode,
    required Map<String, _NeighborEdge> cameFromEdge,
  }) {
    final reversedNodes = <BuildingNode>[goal];
    final reversedSteps = <RouteStep>[];

    var currentId = goal.id;
    while (cameFromNode.containsKey(currentId)) {
      final prevId = cameFromNode[currentId]!;
      final edge = cameFromEdge[currentId]!;
      final prevNode = data.nodeById(prevId)!;
      final currNode = data.nodeById(currentId)!;
      reversedNodes.add(prevNode);
      reversedSteps.add(
        RouteStep(
          from: prevNode,
          to: currNode,
          kind: edge.kind,
          walkDistanceM: edge.walkDistanceM,
          routingCost: edge.routingCost,
        ),
      );
      currentId = prevId;
    }

    final nodes = reversedNodes.reversed.toList(growable: false);
    final steps = reversedSteps.reversed.toList(growable: false);
    final walkingDistanceM = steps.fold<double>(
      0.0,
      (sum, step) => sum + step.walkDistanceM,
    );
    final totalCost = steps.fold<double>(
      0.0,
      (sum, step) => sum + step.routingCost,
    );

    return RouteResult(
      origin: origin,
      destination: goal,
      nodes: nodes,
      steps: steps,
      walkingDistanceM: walkingDistanceM,
      totalCost: totalCost,
    );
  }
}
